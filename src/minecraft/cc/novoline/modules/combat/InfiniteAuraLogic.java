package cc.novoline.modules.combat;

/** Pure calculations shared by InfiniteAura and its standalone checks. */
final class InfiniteAuraLogic {

    static final double MIN_APS = 1.0D;
    static final double MAX_APS = 18.0D;
    static final double DEFAULT_APS = 5.0D;
    static final double DEFAULT_RANGE = 3.5D;
    static final double MAX_RANGE = 50.0D;

    private static final double STOP_DISTANCE = 1.0D;
    private static final double MAX_STEP = 0.23061663902D;

    private InfiniteAuraLogic() {
    }

    static double configuredRange(Double value) {
        return value == null ? DEFAULT_RANGE : value;
    }

    static boolean canReach(double distanceSq, double deltaY, boolean visible, double range, double wallRange) {
        double limit = visible ? range : wallRange;
        if (!(limit >= 1.0D && limit <= MAX_RANGE && distanceSq >= 0.0D && distanceSq <= limit * limit)) {
            return false;
        }

        // Movement is horizontal. NetHandlerPlayServer checks the remaining 3D distance strictly.
        double remainingSq = Math.min(distanceSq, deltaY * deltaY + STOP_DISTANCE * STOP_DISTANCE);
        return remainingSq < (visible ? 36.0D : 9.0D);
    }

    static double attackDelayMillis(Double configuredAps) {
        double value = configuredAps == null || !Double.isFinite(configuredAps) ? DEFAULT_APS : configuredAps;
        return 1000.0D / Math.max(MIN_APS, Math.min(MAX_APS, value));
    }

    static final class AttackTimer {
        private long lastNanos;

        void reset(long now) {
            lastNanos = now;
        }

        boolean tryAttack(long now, Double aps) {
            long delay = (long) (attackDelayMillis(aps) * 1_000_000.0D);
            long late = now - lastNanos - delay;
            if (late < 0) return false;

            // Carry sub-tick rounding error at 20 TPS, but never bank attacks across a pause.
            lastNanos = late < 50_000_000L ? now - late : now;
            return true;
        }
    }

    static final class Selection<T> {
        private final T current;
        private final double rangeSq;
        private T best;
        private int bestRank = -1;
        private double bestDistanceSq;

        Selection(T current, double range) {
            this.current = current;
            this.rangeSq = range * range;
        }

        void consider(T candidate, double distanceSq, boolean marked) {
            // Prefer normal range over extended wall reach. Within either group, take the
            // nearest marked target, keep a valid lock, or acquire the closest candidate.
            int rank = marked ? 2 : candidate == current ? 1 : 0;
            if (distanceSq <= rangeSq) rank += 3;
            if (rank > bestRank || rank == bestRank && distanceSq < bestDistanceSq) {
                best = candidate;
                bestRank = rank;
                bestDistanceSq = distanceSq;
            }
        }

        T best() {
            return best;
        }
    }

    /** One straight path, indexed from the exact origin (0) to the last outbound step. */
    static final class Path {
        final int steps;
        final double y;
        private final double x, z, stepX, stepZ;

        Path(double x, double y, double z, double targetX, double targetZ) {
            this.x = x;
            this.y = y;
            this.z = z;
            double dx = targetX - x, dz = targetZ - z;
            double distance = Math.sqrt(dx * dx + dz * dz);
            double travel = Math.max(0.0D, distance - STOP_DISTANCE);
            steps = (int) Math.ceil(travel / MAX_STEP);
            double scale = steps == 0 ? 0.0D : travel / (distance * steps);
            stepX = dx * scale;
            stepZ = dz * scale;
        }

        double x(int step) {
            return x + stepX * step;
        }

        double z(int step) {
            return z + stepZ * step;
        }
    }
}
