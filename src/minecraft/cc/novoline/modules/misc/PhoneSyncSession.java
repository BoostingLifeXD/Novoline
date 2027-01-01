package cc.novoline.modules.misc;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;

/** The game thread supplies snapshots. All device I/O, including teardown across toggles, is serial. */
final class PhoneSyncSession {
    private static final int RETRY_MS = 5000;
    private static final int STALE_MS = 5000;
    private static final int FAILURE_TOLERANCE = 3;
    private static final Executor WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "novoline-phone-sync");
        thread.setDaemon(true);
        return thread;
    });

    final String address;
    private final Executor worker;
    private final Function<BooleanSupplier, PhoneForward> connect;
    private final Predicate<String> post;

    private volatile boolean closed;
    private volatile boolean busy;
    private volatile long activeUntil;
    private long nextAttempt;
    private PhoneForward forward;
    private int failures;
    private boolean sent;

    PhoneSyncSession(String address) {
        this(address, WORKER, cancelled -> PhoneForward.open(address, cancelled), json -> post(PhoneSync.PORT, json));
    }

    PhoneSyncSession(String address, Executor worker, Function<BooleanSupplier, PhoneForward> connect,
                     Predicate<String> post) {
        this.address = address;
        this.worker = worker;
        this.connect = connect;
        this.post = post;
    }

    boolean active(long now) {
        return !closed && now < activeUntil;
    }

    // Called only on the game thread. A completed worker publishes its result via busy.
    void update(long now, Function<Boolean, String> snapshot) {
        if (closed || busy || now < nextAttempt) {
            return;
        }

        if (forward == null) {
            nextAttempt = now + RETRY_MS;
            submit(() -> {
                forward = connect.apply(() -> closed);
                if (forward != null) {
                    nextAttempt = 0;
                }
            });
            return;
        }

        nextAttempt = now + 100;
        final String json;
        try {
            json = snapshot.apply(forward.harmony);
        } catch (RuntimeException unavailable) {
            // World/player state can disappear during a transition. Retry on the next tick.
            activeUntil = 0;
            return;
        }

        submit(() -> {
            sent = true;
            if (post.test(json)) {
                failures = 0;
                activeUntil = now + STALE_MS;
            } else if (++failures >= FAILURE_TOLERANCE) {
                activeUntil = 0;
                failures = 0;
                sent = false;
                forward.remove();
                forward = null;
                nextAttempt = now + RETRY_MS;
            }
        });
    }

    private void submit(Runnable action) {
        busy = true;
        worker.execute(() -> {
            try {
                if (!closed) {
                    action.run();
                }
            } finally {
                busy = false;
            }
        });
    }

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        worker.execute(() -> {
            if (forward != null) {
                try {
                    if (sent) {
                        post.test("{\"hide\":false}");
                    }
                } finally {
                    forward.remove();
                }
            }
        });
    }

    static boolean post(int port, String json) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL("http://127.0.0.1:" + port + "/sync");
            connection = (HttpURLConnection) url.openConnection(Proxy.NO_PROXY);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(800);
            connection.setReadTimeout(800);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("User-Agent", "Novoline-PhoneSync");

            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            return connection.getResponseCode() == HttpURLConnection.HTTP_OK;
        } catch (IOException | SecurityException unavailable) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
