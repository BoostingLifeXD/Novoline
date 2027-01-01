package cc.novoline.auth;

import java.util.Locale;

/**
 * User groups ("用户组") and their display colours. The group name itself is never
 * shown; users are told apart only by the colour of their username.
 *
 * <ul>
 *   <li>Default - light green</li>
 *   <li>Beta    - aqua / cyan</li>
 *   <li>Admin   - red</li>
 *   <li>Youtube - pink</li>
 * </ul>
 */
public final class UserRole {

    public static final String ADMIN = "Admin";
    public static final String BETA = "Beta";
    public static final String DEFAULT = "Default";
    public static final String YOUTUBE = "Youtube";

    private static final String DEFAULT_COLOR = "\u00A7a";

    private UserRole() {
        throw new UnsupportedOperationException();
    }

    /** Unknown roles can use the default colour without granting Default's permissions. */
    static String canonical(String role) {
        switch (role == null ? "" : IrcCodec.trimWhitespace(role).toLowerCase(Locale.ROOT)) {
            case "admin":
                return ADMIN;
            case "beta":
                return BETA;
            case "youtube":
                return YOUTUBE;
            case "default":
                return DEFAULT;
            default:
                return null;
        }
    }

    /** @return the Minecraft colour code (e.g. {@code "§a"}) for {@code role}. */
    public static String colorCode(String role) {
        final String group = canonical(role);
        if (ADMIN.equals(group)) {
            return "\u00A7c";
        }
        if (BETA.equals(group)) {
            return "\u00A7b";
        }
        if (YOUTUBE.equals(group)) {
            return "\u00A7d";
        }
        return DEFAULT_COLOR;
    }

    /** @return {@code username} wrapped in its group colour. */
    public static String colored(String username, String role) {
        return colorCode(role) + username;
    }
}
