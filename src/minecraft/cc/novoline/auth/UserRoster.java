package cc.novoline.auth;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cached mapping from Minecraft player names to client usernames and roles,
 * fetched from the auth server. Readers see immutable snapshots, safely
 * published between the background refresh thread and client threads.
 */
public final class UserRoster {

    /** How long a fetched roster is considered fresh (ms). */
    private static final long REFRESH_INTERVAL_MS = 60_000L;
    private static final Object REFRESH_LOCK = new Object();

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

    /** @return the user group (Admin/Beta/Default/Youtube), or {@code null} when unknown. */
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

    /** @return the current immutable snapshot of known mappings (never null). */
    public static Map<String, Entry> getRoster() {
        return roster;
    }

    /**
     * Refreshes the roster in the background when the cached copy is stale.
     * Safe to call every frame.
     */
    public static void ensureFresh() {
        refreshAsync(false);
    }

    /** Forces a background refresh right now (e.g. right after a successful login). */
    public static void refreshNow() {
        refreshAsync(true);
    }

    private static void refreshAsync(boolean force) {
        synchronized (REFRESH_LOCK) {
            if (fetching || !force && System.currentTimeMillis() - lastFetchAt < REFRESH_INTERVAL_MS) {
                return;
            }

            fetching = true;

            try {
                final Thread thread = new Thread(() -> {
                    try {
                        final Map<String, Entry> fetched = UserAuth.fetchRoster();

                        if (fetched != null) {
                            roster = Collections.unmodifiableMap(new LinkedHashMap<>(fetched));
                        }
                    } finally {
                        synchronized (REFRESH_LOCK) {
                            lastFetchAt = System.currentTimeMillis();
                            fetching = false;
                        }
                    }
                }, "novoline-roster");

                thread.setDaemon(true);
                thread.start();
            } catch (RuntimeException ignored) {
                lastFetchAt = System.currentTimeMillis();
                fetching = false;
            }
        }
    }
}
