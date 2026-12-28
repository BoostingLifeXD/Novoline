package cc.novoline.gui.screen.alt.repository.hypixel;

import cc.novoline.utils.java.Checks;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.Date;
import java.util.Objects;

/**
 * @author xDelsy
 */
public class HypixelBan {

    /* fields */
    @NonNull
    private final String reason;
    @Nullable
    private final Date unbanDate;

    /* constructors */
    private HypixelBan(@NonNull String reason, @Nullable Date unbanDate) {
        this.reason = Checks.notBlank(reason, "reason");
        this.unbanDate = unbanDate;
    }

    @NonNull
    static HypixelBan of(@NonNull String reason, long unbanDate) {
        Checks.notNegative(unbanDate, "unban date");
        return new HypixelBan(reason, new Date(unbanDate));
    }

    @NonNull
    static HypixelBan of(@NonNull String reason, @NonNull String s) {
        return new HypixelBan(reason, parse(s));
    }

    /* methods */
    @NonNull
    private static Date parse(@NonNull String value) {
        final String s = Checks.notBlank(value, "date").trim();
        long millis = 0;

        for (String v : s.split("\\s+")) {
            if (v.length() < 2) throw new IllegalArgumentException("Invalid duration: " + v);
            final int length = v.length() - 1;

            final long amount;
            final char type = v.charAt(length);

            try {
                amount = Long.parseLong(v.substring(0, length));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid duration value: " + v.substring(0, length), e);
            }

            if (amount < 0) throw new IllegalArgumentException("Duration may not be negative: " + v);

            final long multiplier;
            switch (type) {
                case 'd':
                    multiplier = 24L * 60 * 60 * 1_000;
                    break;

                case 'h':
                    multiplier = 60L * 60 * 1_000;
                    break;

                case 'm':
                    multiplier = 60L * 1_000;
                    break;

                case 's':
                    multiplier = 1_000;
                    break;

                default:
                    throw new IllegalArgumentException("Unknown duration unit: " + type);
            }

            millis = Math.addExact(millis, Math.multiplyExact(amount, multiplier));
        }

        return new Date(Math.addExact(System.currentTimeMillis(), millis));
    }

    //region Lombok
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HypixelBan)) return false;
        final HypixelBan that = (HypixelBan) o;
        return this.reason.equals(that.reason) && Objects.equals(this.unbanDate, that.unbanDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.reason, this.unbanDate);
    }

    @Override
    public String toString() {
        return "HypixelBan{" + "reason='" + this.reason + '\'' + ", unbanDate=" + this.unbanDate + '}';
    }
    //endregion

}
