package cc.novoline.auth;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;

import java.io.IOException;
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
        if (username == null || uid == null || IrcCodec.trimWhitespace(username).isEmpty()
                || IrcCodec.trimWhitespace(uid).isEmpty()) {
            return false;
        }

        final Minecraft client = Minecraft.getInstance();
        final Session session = client == null ? null : client.getSession();
        try {
            final AuthResponses.VerifyResult result = requestVerification(username, uid, HwId.get(),
                    session == null ? "" : session.getUsername());
            if (result.ok) {
                lastVerified = new UserRoster.Entry(username, result.role);
            }
            return result.ok;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    static AuthResponses.VerifyResult requestVerification(String username, String uid, String hwid, String mc)
            throws IOException {
        final String url = BASE_URL + VERIFY_PATH
                + "?username=" + IrcCodec.encodeQueryParam(username)
                + "&uid=" + IrcCodec.encodeQueryParam(uid)
                + "&hwid=" + IrcCodec.encodeQueryParam(hwid)
                + "&mc=" + IrcCodec.encodeQueryParam(mc);
        return AuthResponses.parseVerifyResponse(AuthHttp.get(url));
    }

    /** The role returned by the last successful {@link #verify(String, String)}. */
    public static String getLastRole() {
        return lastVerified.role;
    }

    static UserRoster.Entry getVerifiedUser(String username) {
        final UserRoster.Entry verified = lastVerified;
        return username != null && !IrcCodec.trimWhitespace(username).isEmpty() && username.equals(verified.username)
                ? verified : null;
    }

    /**
     * Fetches the player-name -> client user roster from the auth server.
     *
     * @return the roster, or {@code null} when the request failed.
     */
    public static Map<String, UserRoster.Entry> fetchRoster() {
        return AuthResponses.parseRosterResponse(fetchRosterBody());
    }

    /** Called on the IRC worker. A cached display role may be stale or defaulted. */
    static Map<String, String> fetchIrcRoles() {
        return AuthResponses.parseIrcRoles(fetchRosterBody());
    }

    private static String fetchRosterBody() {
        try {
            return AuthHttp.get(BASE_URL + ROSTER_PATH);
        } catch (IOException | SecurityException e) {
            return null;
        }
    }
}
