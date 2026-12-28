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

    /** @return the Minecraft colour code (e.g. {@code "§a"}) for {@code role}. */
    public static String colorCode(String role) {
        if (role == null || role.trim().isEmpty()) {
            return DEFAULT_COLOR;
        }

        switch (role.trim().toLowerCase(Locale.ROOT)) {
            case "admin":
                return "\u00A7c";
            case "beta":
                return "\u00A7b";
            case "youtube":
                return "\u00A7d";
            case "default":
            default:
                return DEFAULT_COLOR;
        }
    }

    /** @return {@code username} wrapped in its group colour. */
    public static String colored(String username, String role) {
        return colorCode(role) + username;
    }
}
