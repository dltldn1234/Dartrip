package com.dartrip.controller;

import com.dartrip.util.DartFlightPath;
import com.dartrip.util.DartFlightPath.Pose;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.StrokeLineJoin;

/**
 * 3D 다트 모델을 {@link Pose}로 원근 투영해 그리는 그래픽.
 * 몸통은 축을 따라 정의한 단면 반지름으로, 깃은 실제 깃 모양의 평면 4장으로 구성한다.
 */
public final class DartView extends Group {
    private static final double LENGTH = DartFlightPath.DART_LENGTH;
    private static final int FLIGHT_COUNT = 4;
    private static final double FLIGHT_ANGLE_STEP = 90.0;
    private static final double FLIGHT_ANGLE_OFFSET = 45.0;
    private static final double MIN_LENGTH = 1e-6;

    // 축 위치(바늘 끝 0.0 ~ 꼬리 1.0)와 단면 반지름(3D 단위).
    private static final double[][] NEEDLE = {{0.0, 0.00025}, {0.27, 0.0011}};
    private static final double[][] BARREL = {
        {0.27, 0.0024}, {0.31, 0.0040}, {0.38, 0.0046}, {0.50, 0.0046}, {0.58, 0.0040}, {0.62, 0.0026}
    };
    private static final double[] KNURL_POSITIONS = {0.40, 0.44, 0.48};
    private static final double KNURL_HALF_WIDTH = 0.008;
    private static final double KNURL_RADIUS_RATIO = 1.04;
    private static final double[][] SHAFT = {{0.62, 0.0017}, {0.82, 0.0017}};
    /** 깃 윤곽: (축 위치, 축에서의 거리). 앞쪽이 좁고 뒤쪽이 넓은 표준형 깃. */
    private static final double[][] FLIGHT_PROFILE = {
        {0.70, 0.0015}, {0.77, 0.0050}, {0.85, 0.0095}, {0.92, 0.0120}, {1.0, 0.0122}, {1.0, 0.0015}
    };
    private static final double FLIGHT_CENTER_POSITION = 0.88;
    private static final double FLIGHT_CENTER_RADIUS = 0.007;
    /** FLIGHT_PROFILE의 면적(축 위치 단위 × 반지름 단위). 정면 대비 보이는 비율 계산에 쓴다. */
    private static final double FLIGHT_PROFILE_AREA = 0.00208;
    private static final double MIN_FLIGHT_BRIGHTNESS = 0.45;

    private static final Color NEEDLE_LIGHT = Color.web("#eef2f4");
    private static final Color NEEDLE_DARK = Color.web("#7b878d");
    private static final Color BARREL_LIGHT = Color.web("#a9b5bb");
    private static final Color BARREL_MID = Color.web("#4a575d");
    private static final Color BARREL_DARK = Color.web("#1b2327");
    private static final Color KNURL = Color.web("#11171a");
    private static final Color SHAFT_COLOR = Color.web("#20292d");
    private static final Color FLIGHT_LIGHT = Color.web("#ff7a57");
    private static final Color FLIGHT_DARK = Color.web("#a8321c");
    private static final Color FLIGHT_EDGE = Color.web("#6e1f10");

    private final Polygon needle = new Polygon();
    private final List<Polygon> barrelSegments = new ArrayList<>();
    private final Circle barrelCap = new Circle();
    private final List<Polygon> knurls = new ArrayList<>();
    private final Polygon shaft = new Polygon();
    private final Polygon[] flights = new Polygon[FLIGHT_COUNT];

    public DartView() {
        for (int index = 0; index < BARREL.length - 1; index++) {
            barrelSegments.add(new Polygon());
        }
        for (int index = 0; index < KNURL_POSITIONS.length; index++) {
            Polygon knurl = new Polygon();
            knurl.setFill(KNURL);
            knurls.add(knurl);
        }
        barrelCap.setFill(BARREL_MID);
        shaft.setFill(SHAFT_COLOR);
        for (int index = 0; index < FLIGHT_COUNT; index++) {
            flights[index] = new Polygon();
            flights[index].setStroke(FLIGHT_EDGE);
            flights[index].setStrokeWidth(0.7);
            flights[index].setStrokeLineJoin(StrokeLineJoin.ROUND);
        }
        setEffect(new DropShadow(12, 0, 5, Color.rgb(20, 30, 28, 0.32)));
        setMouseTransparent(true);
    }

