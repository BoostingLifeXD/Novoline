package cc.novoline.auth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Pure text handling for the shared IRC channel. */
public final class IrcCodec {

    private static final String COMMAND_PREFIX = ".irc";

    private IrcCodec() {
        throw new UnsupportedOperationException();
    }

    /** Returns whether {@code input} is an IRC command with a valid prefix boundary. */
    public static boolean isIrcCommand(String input) {
        if (input == null) {
            return false;
        }

        final int commandStart = firstNonWhitespace(input, 0);
        final int prefixEnd = commandStart + COMMAND_PREFIX.length();

        return prefixEnd <= input.length()
                && input.regionMatches(true, commandStart, COMMAND_PREFIX, 0, COMMAND_PREFIX.length())
                && (prefixEnd == input.length() || isWhitespace(input.charAt(prefixEnd)));
    }

    /**
     * Returns the trimmed message text for an IRC command, or {@code null} if
     * {@code input} is not an IRC command. A command with no text returns an
     * empty string.
     */
    public static String parseMessage(String input) {
        if (!isIrcCommand(input)) {
            return null;
        }

        final int commandStart = firstNonWhitespace(input, 0);
        final int messageStart = firstNonWhitespace(input, commandStart + COMMAND_PREFIX.length());

        if (messageStart >= input.length()) {
            return "";
        }

        return input.substring(messageStart, lastNonWhitespace(input) + 1);
    }

    static String normalizeUsername(String username) {
        return username == null ? "" : trimWhitespace(username).toLowerCase(Locale.ROOT);
    }

    /** Formats a message returned by the channel using the established colours. */
    public static String formatChannelLine(String username, String role, String text) {
        final String safeUsername = username == null || trimWhitespace(username).isEmpty() ? "?" : username;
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

    static String trimWhitespace(String value) {
        int start = firstNonWhitespace(value, 0);
        return start == value.length() ? "" : value.substring(start, lastNonWhitespace(value) + 1);
    }

    private static int firstNonWhitespace(String value, int start) {
        int index = start;

        while (index < value.length() && isWhitespace(value.charAt(index))) {
            index++;
        }

        return index;
    }

    private static int lastNonWhitespace(String value) {
        int index = value.length() - 1;

        while (index >= 0 && isWhitespace(value.charAt(index))) {
            index--;
        }

        return index;
    }

    static boolean isWhitespace(char value) {
        return Character.isWhitespace(value) || Character.isSpaceChar(value);
    }
}
