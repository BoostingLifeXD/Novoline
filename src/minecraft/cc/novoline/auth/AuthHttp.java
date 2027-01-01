package cc.novoline.auth;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** Shared transport for the auth and IRC GET endpoints. */
final class AuthHttp {
    private static final int TIMEOUT_MS = 5000;
    private static final int MAX_RESPONSE_BYTES = 1024 * 1024;

    private AuthHttp() {}

    static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setRequestProperty("User-Agent", "Novoline-Client");
        connection.setUseCaches(false);
        connection.setInstanceFollowRedirects(false);
        return connection;
    }

    /** Verify, roster and poll require exactly 200. */
    static String get(String url) throws IOException {
        HttpURLConnection connection = open(url);
        try {
            return connection.getResponseCode() == 200 ? readBody(connection) : null;
        } finally {
            connection.disconnect();
        }
    }

    static String readBody(HttpURLConnection connection) throws IOException {
        long length = connection.getContentLengthLong();
        if (length > MAX_RESPONSE_BYTES) {
            throw new IOException("Response too large");
        }
        // Count actual bytes as well, including line breaks and chunked responses.
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        try (InputStream input = connection.getInputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (body.size() + count > MAX_RESPONSE_BYTES) {
                    throw new IOException("Response too large");
                }
                body.write(buffer, 0, count);
            }
        }
        if (length >= 0 && body.size() != length) {
            throw new IOException("Incomplete response");
        }
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(body.toByteArray())).toString();
    }
}
