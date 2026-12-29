package cc.novoline.auth;

import cc.novoline.auth.IrcAdminCommands.Type;

import java.util.HashMap;
import java.util.Map;

/** Offline checks for IRC commands, auth responses and the local mute filter. */
public final class IrcAdminCommandsTest {
    public static void main(String[] args) {
        commands();
        permissions();
        roster();
        roleMatrix();
        responses();
        filtering();
        System.out.println("PASS IRC commands, role checks, roster matching and mute filtering");
    }

    private static void commands() {
        check(IrcAdminCommands.parse(null) == null, "null input");
        check(IrcAdminCommands.parse(".ircmute Bob") == null, "prefix boundary");
        check(IrcAdminCommands.parse(".irc").getText().isEmpty(), "empty command");
        check(IrcAdminCommands.parse(".irc clear").getType() == Type.CLEAR, "clear");
        check(IrcAdminCommands.parse(".irc HELP").getType() == Type.HELP, "help");
        check(IrcAdminCommands.parse(".irc muteD Alice").getText().equals("muteD Alice"), "ordinary text");
        for (String bad : new String[] {"mute", "unmute  ", "mute Bob Alice", "unmute Bob\u00a0Alice"}) {
            check(IrcAdminCommands.parse(".irc " + bad).getType() == Type.INVALID, bad);
        }
        IrcAdminCommands.Command mute = IrcAdminCommands.parse(" .IRC\tMuTe\u00a0Ab&C  ");
        check(mute.getType() == Type.MUTE && "Ab&C".equals(mute.getTarget()), "target case");
        check("Ab%26C".equals(IrcCodec.encodeQueryParam(mute.getTarget())), "query encoding");
        check(IrcAdminCommands.parse(".irc UNmute Bob").getType() == Type.UNMUTE, "unmute");
        check(IrcAdminCommands.helpMessage().contains("Only Admins"), "help policy");
        check(IrcAdminCommands.confirmation(Type.UNMUTE, "Bob").endsWith("Unmuted Bob."), "confirmation");
    }

    private static void permissions() {
        for (Type verb : new Type[] {Type.MUTE, Type.UNMUTE}) {
            for (String role : new String[] {null, "", "Owner", "Admin2", "Beta", "Default", "Youtube"}) {
                check(!IrcAdminCommands.canExecute(verb, role), verb + " by " + role);
            }
            check(IrcAdminCommands.canExecute(verb, "Admin"), "verified admin");
            check(IrcAdminCommands.canExecute(verb, " aDmIn "), "normalized admin");
        }
        check(!IrcAdminCommands.canExecute(null, "Admin"), "missing verb");
        check(!IrcAdminCommands.canExecute(Type.INVALID, "Admin"), "invalid verb");
        for (Type verb : new Type[] {Type.CLEAR, Type.HELP, Type.MESSAGE}) {
            check(IrcAdminCommands.canExecute(verb, null), "ordinary " + verb);
        }
        check(IrcAdminCommands.isSelf(" Alice ", "aLiCe"), "self");
        check(!IrcAdminCommands.isSelf("Alice", "Alicia"), "other");
        for (String role : new String[] {null, "", "Owner", "Admin", " ADMIN "}) {
            check(!IrcAdminCommands.canBeMuted(role), "protected " + role);
        }
        for (String role : new String[] {"Default", "beta", " Youtube "}) {
            check(IrcAdminCommands.canBeMuted(role), "allowed " + role);
        }
        check(!IrcAdminCommands.canExecute(Type.MUTE,
                AuthResponses.parseVerifyResponse("{\"ok\":false,\"role\":\"Admin\"}").role), "failed login");
    }

    private static void roster() {
        String users = "{\"users\":[null,{\"mc\":\"Alice\",\"username\":\"Bob\",\"role\":\"Beta\"},"
                + "{\"mc\":\"Alice\",\"username\":\"Alice\",\"role\":\" ADMIN \"},"
                + "{\"username\":\"Sue\",\"role\":\"Default\"}]}";
        Map<String, String> roles = AuthResponses.parseIrcRoles(users);
        check("Admin".equals(roles.get("alice")), "Admin target");
        check("Beta".equals(roles.get("bob")), "client name despite duplicate mc");
        check("Default".equals(roles.get("sue")), "explicit role without mc");
        check(roles.get("unknown") == null, "absent");
        check(AuthResponses.parseRosterResponse(users).size() == 1, "display roster still keyed by mc");
        String missing = "{\"users\":[{\"mc\":\"Steve\",\"username\":\"Bob\"}]}";
        check("Default".equals(AuthResponses.parseRosterResponse(missing).get("Steve").role), "display fallback");
        check(AuthResponses.parseIrcRoles(missing).get("bob") == null, "no role fallback for moderation");
        for (String bad : new String[] {null, "", "{", "{}", "{\"users\":false}",
                "{\"ok\":false,\"users\":[{\"username\":\"Bob\",\"role\":\"Default\"}]}",
                "{\"users\":[{\"mc\":\"Bob\",\"username\":\"Sue\",\"role\":\"Beta\"}]}",
                "{\"users\":[{\"username\":\"Bob\"}]}",
                "{\"users\":[{\"username\":\"Bob\",\"role\":1}]}",
                "{\"users\":[{\"username\":\"Bob\",\"role\":\"Owner\"}]}",
                "{\"users\":[{\"username\":\"Bob\",\"role\":\"Beta\"},{\"username\":\"bob\",\"role\":\"Admin\"},"
                        + "{\"username\":\"BOB\",\"role\":\"Beta\"}]}"}) {
            check(AuthResponses.parseIrcRoles(bad).get("bob") == null, "unverified target " + bad);
        }
    }

