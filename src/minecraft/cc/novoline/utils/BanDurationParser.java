package cc.novoline.utils;

import java.util.concurrent.TimeUnit;

/** Parses the duration in a formatted Hypixel temporary-ban message. */
public final class BanDurationParser {

    private static final String TEMPORARY_BAN_PREFIX = "§r§cYou are temporarily banned for ";

    private BanDurationParser() {
        throw new UnsupportedOperationException();
    }

    /**
     * @return the unban time in milliseconds, or {@code null} if the message is missing or malformed
     */
    public static Long parseTemporaryUnbanTime(String message, long nowMillis) {
        if (message == null || !message.startsWith(TEMPORARY_BAN_PREFIX)) {
            return null;
        }

        final String[] colorSegments = message.substring(TEMPORARY_BAN_PREFIX.length()).split("§r");
        if (colorSegments.length < 2) {
            return null;
        }

        final String duration = colorSegments[1].replaceAll("§[a-f]", "")
                .replace("d", "").replace("h", "").replace("m", "").trim();
        final String[] values = duration.split("\\s+");
        if (values.length < 3) {
            return null;
        }

        try {
            final int days = Integer.parseInt(values[0]);
            final int hours = Integer.parseInt(values[1]);
            final int minutes = Integer.parseInt(values[2]);
            if (days < 0 || hours < 0 || minutes < 0) {
                return null;
            }

            final long durationMillis = Math.addExact(
                    Math.addExact(TimeUnit.DAYS.toMillis(days), TimeUnit.HOURS.toMillis(hours)),
                    TimeUnit.MINUTES.toMillis(minutes));
            return Math.addExact(nowMillis, durationMillis);
        } catch (NumberFormatException | ArithmeticException ignored) {
            return null;
        }
    }
}
