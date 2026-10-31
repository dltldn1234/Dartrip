package com.dartrip.component;

import com.dartrip.controller.DartView;
import com.dartrip.model.Region;
import com.dartrip.repository.RegionRepository;
import com.dartrip.util.MapCoordinateConverter;
import com.dartrip.util.MapCoordinateConverter.MapBounds;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.util.HashMap;
import java.util.Map;
import javafx.beans.property.DoubleProperty;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;

/** Responsive vector map panel and region markers. */
public final class MapView extends Pane {
    private static final double MAP_ASPECT = 0.78;
    private static final double[] OUTLINE = {
        0.30, 0.02, 0.55, 0.08, 0.76, 0.20, 0.71, 0.34, 0.89, 0.48,
        0.79, 0.63, 0.70, 0.70, 0.62, 0.86, 0.50, 0.96, 0.39, 0.82,
        0.28, 0.72, 0.16, 0.63, 0.23, 0.48, 0.13, 0.36, 0.25, 0.22
    };
    private final Map<String, Group> markers = new HashMap<>();
    private final Polygon mapShape = new Polygon();
    private final Circle impact = new Circle(20, Color.TRANSPARENT);
    private final Group dartLayer = new Group();
    private MapBounds mapBounds;

    public MapView() {
        getStyleClass().add("map-panel");
        mapShape.setFill(Color.web("#e9eee8"));
        mapShape.setStroke(Color.web("#c8d4cc"));
        mapShape.setStrokeWidth(1.2);
        impact.setStroke(Color.web("#e45c42"));
        impact.setStrokeWidth(2.0);
        impact.setMouseTransparent(true);
        getChildren().addAll(mapShape, impact, dartLayer);
        for (Region region : RegionRepository.defaultRegions()) {
            Group marker = createMarker(region);
            markers.put(region.getName(), marker);
            getChildren().add(marker);
        }
        widthProperty().addListener((observable, oldValue, newValue) -> layoutMap());
        heightProperty().addListener((observable, oldValue, newValue) -> layoutMap());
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
        return new Point(point.x() + (getWidth() - mapBounds.width()) / 2,
                point.y() + (getHeight() - mapBounds.height()) / 2);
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
        double width = Math.max(1, getWidth() - 32);
        double height = Math.max(1, getHeight() - 32);
        mapBounds = MapCoordinateConverter.fit(width, height, MAP_ASPECT, 1);
        double originX = (getWidth() - mapBounds.width()) / 2;
        double originY = (getHeight() - mapBounds.height()) / 2;
        mapShape.getPoints().clear();
        for (int i = 0; i < OUTLINE.length; i += 2) {
            mapShape.getPoints().add(originX + OUTLINE[i] * mapBounds.width());
            mapShape.getPoints().add(originY + OUTLINE[i + 1] * mapBounds.height());
        }
        markers.values().forEach(marker -> {
            Region region = (Region) marker.getUserData();
            Point point = MapCoordinateConverter.toScreen(region.getMapX(), region.getMapY(), mapBounds);
            marker.setLayoutX(originX + point.x());
            marker.setLayoutY(originY + point.y());
        });
    }
}
