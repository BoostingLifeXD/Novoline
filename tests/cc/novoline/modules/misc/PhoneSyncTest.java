package cc.novoline.modules.misc;

import cc.novoline.Novoline;
import cc.novoline.modules.ModuleTestClient;
import cc.novoline.utils.notifications.NotificationType;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicInteger;

import static cc.novoline.modules.ModuleTestClient.check;

public final class PhoneSyncTest {
    public static void main(String[] args) throws Exception {
        lifecycle();
        closeDuringPush();
        http(snapshot());
        System.out.println("PhoneSyncTest passed");
    }

    private static String snapshot() throws Exception {
        ModuleTestClient client = new ModuleTestClient();
        check(!PhoneSync.isPhoneActive(), "missing module should leave HUD visible");
        PhoneSync sync = new PhoneSync(client.modules);
        String message = "line\n\"quoted\" \\ tab\t中文";
        Novoline.getInstance().getNotificationManager().pop("test", message, 2000, NotificationType.INFO);
        String json = sync.buildPayload(false);
        JsonObject root = new Gson().fromJson(json, JsonObject.class);
        JsonObject hud = root.getAsJsonObject("hud");
        check(root.has("ts") && !root.has("hide") && hud.has("userinfo") && hud.has("armor")
                && hud.has("potions"), "snapshot envelope");
        JsonObject notification = root.getAsJsonArray("notifications").get(0).getAsJsonObject();
        check(message.equals(notification.get("message").getAsString())
                && notification.get("delay").getAsInt() == 2000, "escaped notification");
        JsonObject radar = root.getAsJsonObject("radar");
        check(!radar.get("active").getAsBoolean() && radar.getAsJsonArray("players").size() == 0
                && radar.get("range").getAsInt() == 30, "no player");
        return json;
    }

    private static PhoneForward forward() {
        return PhoneForward.open(args -> args.length == 2 ? "device" : "device tcp:18877 tcp:18877",
                null, "adb", null, () -> false);
    }

    private static void lifecycle() {
        Queue<Runnable> worker = new ArrayDeque<>();
        Queue<Boolean> replies = new ArrayDeque<>(Arrays.asList(true, false, false, false, true, true));
        AtomicInteger attempts = new AtomicInteger();
        PhoneSyncSession session = new PhoneSyncSession(null, worker::add,
                cancelled -> attempts.incrementAndGet() == 1 ? null : forward(), json -> replies.remove());
        long now = System.currentTimeMillis();
        session.update(now, harmony -> "must not post");
        session.update(now + 100, harmony -> "must not post");
        check(worker.size() == 1, "duplicate forward");
        worker.remove().run();
        session.update(now + 200, harmony -> "must not post");
        check(worker.isEmpty() && !session.active(now), "forward retry delay");
        now += 5000;
        session.update(now, harmony -> "must not post");
        worker.remove().run();

        session.update(now, harmony -> { throw new IllegalStateException(); });
        check(worker.isEmpty(), "snapshot failure should not post or wedge the session");
        for (int i = 1; i <= 4; i++) {
            session.update(now + 100 * i, harmony -> {
                check(!harmony, "adb snapshot");
                return "{}";
            });
            session.update(now + 100 * i + 10, harmony -> "duplicate");
            check(worker.size() == 1, "overlapping push");
            worker.remove().run();
            check(session.active(now + 100 * i) == (i < 4), "three consecutive failures restore local HUD");
            check(!session.active(now + 60000), "stale acknowledgement");
        }
        session.update(now + 6000, harmony -> "reconnect");
        worker.remove().run();
        check(attempts.get() == 3, "lost forward should be retried");
        session.update(now + 6100, harmony -> "{}");
        worker.remove().run();
        check(session.active(now + 6100), "recovery");
        session.close();
        session.close();
        check(!session.active(now) && worker.size() == 1, "idempotent close");
        worker.remove().run();
        check(replies.isEmpty(), "missing final control message");
    }

    private static void closeDuringPush() {
        Queue<Runnable> worker = new ArrayDeque<>();
        List<String> events = new ArrayList<>();
        PhoneSyncSession[] old = new PhoneSyncSession[1];
        PhoneSyncSession next = new PhoneSyncSession(null, worker::add, cancelled -> {
            events.add("reconnect");
            return forward();
        }, json -> true);
        old[0] = new PhoneSyncSession(null, worker::add, cancelled -> forward(), json -> {
            events.add(json);
            if (events.size() == 1) {
                old[0].close();
                next.update(0, harmony -> "{}");
            }
            return true;
        });
        old[0].update(0, harmony -> "{}");
        worker.remove().run();
        old[0].update(100, harmony -> "{}");
        while (!worker.isEmpty()) worker.remove().run();
        check(events.equals(Arrays.asList("{}", "{\"hide\":false}", "reconnect")), "teardown order");
        check(!old[0].active(100) && !next.active(100), "late success leaked across sessions");
    }

    private static void http(String json) throws Exception {
        check(PhoneSync.PORT == 18877, "sync port");
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        AtomicInteger requests = new AtomicInteger();
        AtomicInteger status = new AtomicInteger(200);
        server.createContext("/sync", exchange -> {
            try (InputStream in = exchange.getRequestBody()) {
                ByteArrayOutputStream body = new ByteArrayOutputStream();
                byte[] buffer = new byte[512];
                int n;
                while ((n = in.read(buffer)) != -1) body.write(buffer, 0, n);
                if (!"POST".equals(exchange.getRequestMethod()) || !"/sync".equals(exchange.getRequestURI().toString())
                        || !exchange.getRequestHeaders().getFirst("Content-Type").startsWith("application/json")
                        || !Arrays.equals(json.getBytes(StandardCharsets.UTF_8), body.toByteArray())) {
                    exchange.sendResponseHeaders(400, -1);
                    return;
                }
                requests.incrementAndGet();
                int code = status.get();
                if (code == 302) exchange.getResponseHeaders().set("Location", "/sync");
                if (code == 0) {
                    try {
                        Thread.sleep(1500);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                    code = 200;
                }
                exchange.sendResponseHeaders(code, -1);
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            check(PhoneSyncSession.post(port, json), "UTF-8 snapshot was not accepted");
            for (int code : new int[]{204, 302, 500, 0}) {
                status.set(code);
                check(!PhoneSyncSession.post(port, json), "unexpected success for " + code);
            }
            check(requests.get() == 5, "unexpected redirect or retry");
        } finally {
            server.stop(0);
        }
        check(!PhoneSyncSession.post(port, json), "offline endpoint");
    }
}
