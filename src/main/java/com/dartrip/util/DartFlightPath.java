package com.dartrip.util;

import com.dartrip.util.MapCoordinateConverter.Point;

/**
 * 1인칭 시점의 다트 비행 경로. 지도는 카메라 앞 깊이 1.0의 벽에 걸려 있고,
 * 다트는 카메라 가까운 곳(손)에서 출발해 포물선을 그리며 지도 평면에 꽂힌다.
 * 3D 위치를 원근 투영해 화면상의 바늘 끝·꼬리 위치와 각 지점의 원근 배율을 계산한다.
 */
public final class DartFlightPath {
    /** 손에서 출발할 때의 깊이(지도 평면 = 1.0). 작을수록 카메라에 가깝다. */
    private static final double LAUNCH_DEPTH = 0.3;
    private static final double TARGET_DEPTH = 1.0;
    /** 3D 공간에서의 다트 길이. */
    private static final double DART_LENGTH = 0.075;
    /** 포물선 정점 높이(초점 거리 대비 비율). */
    private static final double ARC_HEIGHT = 0.06;
    private static final double MIN_DIRECTION_LENGTH = 1e-9;

    private final Point center;
    private final double focalLength;
    private final Vector start;
    private final Vector target;

    /**
     * @param launch 화면에서 손(출발점)이 보이는 위치
     * @param target 화면에서 다트가 꽂힐 위치
     * @param center 시선 중심(소실점)
     * @param focalLength 원근 투영 초점 거리(픽셀)
     */
    public DartFlightPath(Point launch, Point target, Point center, double focalLength) {
        if (launch == null || target == null || center == null
                || !Double.isFinite(focalLength) || focalLength <= 0) {
            throw new IllegalArgumentException("비행 좌표와 양의 유한한 초점 거리가 필요합니다.");
        }
        this.center = center;
        this.focalLength = focalLength;
        this.start = unproject(launch, LAUNCH_DEPTH);
        this.target = unproject(target, TARGET_DEPTH);
    }

    /** progress(0.0~1.0, 범위 밖은 잘라냄) 시점의 화면 자세. */
    public Pose at(double progress) {
        if (!Double.isFinite(progress)) {
            throw new IllegalArgumentException("진행률은 유한한 값이어야 합니다.");
        }
        double t = Math.max(0.0, Math.min(1.0, progress));
        Vector tip = position(t);
        Vector tail = tip.minus(velocity(t).normalized().times(DART_LENGTH));
        return new Pose(project(tip), project(tail), scaleAt(tip), scaleAt(tail));
    }

    private Vector position(double t) {
        Vector linear = start.plus(target.minus(start).times(t));
        return new Vector(linear.x(), linear.y() - ARC_HEIGHT * Math.sin(Math.PI * t), linear.z());
    }

    private Vector velocity(double t) {
        Vector direction = target.minus(start);
        return new Vector(direction.x(), direction.y() - ARC_HEIGHT * Math.PI * Math.cos(Math.PI * t),
                direction.z());
    }

    private Vector unproject(Point screen, double depth) {
        return new Vector((screen.x() - center.x()) * depth / focalLength,
                (screen.y() - center.y()) * depth / focalLength, depth);
    }

    private Point project(Vector point) {
        return new Point(center.x() + focalLength * point.x() / point.z(),
                center.y() + focalLength * point.y() / point.z());
    }

    private double scaleAt(Vector point) {
        return focalLength / point.z();
    }

    /**
     * 화면상 다트 자세. scale은 해당 지점에서 3D 1단위가 차지하는 픽셀 수로,
     * 카메라에 가까울수록 크다.
     */
    public record Pose(Point tip, Point tail, double tipScale, double tailScale) {
    }

    private record Vector(double x, double y, double z) {
        Vector plus(Vector other) {
            return new Vector(x + other.x, y + other.y, z + other.z);
        }

        Vector minus(Vector other) {
            return new Vector(x - other.x, y - other.y, z - other.z);
        }

        Vector times(double factor) {
            return new Vector(x * factor, y * factor, z * factor);
        }

        Vector normalized() {
            double length = Math.sqrt(x * x + y * y + z * z);
            if (length < MIN_DIRECTION_LENGTH) {
                return new Vector(0, 0, 1);
            }
            return times(1.0 / length);
        }
    }
}
