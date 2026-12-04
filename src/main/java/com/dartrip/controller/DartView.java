package com.dartrip.controller;

import com.dartrip.util.DartFlightPath.Pose;
import com.dartrip.util.MapCoordinateConverter.Point;
import javafx.scene.Group;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.StrokeLineJoin;

/**
 * 1인칭 시점에서 뒤쪽(꼬리)부터 보이는 다트 그래픽.
 * {@link Pose}의 바늘 끝·꼬리 화면 좌표와 원근 배율로 매 프레임 다시 그린다.
 */
public final class DartView extends Group {
    private static final int FLIGHT_COUNT = 4;
    private static final double QUARTER_TURN = 90.0;
    private static final double MIN_AXIS_LENGTH = 1e-6;

    // 다트 축을 따라 바늘 끝(0.0)에서 꼬리(1.0)까지의 구간과 3D 반지름.
    private static final double NEEDLE_END = 0.28;
    private static final double BARREL_END = 0.62;
    private static final double FLIGHT_ROOT = 0.74;
    private static final double NEEDLE_RADIUS = 0.0016;
    private static final double BARREL_RADIUS = 0.0046;
    private static final double SHINE_RATIO = 0.35;
    private static final double SHINE_INSET = 0.04;
    private static final double SHAFT_RADIUS = 0.0019;
    private static final double FLIGHT_RADIUS = 0.019;
    private static final double FLIGHT_FRONT_RATIO = 0.55;

    private final Polygon needle = part("#d9e0e3", "#5d6b71");
    private final Polygon barrel = part("#2e3a40", "#11181b");
    private final Polygon barrelShine = part("#7d8b91", null);
    private final Polygon shaft = part("#1f2a2e", null);
    private final Polygon[] flights = new Polygon[FLIGHT_COUNT];

    public DartView() {
        getChildren().addAll(needle, barrel, barrelShine, shaft);
        for (int index = 0; index < FLIGHT_COUNT; index++) {
            flights[index] = part(index % 2 == 0 ? "#f0603f" : "#c9432a", "#7a2414");
            getChildren().add(flights[index]);
        }
        setEffect(new DropShadow(10, 0, 4, Color.rgb(20, 30, 28, 0.35)));
        setMouseTransparent(true);
    }

    /**
     * @param pose 비행 경로가 계산한 자세
     * @param spinDegrees 꼬리 깃의 회전 각도
     * @param tailOffset 꽂힌 뒤 떨림 표현용 꼬리의 축 수직 방향 오프셋(px)
     */
    public void render(Pose pose, double spinDegrees, double tailOffset) {
        Point tip = pose.tip();
        double axisX = pose.tail().x() - tip.x();
        double axisY = pose.tail().y() - tip.y();
        double axisLength = Math.hypot(axisX, axisY);
        double unitX = axisLength < MIN_AXIS_LENGTH ? 0 : axisX / axisLength;
        double unitY = axisLength < MIN_AXIS_LENGTH ? 1 : axisY / axisLength;
        Point tail = new Point(pose.tail().x() - unitY * tailOffset, pose.tail().y() + unitX * tailOffset);
        Axis axis = new Axis(tip, tail, pose.tipScale(), pose.tailScale());

        needle.getPoints().setAll(axis.taper(0, 0, NEEDLE_END, NEEDLE_RADIUS));
        barrel.getPoints().setAll(axis.taper(NEEDLE_END, BARREL_RADIUS, BARREL_END, BARREL_RADIUS));
        barrelShine.getPoints().setAll(axis.taper(NEEDLE_END + SHINE_INSET, BARREL_RADIUS * SHINE_RATIO,
                BARREL_END - SHINE_INSET, BARREL_RADIUS * SHINE_RATIO));
        shaft.getPoints().setAll(axis.taper(BARREL_END, SHAFT_RADIUS, 1.0, SHAFT_RADIUS));
        for (int index = 0; index < FLIGHT_COUNT; index++) {
            double angle = Math.toRadians(spinDegrees + QUARTER_TURN * index + QUARTER_TURN / 2);
            flights[index].getPoints().setAll(axis.vane(FLIGHT_ROOT, FLIGHT_RADIUS,
                    Math.cos(angle), Math.sin(angle)));
        }
    }

    private static Polygon part(String fill, String stroke) {
        Polygon polygon = new Polygon();
        polygon.setFill(Color.web(fill));
        if (stroke != null) {
            polygon.setStroke(Color.web(stroke));
            polygon.setStrokeWidth(0.8);
            polygon.setStrokeLineJoin(StrokeLineJoin.ROUND);
        }
        return polygon;
    }

    /** 화면에 투영된 다트 축. 축 위 위치와 원근 배율을 선형 보간한다. */
    private record Axis(Point tip, Point tail, double tipScale, double tailScale) {
        Double[] taper(double from, double fromRadius, double to, double toRadius) {
            Point start = at(from);
            Point end = at(to);
            double startWidth = fromRadius * scale(from);
            double endWidth = toRadius * scale(to);
            double normalX = -(end.y() - start.y());
            double normalY = end.x() - start.x();
            double length = Math.hypot(normalX, normalY);
            if (length < MIN_AXIS_LENGTH) {
                normalX = 1;
                normalY = 0;
            } else {
                normalX /= length;
                normalY /= length;
            }
            return new Double[] {
                start.x() + normalX * startWidth, start.y() + normalY * startWidth,
                end.x() + normalX * endWidth, end.y() + normalY * endWidth,
                end.x() - normalX * endWidth, end.y() - normalY * endWidth,
                start.x() - normalX * startWidth, start.y() - normalY * startWidth
            };
        }

        /** 꼬리 쪽에서 바깥으로 펼쳐진 깃 한 장. 정면에서 보면 X자로 보인다. */
        Double[] vane(double root, double radius, double directionX, double directionY) {
            Point front = at(root);
            double frontReach = radius * FLIGHT_FRONT_RATIO * scale(root);
            double backReach = radius * tailScale;
            return new Double[] {
                front.x(), front.y(),
                front.x() + directionX * frontReach, front.y() + directionY * frontReach,
                tail.x() + directionX * backReach, tail.y() + directionY * backReach,
                tail.x(), tail.y()
            };
        }

        private Point at(double fraction) {
            return new Point(tip.x() + (tail.x() - tip.x()) * fraction,
                    tip.y() + (tail.y() - tip.y()) * fraction);
        }

        private double scale(double fraction) {
            return tipScale + (tailScale - tipScale) * fraction;
        }
    }
}
