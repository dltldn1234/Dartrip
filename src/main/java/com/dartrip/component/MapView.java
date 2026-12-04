package com.dartrip.component;

import com.dartrip.model.Region;
import com.dartrip.repository.RegionRepository;
import com.dartrip.util.KoreaMapProjection;
import com.dartrip.util.MapCoordinateConverter;
import com.dartrip.util.MapCoordinateConverter.MapBounds;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

/** 벽에 걸린 대한민국 지도 패널. 지역 마커, 다트 레이어, 착탄 효과를 그린다. */
public final class MapView extends Pane {
    private static final double MAP_PADDING = 28;
    private static final double MAP_PATH_UNITS = 1000;
    private static final double CORNER_RADIUS = 18;
    private static final double LAND_STROKE_PX = 1.2;
    private static final double ATTRIBUTION_MARGIN = 12;

    // 1인칭 카메라 배치: 손은 화면 아래 오른쪽, 시선 중심은 지도 중앙보다 약간 위.
    private static final double LAUNCH_X_RATIO = 0.7;
    private static final double LAUNCH_Y_RATIO = 0.74;
    private static final double VIEW_CENTER_Y_RATIO = 0.45;
    private static final double FOCAL_RATIO = 0.9;

    private static final double RING_START_RADIUS = 3;
    private static final double RING_END_RADIUS = 34;
    private static final double RING_START_OPACITY = 0.9;
    private static final Duration RING_DURATION = Duration.millis(520);
    private static final Duration SECOND_RING_DELAY = Duration.millis(110);
    private static final double SHAKE_PX = 6;
    private static final double SHAKE_HORIZONTAL_RATIO = 0.5;
    private static final int SHAKE_STEPS = 6;
    private static final Duration SHAKE_STEP = Duration.millis(32);
    private static final Duration MARKER_POP = Duration.millis(260);
    private static final double MARKER_POP_SCALE = 1.35;

    private final Map<String, Group> markers = new LinkedHashMap<>();
    private final Group world = new Group();
    private final SVGPath land = new SVGPath();
    private final Circle firstRing = createRing();
    private final Circle secondRing = createRing();
    private final Group dartLayer = new Group();
    private final Label attribution = new Label("© OpenStreetMap contributors · Natural Earth");
    private final Rectangle clip = new Rectangle();
    private MapBounds mapBounds;
    private double mapOriginX;
    private double mapOriginY;

    public MapView() {
        getStyleClass().add("map-panel");
        land.setContent(loadMapPath());
        land.setFillRule(FillRule.EVEN_ODD);
        land.getStyleClass().add("map-land");
        land.setEffect(new DropShadow(22, 0, 6, Color.rgb(36, 72, 92, 0.22)));
        land.setMouseTransparent(true);
        world.getChildren().addAll(land, firstRing, secondRing);
        for (Region region : RegionRepository.defaultRegions()) {
            Group marker = createMarker(region);
            markers.put(region.getName(), marker);
            world.getChildren().add(marker);
        }
        world.getChildren().add(dartLayer);
        attribution.getStyleClass().add("map-attribution");
        attribution.setMouseTransparent(true);
        getChildren().addAll(world, attribution);

        clip.setArcWidth(CORNER_RADIUS * 2);
        clip.setArcHeight(CORNER_RADIUS * 2);
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        widthProperty().addListener((observable, oldValue, newValue) -> layoutMap());
        heightProperty().addListener((observable, oldValue, newValue) -> layoutMap());
    }

