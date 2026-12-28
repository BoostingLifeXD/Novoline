package cc.novoline.auth;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cached {@code Minecraft player name -> client user} roster fetched from the
 * auth server. Used so that every client sharing the server shows
 * {@code Name (username)} for all registered players, not only for itself.
 */
public final class UserRoster {

    /** How long a fetched roster is considered fresh (ms). */
    private static final long REFRESH_INTERVAL_MS = 60_000L;

    private static volatile Map<String, Entry> roster = Collections.emptyMap();
    private static volatile long lastFetchAt;
    private static volatile boolean fetching;

    private UserRoster() {
        throw new UnsupportedOperationException();
    }

    /** Roster entry: the client username plus its user group. */
    public static final class Entry {
        public final String username;
        public final String role;

        public Entry(String username, String role) {
            this.username = username;
            this.role = role;
        }
    }

    /** @return the client username for {@code playerName}, or {@code null} when unknown. */
    public static String getUsername(String playerName) {
        final Entry entry = getEntry(playerName);
        return entry == null ? null : entry.username;
    }

    /** @return the user group (Admin/Beta/Default/Youtube) for {@code playerName}. */
    public static String getRole(String playerName) {
        final Entry entry = getEntry(playerName);
        return entry == null ? null : entry.role;
    }

    private static Entry getEntry(String playerName) {
        if (playerName == null) {
            return null;
        }

        return roster.get(playerName);
    }

    /** @return all known mappings (never null). */
    public static Map<String, Entry> getRoster() {
        return roster;
    }

    /**
     * Refreshes the roster in the background when the cached copy is stale.
     * Safe to call every frame.
     */
    public static void ensureFresh() {
        if (fetching || System.currentTimeMillis() - lastFetchAt < REFRESH_INTERVAL_MS) {
            return;
        }

        refreshAsync();
    }

    /** Forces a background refresh right now (e.g. right after a successful login). */
    public static void refreshNow() {
        refreshAsync();
    }

    private static void refreshAsync() {
        if (fetching) {
            return;
        }

        fetching = true;

        final Thread thread = new Thread(() -> {
            try {
                final Map<String, Entry> fetched = UserAuth.fetchRoster();

                if (fetched != null) {
                    roster = Collections.unmodifiableMap(new LinkedHashMap<>(fetched));
                }
            } finally {
                lastFetchAt = System.currentTimeMillis();
                fetching = false;
            }
        }, "novoline-roster");

        thread.setDaemon(true);
        thread.start();
    }
}
