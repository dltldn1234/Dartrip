package com.dartrip.component;

import com.dartrip.controller.DartView;
import com.dartrip.model.Region;
import com.dartrip.repository.RegionRepository;
import com.dartrip.util.KoreaMapProjection;
import com.dartrip.util.MapCoordinateConverter;
import com.dartrip.util.MapCoordinateConverter.MapBounds;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import javafx.beans.property.DoubleProperty;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

/** Responsive vector map panel and region markers. */
public final class MapView extends Pane {
    private static final double MAP_PADDING = 16;
    private static final double MAP_PATH_UNITS = 1000;
    private final Map<String, Group> markers = new HashMap<>();
    private final SVGPath mapShape = new SVGPath();
    private final Label attribution = new Label("© OpenStreetMap contributors · Natural Earth");
    private final Circle impact = new Circle(20, Color.TRANSPARENT);
    private final Group dartLayer = new Group();
    private MapBounds mapBounds;
    private double mapOriginX;
    private double mapOriginY;

    public MapView() {
        getStyleClass().add("map-panel");
        mapShape.setContent(loadMapPath());
        mapShape.setFillRule(FillRule.EVEN_ODD);
        mapShape.setFill(Color.web("#e9eee8"));
        mapShape.setStroke(Color.web("#a6b8ad"));
        mapShape.setStrokeWidth(2.0);
        mapShape.setMouseTransparent(true);
        attribution.getStyleClass().add("map-attribution");
        attribution.setMouseTransparent(true);
        impact.setStroke(Color.web("#e45c42"));
        impact.setStrokeWidth(2.0);
        impact.setMouseTransparent(true);
        getChildren().addAll(mapShape, impact, dartLayer);
        for (Region region : RegionRepository.defaultRegions()) {
            Group marker = createMarker(region);
            markers.put(region.getName(), marker);
            getChildren().add(marker);
        }
        getChildren().add(attribution);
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

    private Group createMarker(Region region) {
        Circle dot = new Circle(5, Color.web("#e45c42"));
        dot.setStroke(Color.WHITE);
        dot.setStrokeWidth(2);
        Label label = new Label(region.getName());
        label.getStyleClass().add("region-label");
        label.setLayoutX(9);
        label.setLayoutY(-12);
        Group marker = new Group(dot, label);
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

    public Point launchPoint() {
        return new Point(Math.max(40, getWidth() - 35), Math.max(45, getHeight() - 35));
    }

    public void setDart(Node dart) {
        dartLayer.getChildren().setAll(dart);
    }

    public void clearDart() {
        dartLayer.getChildren().clear();
        impact.setRadius(0);
        impact.setOpacity(0);
    }

    public void positionDart(Node dart, double tipX, double tipY, double angleDegrees) {
        dart.setLayoutX(tipX);
        dart.setLayoutY(tipY);
        if (dart instanceof DartView dartView) {
            dartView.setFlightAngle(angleDegrees);
        } else {
            dart.setRotate(angleDegrees);
        }
    }

    public void showImpact(double x, double y) {
        impact.setCenterX(x);
        impact.setCenterY(y);
        impact.setRadius(4);
        impact.setOpacity(0.9);
    }

    public DoubleProperty impactRadiusProperty() {
        return impact.radiusProperty();
    }

    public DoubleProperty impactOpacityProperty() {
        return impact.opacityProperty();
    }

    public void highlight(Region selected) {
        for (Map.Entry<String, Group> entry : markers.entrySet()) {
            Circle dot = (Circle) entry.getValue().getChildren().getFirst();
            boolean active = entry.getKey().equals(selected.getName());
            dot.setRadius(active ? 8 : 5);
            dot.setFill(active ? Color.web("#e45c42") : Color.web("#84968d"));
        }
    }

    public void clearSelection() {
        markers.values().forEach(marker -> {
            Circle dot = (Circle) marker.getChildren().getFirst();
            dot.setRadius(5);
            dot.setFill(Color.web("#84968d"));
        });
    }

    private void layoutMap() {
        double viewportWidth = Math.max(1, getWidth() - MAP_PADDING * 2);
        double viewportHeight = Math.max(1, getHeight() - MAP_PADDING * 2);
        MapBounds fitted = MapCoordinateConverter.fit(
                viewportWidth, viewportHeight, KoreaMapProjection.aspectRatio(), 1);
        mapBounds = new MapBounds(0, 0, fitted.width(), fitted.height());
        mapOriginX = MAP_PADDING + fitted.x();
        mapOriginY = MAP_PADDING + fitted.y();
        mapShape.setLayoutX(mapOriginX);
        mapShape.setLayoutY(mapOriginY);
        mapShape.getTransforms().setAll(new Scale(
                mapBounds.width() / MAP_PATH_UNITS,
                mapBounds.height() / MAP_PATH_UNITS, 0, 0));
        markers.values().forEach(marker -> {
            Region region = (Region) marker.getUserData();
            Point point = MapCoordinateConverter.toScreen(region.getMapX(), region.getMapY(), mapBounds);
            marker.setLayoutX(mapOriginX + point.x());
            marker.setLayoutY(mapOriginY + point.y());
        });
        attribution.setLayoutX(Math.max(MAP_PADDING, getWidth() - 310));
        attribution.setLayoutY(Math.max(MAP_PADDING, getHeight() - 32));
    }
}
