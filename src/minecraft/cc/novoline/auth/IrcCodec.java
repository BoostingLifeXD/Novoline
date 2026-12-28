package cc.novoline.auth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Pure text handling for the shared IRC channel. */
public final class IrcCodec {

    private static final String COMMAND_PREFIX = ".irc";

    private IrcCodec() {
        throw new UnsupportedOperationException();
    }

    /**
     * Returns the trimmed message text for an IRC command, or {@code null} if
     * {@code input} is not an IRC command. A command with no text returns an
     * empty string.
     */
    public static String parseMessage(String input) {
        if (input == null) {
            return null;
        }

        final String trimmed = input.trim();

        if (!trimmed.regionMatches(true, 0, COMMAND_PREFIX, 0, COMMAND_PREFIX.length())
                || (trimmed.length() > COMMAND_PREFIX.length()
                && !Character.isWhitespace(trimmed.charAt(COMMAND_PREFIX.length())))) {
            return null;
        }

        return trimmed.length() > COMMAND_PREFIX.length()
                ? trimmed.substring(COMMAND_PREFIX.length()).trim() : "";
    }

    /** Formats a message returned by the channel using the established colours. */
    public static String formatChannelLine(String username, String role, String text) {
        final String safeUsername = username == null || username.trim().isEmpty() ? "?" : username;
        return "\u00A78[\u00A7bIRC\u00A78] " + UserRole.colored(safeUsername, role)
                + "\u00A77: \u00A7f" + (text == null ? "" : text);
    }

    /** Encodes one query parameter value using UTF-8. */
    public static String encodeQueryParam(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8.name());
        } catch (Exception ignored) {
            return "";
        }
    }
}