    /**
     * @param pose 비행 경로가 계산한 자세
     * @param spinDegrees 축을 중심으로 한 회전 각도
     * @param wobble 꽂힌 뒤 떨림: 바늘 끝을 축으로 꼬리를 옆으로 기울이는 정도(라디안)
     */
    public void render(Pose pose, double spinDegrees, double wobble) {
        Body body = new Body(pose, wobble);
        Point tip = body.point(0, 0, 0);
        Point tail = body.point(1, 0, 0);
        double axisX = tail.x() - tip.x();
        double axisY = tail.y() - tip.y();
        double axisLength = Math.hypot(axisX, axisY);
        double normalX = axisLength < MIN_LENGTH ? 1 : -axisY / axisLength;
        double normalY = axisLength < MIN_LENGTH ? 0 : axisX / axisLength;

        needle.getPoints().setAll(body.segment(NEEDLE[0], NEEDLE[1], normalX, normalY));
        needle.setFill(metal(body, NEEDLE[1][0], NEEDLE[1][1], normalX, normalY, NEEDLE_LIGHT, NEEDLE_DARK));
        for (int index = 0; index < barrelSegments.size(); index++) {
            Polygon segment = barrelSegments.get(index);
            segment.getPoints().setAll(body.segment(BARREL[index], BARREL[index + 1], normalX, normalY));
            segment.setFill(metal(body, BARREL[index][0], BARREL[index][1], normalX, normalY,
                    BARREL_LIGHT, BARREL_DARK));
        }
        double[] capStation = BARREL[BARREL.length - 1];
        Point cap = body.point(capStation[0], 0, 0);
        barrelCap.setCenterX(cap.x());
        barrelCap.setCenterY(cap.y());
        barrelCap.setRadius(capStation[1] * body.scale(capStation[0]));
        double knurlRadius = BARREL[2][1] * KNURL_RADIUS_RATIO;
        for (int index = 0; index < knurls.size(); index++) {
            double position = KNURL_POSITIONS[index];
            knurls.get(index).getPoints().setAll(body.segment(
                    new double[] {position - KNURL_HALF_WIDTH, knurlRadius},
                    new double[] {position + KNURL_HALF_WIDTH, knurlRadius}, normalX, normalY));
        }
        shaft.getPoints().setAll(body.segment(SHAFT[0], SHAFT[1], normalX, normalY));

        List<Node> behind = new ArrayList<>();
        List<Node> front = new ArrayList<>();
        double axisDepth = body.depth(FLIGHT_CENTER_POSITION, 0, 0);
        double fullFlightArea = FLIGHT_PROFILE_AREA * LENGTH * Math.pow(body.scale(FLIGHT_CENTER_POSITION), 2);
        for (int index = 0; index < FLIGHT_COUNT; index++) {
            double angle = Math.toRadians(spinDegrees + FLIGHT_ANGLE_OFFSET + FLIGHT_ANGLE_STEP * index);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            List<Double> points = new ArrayList<>();
            for (double[] vertex : FLIGHT_PROFILE) {
                Point projected = body.point(vertex[0], vertex[1] * cos, vertex[1] * sin);
                points.add(projected.x());
                points.add(projected.y());
            }
            Polygon flight = flights[index];
            flight.getPoints().setAll(points);
            double visibleRatio = Math.min(1, polygonArea(points) / fullFlightArea);
            flight.setFill(FLIGHT_DARK.interpolate(FLIGHT_LIGHT,
                    MIN_FLIGHT_BRIGHTNESS + (1 - MIN_FLIGHT_BRIGHTNESS) * visibleRatio));
            double flightDepth = body.depth(FLIGHT_CENTER_POSITION,
                    FLIGHT_CENTER_RADIUS * cos, FLIGHT_CENTER_RADIUS * sin);
            (flightDepth > axisDepth ? behind : front).add(flight);
        }

        List<Node> ordered = new ArrayList<>(behind);
        ordered.add(needle);
        ordered.addAll(barrelSegments);
        ordered.addAll(knurls);
        ordered.add(barrelCap);
        ordered.add(shaft);
        ordered.addAll(front);
        getChildren().setAll(ordered);
    }

    /** 축에 수직 방향으로 어두운 면 → 밝은 면 → 어두운 면으로 넘어가는 금속 그라디언트. */
    private static LinearGradient metal(Body body, double position, double radius,
            double normalX, double normalY, Color light, Color dark) {
        Point center = body.point(position, 0, 0);
        double width = Math.max(radius * body.scale(position), MIN_LENGTH);
        return new LinearGradient(
                center.x() - normalX * width, center.y() - normalY * width,
                center.x() + normalX * width, center.y() + normalY * width,
                false, CycleMethod.NO_CYCLE,
                new Stop(0, dark), new Stop(0.35, light), new Stop(1, dark));
    }

    private static double polygonArea(List<Double> points) {
        double sum = 0;
        int count = points.size() / 2;
        for (int index = 0; index < count; index++) {
            int next = (index + 1) % count;
            sum += points.get(index * 2) * points.get(next * 2 + 1)
                    - points.get(next * 2) * points.get(index * 2 + 1);
        }
        return Math.abs(sum) / 2;
    }

    /** 떨림(꼬리 기울임)을 반영한 다트 로컬 좌표 투영. position은 0.0~1.0 축 위치. */
    private record Body(Pose pose, double wobble) {
        Point point(double position, double right, double up) {
            double along = position * LENGTH;
            return pose.project(along, right + along * wobble, up);
        }

        double scale(double position) {
            double along = position * LENGTH;
            return pose.scale(along, along * wobble, 0);
        }

        double depth(double position, double right, double up) {
            double along = position * LENGTH;
            return pose.depth(along, right + along * wobble, up);
        }

        /** 두 단면 사이 몸통의 화면 윤곽(사다리꼴). */
        Double[] segment(double[] from, double[] to, double normalX, double normalY) {
            Point start = point(from[0], 0, 0);
            Point end = point(to[0], 0, 0);
            double startWidth = from[1] * scale(from[0]);
            double endWidth = to[1] * scale(to[0]);
            return new Double[] {
                start.x() + normalX * startWidth, start.y() + normalY * startWidth,
                end.x() + normalX * endWidth, end.y() + normalY * endWidth,
                end.x() - normalX * endWidth, end.y() - normalY * endWidth,
                start.x() - normalX * startWidth, start.y() - normalY * startWidth
            };
        }
    }
}