    private static String loadMapPath() {
        try (var input = Objects.requireNonNull(
                MapView.class.getResourceAsStream("/images/south-korea.svgpath"),
                "Required South Korea map data is missing.")) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read South Korea map data.", exception);
        }
    }

    /** 착탄 링은 반지름·투명도 0으로 시작해 던지기 전에는 보이지 않는다. */
    private static Circle createRing() {
        Circle ring = new Circle(0, Color.TRANSPARENT);
        ring.getStyleClass().add("impact-ring");
        ring.setOpacity(0);
        ring.setMouseTransparent(true);
        return ring;
    }

    private Group createMarker(Region region) {
        Circle halo = new Circle(11);
        halo.getStyleClass().add("region-halo");
        Circle dot = new Circle(5);
        dot.getStyleClass().add("region-dot");
        Label label = new Label(region.getName());
        label.getStyleClass().add("region-label");
        label.setLayoutX(10);
        label.setLayoutY(-11);
        Group marker = new Group(halo, dot, label);
        marker.getStyleClass().add("region-marker");
        marker.setUserData(region);
        return marker;
    }

    public Point targetFor(Region region) {
        if (mapBounds == null) {
            layoutMap();
        }
        Point point = MapCoordinateConverter.toScreen(region.getMapX(), region.getMapY(), mapBounds);
        return new Point(mapOriginX + point.x(), mapOriginY + point.y());
    }

    /** 1인칭 시점에서 다트를 쥔 손이 보이는 화면 위치. */
    public Point launchPoint() {
        return new Point(getWidth() * LAUNCH_X_RATIO, getHeight() * LAUNCH_Y_RATIO);
    }

    /** 원근 투영의 시선 중심. */
    public Point viewCenter() {
        return new Point(getWidth() / 2, getHeight() * VIEW_CENTER_Y_RATIO);
    }

    public double focalLength() {
        return Math.max(getWidth(), getHeight()) * FOCAL_RATIO;
    }

    public void setDart(Node dart) {
        dartLayer.getChildren().setAll(dart);
    }

    public void clearDart() {
        dartLayer.getChildren().clear();
        firstRing.setOpacity(0);
        secondRing.setOpacity(0);
        world.setTranslateX(0);
        world.setTranslateY(0);
    }

    /** 다트가 꽂히는 순간의 물결 링과 지도 흔들림. */
    public Animation impactAnimation(Point target) {
        return new ParallelTransition(
                ringAnimation(firstRing, target, Duration.ZERO),
                ringAnimation(secondRing, target, SECOND_RING_DELAY),
                shakeAnimation());
    }

    private Animation ringAnimation(Circle ring, Point target, Duration delay) {
        ring.setCenterX(target.x());
        ring.setCenterY(target.y());
        ring.setRadius(RING_START_RADIUS);
        ring.setOpacity(0);
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(ring.radiusProperty(), RING_START_RADIUS),
                        new KeyValue(ring.opacityProperty(), RING_START_OPACITY)),
                new KeyFrame(RING_DURATION,
                        new KeyValue(ring.radiusProperty(), RING_END_RADIUS,
                                Interpolator.SPLINE(0.2, 0.8, 0.3, 1)),
                        new KeyValue(ring.opacityProperty(), 0, Interpolator.EASE_IN)));
        timeline.setDelay(delay);
        return timeline;
    }

    private Animation shakeAnimation() {
        Timeline shake = new Timeline();
        for (int step = 0; step <= SHAKE_STEPS; step++) {
            double amplitude = SHAKE_PX * (1.0 - (double) step / SHAKE_STEPS);
            double direction = step % 2 == 0 ? 1 : -1;
            shake.getKeyFrames().add(new KeyFrame(SHAKE_STEP.multiply(step),
                    new KeyValue(world.translateXProperty(),
                            direction * amplitude * SHAKE_HORIZONTAL_RATIO),
                    new KeyValue(world.translateYProperty(), direction * amplitude)));
        }
        return shake;
    }

    public void highlight(Region selected) {
        markers.forEach((name, marker) -> {
            boolean active = name.equals(selected.getName());
            marker.getStyleClass().removeAll("active", "dimmed");
            marker.getStyleClass().add(active ? "active" : "dimmed");
            if (active) {
                marker.toFront();
                dartLayer.toFront();
                ScaleTransition pop = new ScaleTransition(MARKER_POP, marker);
                pop.setFromX(1);
                pop.setFromY(1);
                pop.setToX(MARKER_POP_SCALE);
                pop.setToY(MARKER_POP_SCALE);
                pop.setAutoReverse(true);
                pop.setCycleCount(2);
                pop.setInterpolator(Interpolator.EASE_OUT);
                pop.play();
            }
        });
    }

    public void clearSelection() {
        markers.values().forEach(marker -> marker.getStyleClass().removeAll("active", "dimmed"));
    }

    private void layoutMap() {
        double viewportWidth = Math.max(1, getWidth() - MAP_PADDING * 2);
        double viewportHeight = Math.max(1, getHeight() - MAP_PADDING * 2);
        MapBounds fitted = MapCoordinateConverter.fit(
                viewportWidth, viewportHeight, KoreaMapProjection.aspectRatio(), 1);
        mapBounds = new MapBounds(0, 0, fitted.width(), fitted.height());
        mapOriginX = MAP_PADDING + fitted.x();
        mapOriginY = MAP_PADDING + fitted.y();
        double scaleX = mapBounds.width() / MAP_PATH_UNITS;
        double scaleY = mapBounds.height() / MAP_PATH_UNITS;
        land.setLayoutX(mapOriginX);
        land.setLayoutY(mapOriginY);
        land.getTransforms().setAll(new Scale(scaleX, scaleY, 0, 0));
        land.setStrokeWidth(LAND_STROKE_PX / Math.min(scaleX, scaleY));
        markers.values().forEach(marker -> {
            Region region = (Region) marker.getUserData();
            Point point = MapCoordinateConverter.toScreen(region.getMapX(), region.getMapY(), mapBounds);
            marker.setLayoutX(mapOriginX + point.x());
            marker.setLayoutY(mapOriginY + point.y());
        });
        attribution.setLayoutX(Math.max(ATTRIBUTION_MARGIN,
                getWidth() - attribution.prefWidth(-1) - ATTRIBUTION_MARGIN));
        attribution.setLayoutY(Math.max(ATTRIBUTION_MARGIN,
                getHeight() - attribution.prefHeight(-1) - ATTRIBUTION_MARGIN));
    }
}
