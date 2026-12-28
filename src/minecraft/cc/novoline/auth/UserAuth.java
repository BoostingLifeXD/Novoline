package cc.novoline.auth;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * User validation against the internal authentication server
 * (a small HTTP service in front of the MariaDB {@code users} table).
 * <p>
 * The client only talks HTTP with {@link #BASE_URL}; the DB credentials live on
 * the server, not in the client.
 */
public final class UserAuth {

    /** 内网验证服务地址（改这里：协议 + IP + 端口）。 */
    static final String BASE_URL = "http://127.0.0.1:8080";

    /** 校验接口路径。 */
    private static final String VERIFY_PATH = "/auth/verify";

    /** 名册接口路径：返回所有玩家的 mc 名 -> 客户端 username 的映射。 */
    private static final String ROSTER_PATH = "/auth/roster";

    private static final int TIMEOUT_MS = 5000;

    /** Role of the last successful login (Admin / Beta / Default / Youtube). */
    private static volatile String lastRole = "Default";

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
                final com.google.gson.JsonElement root = new com.google.gson.JsonParser().parse(body);

                if (root != null && root.isJsonObject()) {
                    final com.google.gson.JsonObject object = root.getAsJsonObject();
                    final com.google.gson.JsonElement ok = object.get("ok");

                    if (ok != null && ok.isJsonPrimitive() && ok.getAsBoolean()) {
                        final com.google.gson.JsonElement role = object.get("role");
                        lastRole = role != null && !role.isJsonNull() ? role.getAsString() : "Default";
                        return true;
                    }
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
        return lastRole;
    }

    /**
     * Fetches the player-name -> client user roster from the auth server.
     *
     * @return the roster, or {@code null} when the request failed.
     */
    public static java.util.Map<String, UserRoster.Entry> fetchRoster() {
        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection) new URL(BASE_URL + ROSTER_PATH).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", "Novoline-Client");
            connection.connect();

            if (connection.getResponseCode() != 200) {
                return null;
            }

            final String body = readBody(connection);

            // Body: {"users":[{"mc":"..","username":"..","role":"Admin"}, ...]}
            final java.util.Map<String, UserRoster.Entry> roster = new java.util.LinkedHashMap<>();
            final com.google.gson.JsonElement root = new com.google.gson.JsonParser().parse(body);

            if (root == null || !root.isJsonObject()) {
                return null;
            }

            final com.google.gson.JsonElement users = root.getAsJsonObject().get("users");

            if (users == null || !users.isJsonArray()) {
                return roster;
            }

            for (com.google.gson.JsonElement element : users.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    continue;
                }

                final com.google.gson.JsonObject object = element.getAsJsonObject();
                final com.google.gson.JsonElement mcName = object.get("mc");
                final com.google.gson.JsonElement username = object.get("username");

                if (mcName != null && username != null && !mcName.isJsonNull() && !username.isJsonNull()) {
                    final com.google.gson.JsonElement role = object.get("role");
                    final String roleName = role != null && !role.isJsonNull() ? role.getAsString() : "Default";

                    roster.put(mcName.getAsString(),
                            new UserRoster.Entry(username.getAsString(), roleName));
                }
            }

            return roster;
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
