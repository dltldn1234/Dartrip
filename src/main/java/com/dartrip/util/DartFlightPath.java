package com.dartrip.util;

import com.dartrip.util.MapCoordinateConverter.Point;

/** Pure geometry for a single arcing dart flight, with the needle at the reported tip. */
public final class DartFlightPath {
    private static final double TIP_SCALE = 0.68;
    private static final double SCALE_CHANGE = 0.32;
    private static final double TANGENT_SAMPLE = 0.01;

    private DartFlightPath() {
    }

    public static Pose at(Point start, Point target, double progress, double arcHeight) {
        if (start == null || target == null || !Double.isFinite(progress)
                || !Double.isFinite(arcHeight) || arcHeight < 0) {
            throw new IllegalArgumentException("비행 좌표와 유한한 진행률·호 높이가 필요합니다.");
        }
        double t = Math.max(0.0, Math.min(1.0, progress));
        Point tip = position(start, target, t, arcHeight);
        double sample = t >= 1.0 ? Math.max(0, t - TANGENT_SAMPLE)
                : Math.min(1.0, t + TANGENT_SAMPLE);
        Point tangentPoint = position(start, target, sample, arcHeight);
        double dx = t >= 1.0 ? tip.x() - tangentPoint.x() : tangentPoint.x() - tip.x();
        double dy = t >= 1.0 ? tip.y() - tangentPoint.y() : tangentPoint.y() - tip.y();
        double angle = Math.toDegrees(Math.atan2(dy, dx)) - 180.0;
        return new Pose(tip, angle, TIP_SCALE + SCALE_CHANGE * t);
    }

    private static Point position(Point start, Point target, double progress, double arcHeight) {
        if (progress <= 0) {
            return start;
        }
        if (progress >= 1) {
            return target;
        }
        double x = start.x() + (target.x() - start.x()) * progress;
        double y = start.y() + (target.y() - start.y()) * progress
                - Math.sin(Math.PI * progress) * arcHeight;
        return new Point(x, y);
    }

    public record Pose(Point tip, double angleDegrees, double scale) {
    }
}
