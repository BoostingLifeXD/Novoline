package cc.novoline.auth;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Pure, defensive parsers for responses from the authentication service. */
final class AuthResponses {

    private static final String DEFAULT_ROLE = UserRole.DEFAULT;

    private AuthResponses() {
        throw new UnsupportedOperationException();
    }

    private static JsonObject parseObject(String body) {
        try {
            final JsonElement root = body == null ? null : new JsonParser().parse(body);
            return root != null && root.isJsonObject() ? root.getAsJsonObject() : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    static VerifyResult parseVerifyResponse(String body) {
        final JsonObject object = parseObject(body);
        if (object == null || !isTrue(object.get("ok"))) {
            return new VerifyResult(false, DEFAULT_ROLE);
        }
        final String role = readString(object.get("role"));
        return new VerifyResult(true, role == null ? DEFAULT_ROLE : role);
    }

    /** Allow an empty 2xx acknowledgement, but honour an explicit JSON rejection. */
    static boolean muteAccepted(int status, String body) {
        if (status < 200 || status >= 300 || body == null) {
            return false;
        }
        final String reply = body.trim();
        if (reply.isEmpty() || "OK".equalsIgnoreCase(reply) || "true".equals(reply)) {
            return true;
        }
        final JsonObject object = parseObject(reply);
        return object != null && isTrue(object.get("ok"));
    }

    private static JsonArray rosterUsers(String body) {
        final JsonObject object = parseObject(body);
        if (object == null || object.has("ok") && !isTrue(object.get("ok"))) {
            return new JsonArray();
        }
        final JsonElement users = object.get("users");
        return users != null && users.isJsonArray() ? users.getAsJsonArray() : new JsonArray();
    }

    /** IRC uses client usernames. The display map drops missing or duplicate Minecraft names. */
    static Map<String, String> parseIrcRoles(String body) {
        final Map<String, String> roles = new LinkedHashMap<>();
        for (JsonElement element : rosterUsers(body)) {
            if (!element.isJsonObject()) {
                continue;
            }
            final JsonObject user = element.getAsJsonObject();
            final String username = IrcCodec.normalizeUsername(readString(user.get("username")));
            if (username.isEmpty()) {
                continue;
            }
            final String role = UserRole.canonical(readString(user.get("role")));
            if (roles.containsKey(username) && !Objects.equals(role, roles.get(username))) {
                // Keep ambiguous names unverified even if another matching row follows.
                roles.put(username, null);
            } else {
                roles.put(username, role);
            }
        }
        return roles;
    }

    private static boolean isTrue(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()
                && value.getAsBoolean();
    }

    static Map<String, UserRoster.Entry> parseRosterResponse(String body) {
        final Map<String, UserRoster.Entry> roster = new LinkedHashMap<>();
        try {
            for (JsonElement element : rosterUsers(body)) {
                if (element == null || !element.isJsonObject()) {
                    continue;
                }

                final JsonObject object = element.getAsJsonObject();
                final String mcName = readString(object.get("mc"));
                final String username = readString(object.get("username"));

                if (mcName == null || username == null) {
                    continue;
                }

                final String role = readString(object.get("role"));
                roster.put(mcName, new UserRoster.Entry(username, role == null ? DEFAULT_ROLE : role));
            }
        } catch (RuntimeException e) {
            return new LinkedHashMap<>();
        }

        return roster;
    }

    private static String readString(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }

        final String value = element.getAsString();
        return value.isEmpty() ? null : value;
    }

    static final class VerifyResult {
        final boolean ok;
        final String role;

        VerifyResult(boolean ok, String role) {
            this.ok = ok;
            this.role = role;
        }
    }
}
