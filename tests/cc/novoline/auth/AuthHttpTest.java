package cc.novoline.auth;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLStreamHandler;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Runs in its own JVM. Intercept all service URLs before opening any connection. */
public final class AuthHttpTest {
    private static Stub connection;

    public static void main(String[] args) throws Exception {
        URL.setURLStreamHandlerFactory(protocol -> {
            if (!"http".equals(protocol) && !"https".equals(protocol)) return null;
            return new URLStreamHandler() {
                @Override protected HttpURLConnection openConnection(URL url) {
                    connection.request = url;
                    return connection;
                }
            };
        });

        check(!UserAuth.verify("\u3000", "x") && !UserAuth.verify("A", "\t"), "blank login input");
        reply(200, "{\"ok\":true,\"role\":\"Beta\"}");
        AuthResponses.VerifyResult result = UserAuth.requestVerification("A +&", "u=#", "x%?", "测");
        check(result.ok && UserRole.BETA.equals(result.role), "verification response");
        check("/auth/verify?username=A+%2B%26&uid=u%3D%23&hwid=x%25%3F&mc=%E6%B5%8B"
                .equals(connection.request.getFile()), "UTF-8 and reserved query characters");
        reply(302, "{\"ok\":true,\"role\":\"Admin\"}");
        check(!UserAuth.requestVerification("Other", "x", "y", null).ok && connection.request.getFile().endsWith("&mc="),
                "reject redirects, retain empty mc parameter");
        check(!connection.getInstanceFollowRedirects() && connection.disconnected, "verification cleanup");

        reply(200, "{\"users\":[{\"mc\":\"P\",\"username\":\"测试\"}]}");
        Map<String, UserRoster.Entry> roster = UserAuth.fetchRoster();
        check("测试".equals(roster.get("P").username), "UTF-8 response");
        check("/auth/roster".equals(connection.request.getFile()), "roster request");
        check("GET".equals(connection.getRequestMethod()), "request method");
        check(!connection.getUseCaches() && !connection.getInstanceFollowRedirects(), "no cache or redirects");
        check(connection.getConnectTimeout() == 5000 && connection.getReadTimeout() == 5000, "bounded timeouts");
        check(connection.disconnected && connection.closed, "release on success");

        for (int status : new int[] {204, 302, 404, 500}) {
            reply(status, "{\"users\":[]}");
            check(UserAuth.fetchRoster() == null && !connection.opened && connection.disconnected, "HTTP error");
        }
        reply(200, "{\"users\":[]}");
        connection.failRead = true;
        check(UserAuth.fetchRoster() == null && connection.disconnected, "release on IO failure");
        reply(200, "{\"users\":[]}");
        connection.length = connection.bytes.length + 5;
        check(UserAuth.fetchRoster() == null && connection.closed, "truncated response");
        reply(200, "{\"users\":[],\"ok\":tr\nue}");
        check(UserAuth.fetchRoster() == null, "line breaks cannot join JSON literals");
        reply(200, "{\"users\":[],\"extra\":\"x\"}");
        connection.bytes[connection.bytes.length - 3] = (byte) 0xff;
        check(UserAuth.fetchRoster() == null, "invalid UTF-8");

        int limit = 1024 * 1024;
        reply(200, "{\"users\":[]}");
        connection.length = limit + 1;
        check(UserAuth.fetchRoster() == null && !connection.opened && connection.disconnected, "declared size");
        connection.length = -1;
        byte[] json = connection.bytes;
        connection.bytes = Arrays.copyOf(json, limit);
        Arrays.fill(connection.bytes, json.length, limit, (byte) ' ');
        check(UserAuth.fetchRoster().isEmpty(), "exact limit");
        connection.bytes[limit - 1] = (byte) '\n';
        connection.bytes = Arrays.copyOf(connection.bytes, limit + 1);
        connection.bytes[limit] = ' ';
        connection.disconnected = connection.closed = false;
        check(UserAuth.fetchRoster() == null && connection.closed && connection.disconnected, "streamed size");
        refresh("{\"users\":[{\"mc\":\"P\",\"username\":\"Alpha\"}]}");
        Map<String, UserRoster.Entry> snapshot = UserRoster.getRoster();
        check("Alpha".equals(UserRoster.getUsername("P")), "publish valid roster");
        refresh("{\"ok\":false,\"users\":[]}");
        refresh("{");
        check(snapshot == UserRoster.getRoster(), "preserve snapshot after failed refreshes");
        refresh("{\"users\":[]}");
        check(UserRoster.getRoster().isEmpty() && snapshot.size() == 1, "replace snapshot on valid empty roster");
        System.out.println("PASS auth HTTP status, timeouts, cleanup and body limits");
    }

    private static void refresh(String body) throws InterruptedException {
        reply(200, body);
        UserRoster.refreshNow();
        check(connection.requested.await(5, TimeUnit.SECONDS), "refresh started");
        connection.worker.join(5000);
        check(!connection.worker.isAlive() && connection.disconnected, "refresh completed");
    }

    private static void reply(int status, String body) {
        connection = new Stub(status, body.getBytes(StandardCharsets.UTF_8));
    }

    private static final class Stub extends HttpURLConnection {
        URL request;
        byte[] bytes;
        long length = -1;
        boolean opened, closed, disconnected, failRead;
        final CountDownLatch requested = new CountDownLatch(1);
        Thread worker;

        Stub(int status, byte[] bytes) {
            super(null);
            responseCode = status;
            this.bytes = bytes;
        }

        @Override public void connect() {}
        @Override public boolean usingProxy() { return false; }
        @Override public void disconnect() { disconnected = true; }
        @Override public int getResponseCode() {
            worker = Thread.currentThread();
            requested.countDown();
            return responseCode;
        }
        @Override public long getContentLengthLong() { return length; }
        @Override public InputStream getInputStream() throws IOException {
            opened = true;
            if (failRead) throw new IOException("read failed");
            return new ByteArrayInputStream(bytes) {
                @Override public void close() { closed = true; }
            };
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
