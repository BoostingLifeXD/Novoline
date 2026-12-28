package cc.novoline.auth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.Map;

/** Pure, defensive parsers for responses from the authentication service. */
final class AuthResponses {

    private static final String DEFAULT_ROLE = "Default";

    private AuthResponses() {
        throw new UnsupportedOperationException();
    }

    static VerifyResult parseVerifyResponse(String body) {
        if (body == null || body.trim().isEmpty()) {
            return new VerifyResult(false, DEFAULT_ROLE);
        }

        try {
            final JsonElement root = new JsonParser().parse(body);

            if (root == null || !root.isJsonObject()) {
                return new VerifyResult(false, DEFAULT_ROLE);
            }

            final JsonObject object = root.getAsJsonObject();
            final JsonElement ok = object.get("ok");

            if (ok == null || !ok.isJsonPrimitive() || !ok.getAsJsonPrimitive().isBoolean()
                    || !ok.getAsBoolean()) {
                return new VerifyResult(false, DEFAULT_ROLE);
            }

            final String role = readString(object.get("role"));
            return new VerifyResult(true, role == null ? DEFAULT_ROLE : role);
        } catch (RuntimeException e) {
            return new VerifyResult(false, DEFAULT_ROLE);
        }
    }

    static Map<String, UserRoster.Entry> parseRosterResponse(String body) {
        final Map<String, UserRoster.Entry> roster = new LinkedHashMap<>();

        if (body == null || body.trim().isEmpty()) {
            return roster;
        }

        try {
            final JsonElement root = new JsonParser().parse(body);

            if (root == null || !root.isJsonObject()) {
                return roster;
            }

            final JsonElement users = root.getAsJsonObject().get("users");

            if (users == null || !users.isJsonArray()) {
                return roster;
            }

            for (JsonElement element : users.getAsJsonArray()) {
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
