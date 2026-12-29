package cc.novoline.auth;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * User validation against the internal authentication server
 * (a small HTTP service in front of the MariaDB {@code users} table).
 * <p>
 * The client only talks HTTP with {@link #BASE_URL}; the DB credentials live on
 * the server, not in the client.
 */
public final class UserAuth {

    /** 内网验证服务地址（改这里：协议 + IP + 端口）。 */
    static final String BASE_URL = "http://26.104.246.176:8080";

    /** 校验接口路径。 */
    private static final String VERIFY_PATH = "/auth/verify";

    /** 名册接口路径：返回所有玩家的 mc 名 -> 客户端 username 的映射。 */
    private static final String ROSTER_PATH = "/auth/roster";

    private static final int TIMEOUT_MS = 5000;

    /** Publish the verified username and role together, even across overlapping login attempts. */
    private static volatile UserRoster.Entry lastVerified = new UserRoster.Entry(null, UserRole.DEFAULT);

    private UserAuth() {
        throw new UnsupportedOperationException();
    }

    /**
     * @param username the username entered on the login screen
     * @param uid      the UID entered on the login screen
     * @return {@code true} when the server confirmed that this username is
     *         registered with exactly this UID.
     */
    public static boolean verify(String username, String uid) {
        if (username == null || uid == null || username.isEmpty() || uid.isEmpty()) {
            return false;
        }

        HttpURLConnection connection = null;

        try {
            final String mc = net.minecraft.client.Minecraft.getInstance().getSession().getUsername();

            final String url = BASE_URL + VERIFY_PATH
                    + "?username=" + URLEncoder.encode(username, StandardCharsets.UTF_8.name())
                    + "&uid=" + URLEncoder.encode(uid, StandardCharsets.UTF_8.name())
                    + "&hwid=" + URLEncoder.encode(HwId.get(), StandardCharsets.UTF_8.name())
                    + "&mc=" + URLEncoder.encode(mc == null ? "" : mc, StandardCharsets.UTF_8.name());

            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", "Novoline-Client");
            connection.connect();

            final int code = connection.getResponseCode();

            if (code == 200) {
                // Body: {"ok":true,"role":"Admin"} / {"ok":false,...}
                final String body = readBody(connection);
                final AuthResponses.VerifyResult result = AuthResponses.parseVerifyResponse(body);

                if (result.ok) {
                    lastVerified = new UserRoster.Entry(username, result.role);
                    return true;
                }
            }

            return false;
        } catch (IOException e) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** The role returned by the last successful {@link #verify(String, String)}. */
    public static String getLastRole() {
        return lastVerified.role;
    }

    static UserRoster.Entry getVerifiedUser(String username) {
        final UserRoster.Entry verified = lastVerified;
        return username != null && !username.trim().isEmpty() && username.equals(verified.username)
                ? verified : null;
    }

    /**
     * Fetches the player-name -> client user roster from the auth server.
     *
     * @return the roster, or {@code null} when the request failed.
     */
    public static Map<String, UserRoster.Entry> fetchRoster() {
        final String body = fetchRosterBody();
        return body == null ? null : AuthResponses.parseRosterResponse(body);
    }

    /** Called on the IRC worker. A cached display role may be stale or defaulted. */
    static Map<String, String> fetchIrcRoles() {
        return AuthResponses.parseIrcRoles(fetchRosterBody());
    }

    private static String fetchRosterBody() {
        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection) new URL(BASE_URL + ROSTER_PATH).openConnection();
            connection.setRequestMethod("GET");
            connection.setUseCaches(false);
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", "Novoline-Client");
            connection.connect();

            if (connection.getResponseCode() != 200) {
                return null;
            }

            // Body: {"users":[{"mc":"..","username":"..","role":"Admin"}, ...]}
            return readBody(connection);
        } catch (Exception e) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readBody(HttpURLConnection connection) throws IOException {
        final StringBuilder body = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        return body.toString();
    }
}
