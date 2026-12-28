package cc.novoline.auth;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * IRC channel shared by all clients: {@code .irc <text>} sends a message to the
 * auth server and every client polls for new messages and prints them in chat.
 */
public final class IrcClient {

    /** 与 UserAuth 保持一致的服务地址。 */
    private static final String BASE_URL = UserAuth.BASE_URL;

    private static final String SEND_PATH = "/irc/send";
    private static final String POLL_PATH = "/irc/poll";

    private static final int TIMEOUT_MS = 5000;

    /** Poll interval (ms). */
    private static final long POLL_INTERVAL_MS = 2000L;

    /** Last id we have already shown, so messages are not printed twice. */
    private static int lastId;

    private static long lastPollAt;
    private static boolean polling;

    private IrcClient() {
        throw new UnsupportedOperationException();
    }

    /** Entry point from EntityPlayerSP: handles {@code .irc <text>}. */
    public static boolean handleCommand(String message) {
        if (message == null) {
            return false;
        }

        final String trimmed = message.trim();

        if (!(trimmed.toLowerCase(java.util.Locale.ROOT).startsWith(".irc ") || trimmed.equalsIgnoreCase(".irc"))) {
            return false;
        }

        final String text = trimmed.length() > 4 ? trimmed.substring(5).trim() : "";

        if (text.isEmpty()) {
            print("§8[§bIRC§8] §7Usage: .irc <message>");
            return true;
        }

        send(text);
        return true;
    }

    /** Sends {@code text} to the channel in the background. */
    public static void send(String text) {
        final String username = cc.novoline.Novoline.getLocalUsername();

        final Thread thread = new Thread(() -> {
            try {
                // Only the client username is sent; the Minecraft name is not part
                // of the IRC identity (it is never displayed in the channel either).
                final String url = BASE_URL + SEND_PATH
                        + "?username=" + enc(username)
                        + "&text=" + enc(text);

                final HttpURLConnection connection = open(url);
                try {
                    connection.getResponseCode();
                } finally {
                    connection.disconnect();
                }
            } catch (Exception ignored) {
                Minecraft.getInstance().addScheduledTask(
                        () -> print("§8[§bIRC§8] §cFailed to send message."));
            }
        }, "novoline-irc-send");

        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Polls the server for new messages; called every tick, does network work
     * on a background thread at most once per {@link #POLL_INTERVAL_MS}.
     */
    public static void tick() {
        if (polling || System.currentTimeMillis() - lastPollAt < POLL_INTERVAL_MS) {
            return;
        }

        lastPollAt = System.currentTimeMillis();
        polling = true;

        final int since = lastId;

        final Thread thread = new Thread(() -> {
            try {
                final HttpURLConnection connection = open(BASE_URL + POLL_PATH + "?since=" + since);
                final String body;

                try {
                    if (connection.getResponseCode() != 200) {
                        return;
                    }

                    body = readBody(connection);
                } finally {
                    connection.disconnect();
                }

                final JsonElement root = new JsonParser().parse(body);

                if (root == null || !root.isJsonObject()) {
                    return;
                }

                final JsonElement messages = root.getAsJsonObject().get("messages");

                if (messages == null || !messages.isJsonArray()) {
                    return;
                }

                final JsonArray array = messages.getAsJsonArray();
                final java.util.List<String> lines = new java.util.ArrayList<>();
                int maxId = since;

                for (JsonElement element : array) {
                    if (!element.isJsonObject()) {
                        continue;
                    }

                    final JsonObject object = element.getAsJsonObject();
                    final int id = object.has("id") ? object.get("id").getAsInt() : 0;
                    maxId = Math.max(maxId, id);

                    if (id <= since) {
                        continue;
                    }

                    final String username = object.has("username") ? object.get("username").getAsString() : "?";
                    final String text = object.has("text") ? object.get("text").getAsString() : "";
                    final String role = object.has("role") && !object.get("role").isJsonNull()
                            ? object.get("role").getAsString() : UserRole.DEFAULT;

                    // Only the client username is shown (no Minecraft name), coloured
                    // by its user group.
                    lines.add("§8[§bIRC§8] " + UserRole.colored(username, role) + "§7: §f" + text);
                }

                lastId = maxId;

                if (!lines.isEmpty()) {
                    final Minecraft mc = Minecraft.getInstance();
                    mc.addScheduledTask(() -> {
                        for (String line : lines) {
                            print(line);
                        }
                    });
                }
            } catch (Exception ignored) {
                // polling will retry on the next interval
            } finally {
                polling = false;
            }
        }, "novoline-irc-poll");

        thread.setDaemon(true);
        thread.start();
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "";
        }
    }

    private static HttpURLConnection open(String url) throws Exception {
        final HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setRequestProperty("User-Agent", "Novoline-Client");
        connection.connect();
        return connection;
    }

    private static String readBody(HttpURLConnection connection) throws Exception {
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

    private static void print(String message) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.ingameGUI != null && mc.ingameGUI.getChatGUI() != null) {
            mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(message));
        }
    }
}
