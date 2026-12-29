package cc.novoline.modules.combat;

import cc.novoline.modules.combat.InfiniteAuraLogic.AttackTimer;
import cc.novoline.modules.combat.InfiniteAuraLogic.Path;
import cc.novoline.modules.combat.InfiniteAuraLogic.Selection;

import static cc.novoline.modules.combat.InfiniteAuraLogic.attackDelayMillis;
import static cc.novoline.modules.combat.InfiniteAuraLogic.canReach;

/** Standalone checks that need neither Minecraft nor a running clock. */
public final class InfiniteAuraLogicTest {

    public static void main(String[] args) {
        checkRangeBoundaries();
        checkInvalidDistances();
        checkSelection();
        checkAttackRateBounds();
        checkTiming();
        checkPaths();
        System.out.println("PASS InfiniteAura range, selection, timing and paths");
    }

    private static void checkRangeBoundaries() {
        check(canReach(12.25, 0, true, 3.5, 6), "visible range boundary");
        check(!canReach(Math.nextUp(12.25), 0, true, 3.5, 6), "visible range exceeded");
        check(canReach(36, 0, false, 3.5, 6), "wall range boundary");
        check(!canReach(Math.nextUp(36.0), 0, false, 3.5, 6), "wall range exceeded");
        check(!canReach(25, 0, false, 10, 4), "shorter wall range");
        check(canReach(2500, 0, true, 50, 1), "maximum range");
        check(canReach(0, 0, true, 1, 1), "overlapping entities");
        check(!canReach(25, 4, true, 4, 6), "configured reach includes height");
        check(canReach(25, 4, true, 5, 6), "diagonal at the limit");
        check(!canReach(25, 4, false, 5, 6), "horizontal travel cannot close a vertical gap");
        check(!canReach(36, 6, true, 50, 50), "vertical visible limit is strict");
        check(!canReach(9, 3, false, 50, 50), "vertical wall limit is strict");
        check(canReach(8.99, 2.99, false, 50, 50), "no extra stand-off for a close target");
        check(InfiniteAuraLogic.configuredRange(null) == 3.5, "missing range fallback");
    }

    private static void checkInvalidDistances() {
        check(!canReach(Double.NaN, 0, true, 3.5, 6), "NaN distance");
        check(!canReach(Double.POSITIVE_INFINITY, 0, false, 3.5, 6), "infinite distance");
        check(!canReach(-0.1, 0, true, 3.5, 6), "negative distance");
        check(!canReach(0, 0, false, 3.5, Double.NaN), "invalid wall range");
        check(!canReach(0, 0, true, Double.POSITIVE_INFINITY, 3.5), "infinite range");
        check(!canReach(0, 0, true, -3, 3.5), "negative range must not be squared");
        check(!canReach(1, 0, true, 51, 3.5), "unbounded path");
    }

    private static void checkSelection() {
        String old = new String("same-id"), replacement = new String("same-id");
        Selection<String> selection = new Selection<>(old, 4);
        check(selection.best() == null, "no stale target with no candidates");
        selection.consider(replacement, 9, false);
        selection.consider("near", 1, false);
        check("near".equals(selection.best()), "equal ID does not keep a stale lock");
        selection.consider(old, 16, false);
        check(selection.best() == old, "keep the exact eligible target");
        selection.consider("marked", 9, true);
        selection.consider("nearer marked", 4, true);
        selection.consider("tie", 4, true);
        check("nearer marked".equals(selection.best()), "closest marked with stable ties");

        selection = new Selection<>(old, 4);
        selection.consider(old, 36, false);
        selection.consider("wall", 25, true);
        check("wall".equals(selection.best()), "marked wall target works beyond visible range");
        selection.consider("normal", 16, false);
        check("normal".equals(selection.best()), "normal range supersedes wall fallback");
        selection.consider(old, 36, true);
        check("normal".equals(selection.best()), "wall fallback is independent of iteration order");
    }

    private static void checkAttackRateBounds() {
        check(attackDelayMillis(1.0) == 1000, "minimum APS delay");
        check(attackDelayMillis(18.0) == 1000.0 / 18, "maximum APS delay");
        check(attackDelayMillis(2.5) == 400, "fractional saved APS");
        check(attackDelayMillis(0.0) == 1000, "low APS clamp");
        check(attackDelayMillis(100.0) == 1000.0 / 18, "high APS clamp");
        check(attackDelayMillis(Double.NaN) == 200, "NaN APS fallback");
        check(attackDelayMillis(Double.POSITIVE_INFINITY) == 200, "infinite APS fallback");
        check(attackDelayMillis(null) == 200, "missing APS fallback");
    }

    private static void checkTiming() {
        AttackTimer timer = new AttackTimer();
        for (double aps : new double[]{1, 2.5, 5, 9, 10, 11, 15, 18}) {
            timer.reset(0);
            int attacks = 0;
            for (int tick = 1; tick <= 40; tick++) {
                long now = tick * 50_000_000L;
                if (timer.tryAttack(now, aps)) attacks++;
                check(!timer.tryAttack(now, aps), "no duplicate attack at one timestamp");
            }
            check(attacks == 2 * aps, "20 TPS cadence at " + aps + " APS");
        }
        timer.reset(10);
        check(!timer.tryAttack(200_000_009L, 5.0), "do not fire a nanosecond early");
        check(timer.tryAttack(200_000_010L, 5.0), "exact cooldown boundary");
        check(timer.tryAttack(5_000_000_000L, 5.0), "resume after idle");
        check(!timer.tryAttack(5_050_000_000L, 5.0), "no catch-up burst");
        timer.reset(5_190_000_000L);
        check(!timer.tryAttack(5_200_000_000L, 5.0), "reset discards old progress");
    }

    private static void checkPaths() {
        check(new Path(2, 60, 3, 2, 3).steps == 0, "coincident positions");
        check(new Path(2, 60, 3, 3, 3).steps == 0, "no movement at stand-off");
        Path shortPath = new Path(2, 60, 3, 3.01, 3);
        check(shortPath.steps == 1 && Math.abs(shortPath.x(1) - 2.01) < 1e-10, "short final step");

        Path path = new Path(-2.5, 64, 3.25, 27.5, -36.75);
        check(path.steps > 0 && path.steps <= 213, "bounded maximum path");
        for (int step = path.steps; step > 0; step--) {
            double dx = path.x(step) - path.x(step - 1);
            double dz = path.z(step) - path.z(step - 1);
            check(Math.hypot(dx, dz) <= 0.23061663902 + 1e-10, "bounded return step");
        }
        check(Math.abs(path.x(path.steps) - 26.9) < 1e-10
                && Math.abs(path.z(path.steps) + 35.95) < 1e-10, "one block short on a diagonal");
        check(path.x(0) == -2.5 && path.y == 64 && path.z(0) == 3.25, "exact origin");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
