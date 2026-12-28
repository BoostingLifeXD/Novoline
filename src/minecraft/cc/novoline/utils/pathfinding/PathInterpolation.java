package cc.novoline.utils.pathfinding;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class PathInterpolation {

    private static final double PERIOD = 2D;
    private static final int MAX_POINTS = 4096;

    private PathInterpolation() {
    }

    public static List<Point> interpolate(double startX, double startY, double startZ,
                                          double endX, double endY, double endZ) {
        Set<Point> points = new LinkedHashSet<>();
        if (!isValidCoordinate(startX) || !isValidCoordinate(startY) || !isValidCoordinate(startZ)
                || !isValidCoordinate(endX) || !isValidCoordinate(endY) || !isValidCoordinate(endZ)) {
            return new ArrayList<>(points);
        }

        double distanceX = endX - startX;
        double distanceY = endY - startY;
        double distanceZ = endZ - startZ;
        double distance = Math.hypot(Math.hypot(distanceX, distanceY), distanceZ);
        if (!Double.isFinite(distance) || distance <= 0D) {
            return new ArrayList<>(points);
        }

        double rawSteps = distance / PERIOD;
        if (!Double.isFinite(rawSteps) || rawSteps > MAX_POINTS) {
            return new ArrayList<>(points);
        }

        int steps = (int) Math.ceil(rawSteps);
        for (int step = 1; step <= steps; step++) {
            double fraction = step / (double) steps;
            points.add(new Point(
                    (int) (startX + distanceX * fraction),
                    (int) (startY + distanceY * fraction),
                    (int) (startZ + distanceZ * fraction)));
        }
        return new ArrayList<>(points);
    }

    private static boolean isValidCoordinate(double coordinate) {
        return Double.isFinite(coordinate)
                && coordinate >= Integer.MIN_VALUE
                && coordinate <= Integer.MAX_VALUE;
    }
}
