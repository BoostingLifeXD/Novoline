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
        final String body = IrcCodec.parseMessage(input);

        if (body == null) {
            return null;
        }

        if (body.isEmpty()) {
            return new Command(Type.MESSAGE, "", "");
        }

        int separator = firstWhitespace(body);
        final String verb = separator < 0 ? body : body.substring(0, separator);
        final String argument = separator < 0 ? "" : trimWhitespace(body.substring(separator));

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
        if (type == null || type == Type.INVALID) {
            return false;
        }

        if (type == Type.MUTE || type == Type.UNMUTE) {
            return UserRole.ADMIN.equals(UserRole.canonical(role));
        }

        return true;
    }

    static boolean isSelf(String username, String target) {
        return IrcCodec.normalizeUsername(username).equals(IrcCodec.normalizeUsername(target));
    }

    static boolean canBeMuted(String role) {
        final String group = UserRole.canonical(role);
        return group != null && !UserRole.ADMIN.equals(group);
    }

    public static String usageMessage() {
        return PREFIX + "§7Usage: .irc <message> | .irc clear | .irc mute <username> | .irc unmute <username> | .irc help";
    }

    public static String helpMessage() {
        return PREFIX + "§7.irc <message>, .irc clear, .irc help. "
                + "Only Admins can use .irc mute <username> or .irc unmute <username> on other groups.";
    }

    public static String permissionDeniedMessage() {
        return PREFIX + "§cOnly Admins can mute or unmute users.";
    }

    static String protectedTargetMessage() {
        return PREFIX + "§cAdmins cannot be muted or unmuted.";
    }

    static String unknownTargetMessage(String target) {
        return PREFIX + "§cCould not verify the IRC role of " + target + ".";
    }

    static String pendingMessage(String target) {
        return PREFIX + "§7A mute change for " + target + " is already pending.";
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
            if (isWhitespace(value.charAt(i))) {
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
            if (isWhitespace(value.charAt(i))) {
                return false;
            }
        }

        return true;
    }

    private static String trimWhitespace(String value) {
        int start = 0;
        int end = value.length();

        while (start < end && isWhitespace(value.charAt(start))) {
            start++;
        }

        while (end > start && isWhitespace(value.charAt(end - 1))) {
            end--;
        }

        return value.substring(start, end);
    }

    private static boolean isWhitespace(char value) {
        return Character.isWhitespace(value) || Character.isSpaceChar(value);
    }
}
