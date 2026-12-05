package com.dartrip.util;

import com.dartrip.util.MapCoordinateConverter.Point;

/**
 * 1인칭 시점의 다트 비행 경로. 지도는 카메라 앞 깊이 1.0의 벽에 걸려 있고,
 * 다트는 카메라 가까운 곳(손)에서 출발해 포물선을 그리며 지도 평면에 꽂힌다.
 * 각 시점의 다트 자세를 3D 좌표계로 계산하고 원근 투영해 화면 좌표를 제공한다.
 */
public final class DartFlightPath {
    /** 손에서 출발할 때의 깊이(지도 평면 = 1.0). 작을수록 카메라에 가깝다. */
    private static final double LAUNCH_DEPTH = 0.3;
    private static final double TARGET_DEPTH = 1.0;
    /** 3D 공간에서의 다트 길이. */
    public static final double DART_LENGTH = 0.075;
    /** 포물선 정점 높이(초점 거리 대비 비율). */
    private static final double ARC_HEIGHT = 0.06;
    private static final double MIN_VECTOR_LENGTH = 1e-9;
    private static final Vector SCREEN_UP = new Vector(0, -1, 0);
    private static final Vector SCREEN_RIGHT = new Vector(1, 0, 0);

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

    /** progress(0.0~1.0, 범위 밖은 잘라냄) 시점의 다트 자세. */
    public Pose at(double progress) {
        if (!Double.isFinite(progress)) {
            throw new IllegalArgumentException("진행률은 유한한 값이어야 합니다.");
        }
        double t = Math.max(0.0, Math.min(1.0, progress));
        Vector tip = position(t);
        Vector backward = velocity(t).normalized(new Vector(0, 0, 1)).times(-1);
        Vector right = backward.cross(SCREEN_UP).normalized(SCREEN_RIGHT);
        Vector up = right.cross(backward);
        return new Pose(tip, backward, right, up);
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

    /**
     * 한 시점의 다트 자세. 다트 로컬 좌표(바늘 끝에서 꼬리 방향 거리 along,
     * 축에 수직인 right·up 오프셋, 모두 3D 단위)를 화면 좌표로 투영한다.
     */
    public final class Pose {
        private final Vector tip;
        private final Vector backward;
        private final Vector right;
        private final Vector up;

        private Pose(Vector tip, Vector backward, Vector right, Vector up) {
            this.tip = tip;
            this.backward = backward;
            this.right = right;
            this.up = up;
        }

        public Point tip() {
            return project(0, 0, 0);
        }

        public Point tail() {
            return project(DART_LENGTH, 0, 0);
        }

        public double tipScale() {
            return scale(0, 0, 0);
        }

        public double tailScale() {
            return scale(DART_LENGTH, 0, 0);
        }

        public Point project(double along, double rightOffset, double upOffset) {
            Vector point = local(along, rightOffset, upOffset);
            return new Point(center.x() + focalLength * point.x() / point.z(),
                    center.y() + focalLength * point.y() / point.z());
        }

        /** 해당 지점에서 3D 1단위가 차지하는 픽셀 수. 카메라에 가까울수록 크다. */
        public double scale(double along, double rightOffset, double upOffset) {
            return focalLength / local(along, rightOffset, upOffset).z();
        }

        /** 카메라로부터의 깊이. 그리기 순서(먼 것부터)를 정할 때 쓴다. */
        public double depth(double along, double rightOffset, double upOffset) {
            return local(along, rightOffset, upOffset).z();
        }

        private Vector local(double along, double rightOffset, double upOffset) {
            return tip.plus(backward.times(along)).plus(right.times(rightOffset)).plus(up.times(upOffset));
        }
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

        Vector cross(Vector other) {
            return new Vector(y * other.z - z * other.y, z * other.x - x * other.z,
                    x * other.y - y * other.x);
        }

        Vector normalized(Vector fallback) {
            double length = Math.sqrt(x * x + y * y + z * z);
            return length < MIN_VECTOR_LENGTH ? fallback : times(1.0 / length);
        }
    }
}