    private static void roleMatrix() {
        IrcMutes mutes = new IrcMutes();
        Map<String, String> roles = new HashMap<>();
        String[] groups = {null, "Admin", "Beta", "Default", "Youtube"};
        for (Type type : new Type[] {Type.MUTE, Type.UNMUTE}) {
            for (String caller : groups) {
                roles.put("alice", caller);
                for (String target : groups) {
                    roles.put("bob", target);
                    boolean allowed = "Admin".equals(caller) && target != null && !"Admin".equals(target);
                    check(mutes.begin("Bob"), "new request");
                    String denial = mutes.checkRoles(type, "ALICE", " bob ", roles);
                    check((denial == null) == allowed, type + " by " + caller + " on " + target);
                    check(mutes.finish("BOB", true) == allowed, "only authorized changes may complete");
                }
            }
        }
    }

    private static void responses() {
        check(AuthResponses.muteAccepted(204, ""), "status only");
        check(AuthResponses.muteAccepted(200, "OK"), "plain acknowledgement");
        check(AuthResponses.muteAccepted(200, "true"), "boolean acknowledgement");
        check(AuthResponses.muteAccepted(200, "{\"ok\":true}"), "JSON acknowledgement");
        for (String bad : new String[] {null, "{", "{}", "false", "denied", "{\"ok\":false}", "{\"ok\":\"true\"}"}) {
            check(!AuthResponses.muteAccepted(200, bad), "rejected response " + bad);
        }
        for (int status : new int[] {199, 300, 403, 500}) {
            check(!AuthResponses.muteAccepted(status, "{\"ok\":true}"), "rejected status " + status);
        }
        check(AuthResponses.parseVerifyResponse("{\"ok\":true,\"role\":\"Admin\"}").ok, "login success");
        check(!AuthResponses.parseVerifyResponse("{\"ok\":\"true\",\"role\":\"Admin\"}").ok, "invalid login");
    }

    private static void filtering() {
        IrcMutes mutes = new IrcMutes();
        Map<String, String> roles = AuthResponses.parseIrcRoles(
                "{\"users\":[{\"username\":\"Alice\",\"role\":\"Admin\"},{\"username\":\"Bob\",\"role\":\"Beta\"}]}");
        check(mutes.begin("Bob") && !mutes.begin("BOB"), "one pending change");
        check(!mutes.finish("Bob", true), "no completion before role check");
        authorize(mutes, Type.MUTE, roles);
        check(!mutes.finish("Bob", false) && !mutes.shouldHide("Bob", "Beta"), "rejected mute");
        authorize(mutes, Type.MUTE, roles);
        check(mutes.finish("Bob", true) && !mutes.finish("BOB", true), "one completion");
        check(mutes.shouldHide(" bob ", "Default"), "muted user");
        check(!mutes.shouldHide("Sue", "Youtube"), "different user");
        check(!mutes.shouldHide("Bob", null), "missing role");
        check(!mutes.shouldHide("Bob", "Owner"), "unverified role");
        authorize(mutes, Type.UNMUTE, roles);
        check(!mutes.finish("Bob", false), "rejected unmute");
        check(mutes.shouldHide("Bob", "Beta"), "failed unmute keeps filter");
        authorize(mutes, Type.MUTE, roles);
        check(!mutes.shouldHide("BOB", " admin "), "promotion");
        check(!mutes.finish("Bob", true), "late mute response");
        check(!mutes.shouldHide("bob", "Beta"), "old mute was discarded");
        check(mutes.begin("Bob") && !mutes.shouldHide("BOB", "Admin"), "promotion during roster lookup");
        check(mutes.checkRoles(Type.MUTE, "Alice", "Bob", roles) != null, "promotion overrides stale lookup");
        check(!mutes.finish("Bob", false), "cancelled request");
        authorize(mutes, Type.MUTE, roles);
        check(mutes.finish("Bob", true) && mutes.shouldHide("Bob", "Youtube"), "new mute after demotion");
        authorize(mutes, Type.UNMUTE, roles);
        check(mutes.finish("bob", true) && !mutes.shouldHide("Bob", "Beta"), "unmute");
        authorize(mutes, Type.MUTE, roles);
        check(mutes.finish("Bob", true), "mute before roster promotion");
        roles.put("bob", "Admin");
        check(mutes.begin("Bob") && mutes.checkRoles(Type.UNMUTE, "Alice", "Bob", roles) != null, "Admin target");
        check(!mutes.finish("Bob", true) && !mutes.shouldHide("Bob", "Beta"), "roster clears stale mute");
        check(IrcCodec.formatChannelLine("Bob", " ADMIN ", "Hi").contains("\u00a7cBob"), "Admin colour");
    }

    private static void authorize(IrcMutes mutes, Type type, Map<String, String> roles) {
        check(mutes.begin("Bob"), "request started");
        check(mutes.checkRoles(type, "Alice", "Bob", roles) == null, "roster allows " + type);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
