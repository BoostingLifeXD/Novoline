package cc.novoline.auth;

import java.util.Map;

public final class AuthResponsesTest {
    public static void main(String[] args) {
        for (String bad : new String[] {null, "[]", "{}", "{\"users\":null}", "{\"ok\":false,\"users\":[]}",
                "{\"users\":[]} extra", "{\"users\":[", "{users:[]}"}) {
            check(AuthResponses.parseRosterResponse(bad) == null, "invalid roster must preserve snapshot");
            check(AuthResponses.parseIrcRoles(bad).isEmpty(), "invalid roster must not supply roles");
        }
        check(AuthResponses.parseRosterResponse("{\"users\":[]}").isEmpty(), "valid empty roster clears snapshot");
        Map<String, UserRoster.Entry> rows = AuthResponses.parseRosterResponse("{\"users\":[null,{},"
                + "{\"mc\":\"\u00a0\",\"username\":\"Alpha\"},{\"mc\":\"P\",\"username\":\" \"},"
                + "{\"mc\":\"Q\",\"username\":\"Beta\",\"role\":\"  \"}]}");
        check(rows.size() == 1 && UserRole.DEFAULT.equals(rows.get("Q").role), "skip blank names, default blank role");

        for (String bad : new String[] {"{ok:true}", "{'ok':true}", "{\"ok\":false,\"ok\":true}",
                "{\"ok\":true}{}", "{\"ok\":1}", "{\"ok\":[true]}"}) {
            check(!AuthResponses.parseVerifyResponse(bad).ok, "reject malformed verification");
            check(!AuthResponses.muteAccepted(200, bad), "reject malformed mute response");
        }
        check(!AuthResponses.parseVerifyResponse(deepReply()).ok, "reject excessive nesting");
        check(!AuthResponses.muteAccepted(200, "\u0000"), "NUL is not an empty acknowledgement");
        check(AuthResponses.parseVerifyResponse("{\"ok\":true,\"extra\":[{\"label\":\"[\\\"\"}]}").ok,
                "allow normal extensions and escaped quotes");
        check(AuthResponses.parseIrcRoles("{\"users\":[{\"username\":\"A\",\"role\":\"Beta\",\"role\":\"Admin\"}]}")
                .isEmpty(), "conflicting fields are invalid");
        System.out.println("PASS auth JSON, roster snapshots and malformed replies");
    }

    private static String deepReply() {
        StringBuilder body = new StringBuilder("{\"ok\":true,\"extra\":");
        for (int i = 0; i < 10000; i++) body.append('[');
        for (int i = 0; i < 10000; i++) body.append(']');
        return body.append('}').toString();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
