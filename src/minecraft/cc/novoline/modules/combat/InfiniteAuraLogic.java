package cc.novoline.modules.combat;

/** Pure calculations shared by InfiniteAura and its standalone checks. */
final class InfiniteAuraLogic {

    private static final double MIN_APS = 1.0D;
    private static final double MAX_APS = 18.0D;
    private static final double DEFAULT_APS = 5.0D;

    private InfiniteAuraLogic() {
    }

    static boolean isWithinRange(double distance, boolean visible, double range, double wallRange) {
        double allowedRange = visible ? range : wallRange;
        return !Double.isNaN(distance) && !Double.isInfinite(distance) && distance >= 0.0D
                && !Double.isNaN(allowedRange) && !Double.isInfinite(allowedRange)
                && allowedRange >= 0.0D && distance <= allowedRange;
    }

    static double attackDelayMillis(Double configuredAps) {
        double value = configuredAps == null ? DEFAULT_APS : configuredAps;
        if (Double.isNaN(value) || Double.isInfinite(value)) value = DEFAULT_APS;
        value = Math.max(MIN_APS, Math.min(MAX_APS, value));
        return 1000.0D / value;
    }
}
