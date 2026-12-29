package cc.novoline.modules.combat;

/** Standalone boundary checks for InfiniteAura range and attack timing. */
public final class InfiniteAuraLogicTest {

    public static void main(String[] args) {
        checkRangeBoundaries();
        checkInvalidDistances();
        checkAttackRateBounds();
    }

    private static void checkRangeBoundaries() {
        check(InfiniteAuraLogic.isWithinRange(3.5D, true, 3.5D, 6.0D), "visible range boundary");
        check(!InfiniteAuraLogic.isWithinRange(3.5001D, true, 3.5D, 6.0D), "visible range exceeded");
        check(InfiniteAuraLogic.isWithinRange(6.0D, false, 3.5D, 6.0D), "wall range boundary");
        check(!InfiniteAuraLogic.isWithinRange(6.01D, false, 3.5D, 6.0D), "wall range exceeded");
    }

    private static void checkInvalidDistances() {
        check(!InfiniteAuraLogic.isWithinRange(Double.NaN, true, 3.5D, 6.0D), "NaN distance");
        check(!InfiniteAuraLogic.isWithinRange(Double.POSITIVE_INFINITY, false, 3.5D, 6.0D), "infinite distance");
        check(!InfiniteAuraLogic.isWithinRange(-0.1D, true, 3.5D, 6.0D), "negative distance");
        check(!InfiniteAuraLogic.isWithinRange(0.0D, false, 3.5D, Double.NaN), "invalid wall range");
    }

    private static void checkAttackRateBounds() {
        check(InfiniteAuraLogic.attackDelayMillis(1.0D) == 1000.0D, "minimum APS delay");
        check(Math.abs(InfiniteAuraLogic.attackDelayMillis(18.0D) - (1000.0D / 18.0D)) < 0.0001D,
                "maximum APS delay");
        check(InfiniteAuraLogic.attackDelayMillis(0.0D) == 1000.0D, "low APS clamp");
        check(Math.abs(InfiniteAuraLogic.attackDelayMillis(100.0D) - (1000.0D / 18.0D)) < 0.0001D,
                "high APS clamp");
        check(InfiniteAuraLogic.attackDelayMillis(Double.NaN) == 200.0D, "NaN APS fallback");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
