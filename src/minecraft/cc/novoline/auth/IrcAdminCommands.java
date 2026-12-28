package cc.novoline.auth;

/** Pure-Java parsing and formatting for the client-side IRC commands. */
public final class IrcAdminCommands {

    private static final String PREFIX = "§8[§bIRC§8] ";

    public enum Type {
        MESSAGE,
        CLEAR,
        MUTE,
        UNMUTE,
        HELP,
        INVALID
    }

    public static final class Command {
        private final Type type;
        private final String text;
        private final String target;

        private Command(Type type, String text, String target) {
            this.type = type;
            this.text = text;
            this.target = target;
        }

        public Type getType() {
            return type;
        }

        public String getText() {
            return text;
        }

        public String getTarget() {
            return target;
        }
    }

    private IrcAdminCommands() {
        throw new UnsupportedOperationException();
    }

    /** Returns {@code null} when {@code input} is not an IRC command. */
    public static Command parse(String input) {
        if (input == null) {
            return null;
        }

        final String trimmed = input.trim();

        if (!trimmed.regionMatches(true, 0, ".irc", 0, 4)
                || (trimmed.length() > 4 && !Character.isWhitespace(trimmed.charAt(4)))) {
            return null;
        }

        final String body = trimmed.length() > 4 ? trimmed.substring(4).trim() : "";

        if (body.isEmpty()) {
            return new Command(Type.MESSAGE, "", "");
        }

        int separator = firstWhitespace(body);
        final String verb = separator < 0 ? body : body.substring(0, separator);
        final String argument = separator < 0 ? "" : body.substring(separator).trim();

        if ("clear".equalsIgnoreCase(verb)) {
            return new Command(argument.isEmpty() ? Type.CLEAR : Type.INVALID, "", "");
        }

        if ("help".equalsIgnoreCase(verb)) {
            return new Command(argument.isEmpty() ? Type.HELP : Type.INVALID, "", "");
        }

        if ("mute".equalsIgnoreCase(verb) || "unmute".equalsIgnoreCase(verb)) {
            final Type type = "mute".equalsIgnoreCase(verb) ? Type.MUTE : Type.UNMUTE;
            return new Command(isSingleUsername(argument) ? type : Type.INVALID, "", argument);
        }

        return new Command(Type.MESSAGE, body, "");
    }

    /** Mute and unmute are restricted to the role returned by the auth server. */
    public static boolean canExecute(Type type, String role) {
        if (type == null) {
            return false;
        }

        if (type == Type.MUTE || type == Type.UNMUTE) {
            return UserRole.ADMIN.equals(role);
        }

        return true;
    }

    public static String usageMessage() {
        return PREFIX + "§7Usage: .irc <message> | .irc clear | .irc mute <username> | .irc unmute <username> | .irc help";
    }

    public static String helpMessage() {
        return PREFIX + "§7Commands: .irc <message>, .irc clear, .irc mute <username>, .irc unmute <username>, .irc help";
    }

    public static String permissionDeniedMessage() {
        return PREFIX + "§cOnly admins can mute or unmute users.";
    }

    public static String confirmation(Type type, String username) {
        if (type == Type.MUTE) {
            return PREFIX + "§7Muted " + username + ".";
        }

        if (type == Type.UNMUTE) {
            return PREFIX + "§7Unmuted " + username + ".";
        }

        return usageMessage();
    }

    public static String requestFailed(Type type, String username) {
        final String action = type == Type.UNMUTE ? "unmute" : "mute";
        return PREFIX + "§cFailed to " + action + " " + username + ".";
    }

    private static int firstWhitespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i))) {
                return i;
            }
        }

        return -1;
    }

    private static boolean isSingleUsername(String value) {
        if (value.isEmpty()) {
            return false;
        }

        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i))) {
                return false;
            }
        }

        return true;
    }
}
