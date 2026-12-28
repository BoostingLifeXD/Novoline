package cc.novoline.auth;

import cc.novoline.Novoline;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.misc.IrcChat;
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
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IRC channel shared by all clients: {@code .irc <text>} sends a message to the
 * auth server and every client polls for new messages and prints them in chat.
 */
public final class IrcClient {

    /** 与 UserAuth 保持一致的服务地址。 */
    private static final String BASE_URL = UserAuth.BASE_URL;

    private static final String SEND_PATH = "/irc/send";
    private static final String POLL_PATH = "/irc/poll";
    private static final String MUTE_PATH = "/irc/mute";
    private static final Set<String> MUTED_USERS = ConcurrentHashMap.newKeySet();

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
        if (!IrcCodec.isIrcCommand(message)) {
            return false;
        }

        final String messageText = IrcCodec.parseMessage(message);

        if (messageText == null) {
            return false;
        }

        final IrcAdminCommands.Command command = IrcAdminCommands.parse(message);

        if (command == null) {
            return false;
        }

        switch (command.getType()) {
            case MESSAGE:
                if (messageText.isEmpty()) {
                    print(IrcAdminCommands.usageMessage());
                } else {
                    send(messageText);
                }
                break;
            case CLEAR: {
                final Minecraft mc = Minecraft.getInstance();
                if (mc.ingameGUI != null && mc.ingameGUI.getChatGUI() != null) {
                    mc.ingameGUI.getChatGUI().clearChatMessages();
                }
                break;
            }
            case MUTE:
            case UNMUTE:
                if (!IrcAdminCommands.canExecute(command.getType(), UserAuth.getLastRole())) {
                    print(IrcAdminCommands.permissionDeniedMessage());
                } else {
                    setMuted(command.getType(), command.getTarget());
                }
                break;
            case HELP:
                print(IrcAdminCommands.helpMessage());
                break;
            case INVALID:
                print(IrcAdminCommands.usageMessage());
                break;
            default:
                return false;
        }

        return true;
    }

    /** Updates the server mute state and this client's message filter. */
    private static void setMuted(final IrcAdminCommands.Type type, final String target) {
        final boolean muted = type == IrcAdminCommands.Type.MUTE;
        final String username = cc.novoline.Novoline.getLocalUsername();

        final Thread thread = new Thread(() -> {
            try {
                final String url = BASE_URL + MUTE_PATH
                        + "?username=" + IrcCodec.encodeQueryParam(username)
                        + "&target=" + IrcCodec.encodeQueryParam(target)
                        + "&muted=" + muted;

                final HttpURLConnection connection = open(url);
                final int responseCode;
                try {
                    responseCode = connection.getResponseCode();
                } finally {
                    connection.disconnect();
                }

                final Minecraft mc = Minecraft.getInstance();
                if (responseCode >= 200 && responseCode < 300) {
                    mc.addScheduledTask(() -> {
                        final String normalizedTarget = normalizeUsername(target);
                        if (muted) {
                            MUTED_USERS.add(normalizedTarget);
                        } else {
                            MUTED_USERS.remove(normalizedTarget);
                        }
                        print(IrcAdminCommands.confirmation(type, target));
                    });
                } else {
                    mc.addScheduledTask(() -> print(IrcAdminCommands.requestFailed(type, target)));
                }
            } catch (Exception ignored) {
                Minecraft.getInstance().addScheduledTask(
                        () -> print(IrcAdminCommands.requestFailed(type, target)));
            }
        }, "novoline-irc-mute");

        thread.setDaemon(true);
        thread.start();
    }

    /** Sends {@code text} to the channel in the background. */
    public static void send(String text) {
        final String message = text == null ? "" : text.trim();

        if (message.isEmpty()) {
            return;
        }

        if (!isIrcSendingAllowed()) {
            print("§8[§bIRC§8] §cSending via .irc is disabled.");
            return;
        }

        final String username = Novoline.getLocalUsername();

        final Thread thread = new Thread(() -> {
            try {
                // Only the client username is sent; the Minecraft name is not part
                // of the IRC identity (it is never displayed in the channel either).
                final String url = BASE_URL + SEND_PATH
                        + "?username=" + IrcCodec.encodeQueryParam(username)
                        + "&text=" + IrcCodec.encodeQueryParam(message);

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

                    final String username = object.has("username") && !object.get("username").isJsonNull()
                            ? object.get("username").getAsString() : "?";
                    final String text = object.has("text") && !object.get("text").isJsonNull()
                            ? object.get("text").getAsString() : "";
                    final String role = object.has("role") && !object.get("role").isJsonNull()
                            ? object.get("role").getAsString() : UserRole.DEFAULT;

                    if (isMuted(username)) {
                        continue;
                    }

                    // Only the client username is shown (no Minecraft name), coloured
                    // by its user group.
                    lines.add(IrcCodec.formatChannelLine(username, role, text));
                }

                lastId = maxId;

                if (!lines.isEmpty() && shouldShowIrcMessages()) {
                    final Minecraft mc = Minecraft.getInstance();
                    mc.addScheduledTask(() -> {
                        if (shouldShowIrcMessages()) {
                            for (String line : lines) {
                                print(line);
                            }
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

    private static boolean isMuted(String username) {
        return username != null && MUTED_USERS.contains(normalizeUsername(username));
    }

    private static boolean shouldShowIrcMessages() {
        final IrcChat module = getIrcChatModule();
        return module == null || module.isEnabled() && module.shouldShowMessages();
    }

    private static boolean isIrcSendingAllowed() {
        final IrcChat module = getIrcChatModule();
        return module == null || module.canSendMessages();
    }

    private static IrcChat getIrcChatModule() {
        final Novoline novoline = Novoline.getInstance();
        if (novoline == null) {
            return null;
        }

        final ModuleManager moduleManager = novoline.getModuleManager();
        if (moduleManager == null || !moduleManager.isRegistered(IrcChat.class)) {
            return null;
        }

        return moduleManager.getModule(IrcChat.class);
    }

    private static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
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
