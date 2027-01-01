package cc.novoline.auth;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Pure, defensive parsers for responses from the authentication service. */
final class AuthResponses {

    private static final String DEFAULT_ROLE = UserRole.DEFAULT;
    private static final TypeAdapter<JsonElement> VALUE = new Gson().getAdapter(JsonElement.class);
    private static final int MAX_DEPTH = 32;

    private AuthResponses() {
        throw new UnsupportedOperationException();
    }

    private static JsonObject parseObject(String body) {
        if (body == null) {
            return null;
        }
        try (JsonReader reader = new JsonReader(new StringReader(body))) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                return null;
            }
            final JsonObject root = readValue(reader, 0).getAsJsonObject();
            return reader.peek() == JsonToken.END_DOCUMENT ? root : null;
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    // JsonParser enables lenient syntax and silently overwrites duplicate fields.
    private static JsonElement readValue(JsonReader reader, int depth) throws IOException {
        if (depth > MAX_DEPTH) {
            throw new IOException("Response nesting too deep");
        }
        switch (reader.peek()) {
            case BEGIN_OBJECT:
                JsonObject object = new JsonObject();
                reader.beginObject();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    if (object.has(name)) {
                        throw new IOException("Duplicate response field");
                    }
                    object.add(name, readValue(reader, depth + 1));
                }
                reader.endObject();
                return object;
            case BEGIN_ARRAY:
                JsonArray array = new JsonArray();
                reader.beginArray();
                while (reader.hasNext()) {
                    array.add(readValue(reader, depth + 1));
                }
                reader.endArray();
                return array;
            default:
                return VALUE.read(reader);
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
        final String reply = IrcCodec.trimWhitespace(body);
        if (reply.isEmpty() || "OK".equalsIgnoreCase(reply) || "true".equals(reply)) {
            return true;
        }
        final JsonObject object = parseObject(reply);
        return object != null && isTrue(object.get("ok"));
    }

    static JsonArray responseArray(String body, String field) {
        final JsonObject object = parseObject(body);
        if (object == null || object.has("ok") && !isTrue(object.get("ok"))) {
            return null;
        }
        final JsonElement value = object.get(field);
        return value != null && value.isJsonArray() ? value.getAsJsonArray() : null;
    }

    /** IRC uses client usernames. The display map drops missing or duplicate Minecraft names. */
    static Map<String, String> parseIrcRoles(String body) {
        final Map<String, String> roles = new LinkedHashMap<>();
        final JsonArray users = responseArray(body, "users");
        if (users == null) {
            return roles;
        }
        for (JsonElement element : users) {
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

    /** A malformed envelope must not clear the cached roster. A valid empty array can. */
    static Map<String, UserRoster.Entry> parseRosterResponse(String body) {
        final JsonArray users = responseArray(body, "users");
        if (users == null) {
            return null;
        }
        final Map<String, UserRoster.Entry> roster = new LinkedHashMap<>();
        for (JsonElement element : users) {
            if (!element.isJsonObject()) {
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
        return roster;
    }

    static String readString(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }

        final String value = element.getAsString();
        return IrcCodec.trimWhitespace(value).isEmpty() ? null : value;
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
