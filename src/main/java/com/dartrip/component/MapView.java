package com.dartrip.component;

import com.dartrip.controller.DartView;
import com.dartrip.model.Region;
import com.dartrip.repository.RegionRepository;
import com.dartrip.util.KoreaMapProjection;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import javafx.beans.property.DoubleProperty;
import javafx.concurrent.Worker.State;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

/** Interactive OpenStreetMap basemap with nationwide administrative boundaries. */
public final class MapView extends Pane {
    private static final String MAP_TEMPLATE_PATH = "/maps/map.html";
    private static final String LEAFLET_CSS_PATH = "/maps/leaflet/leaflet.css";
    private static final String LEAFLET_JS_PATH = "/maps/leaflet/leaflet.js";
    private static final String BOUNDARIES_PATH = "/data/korea-administrative-boundaries.geojson";
    private static final String APPLICATION_USER_AGENT =
            "Dartrip/0.1.0-SNAPSHOT";

    private final WebView webView = new WebView();
    private final WebEngine webEngine = webView.getEngine();
    private final Circle impact = new Circle(20, Color.TRANSPARENT);
    private final Group dartLayer = new Group();
    private final Label loadingNotice = new Label("전국 지도를 불러오는 중...");
    private boolean mapReady;
    private Runnable mapReadyHandler = () -> { };

    public MapView() {
        getStyleClass().add("map-panel");
        webEngine.setJavaScriptEnabled(true);
        webEngine.setUserAgent(APPLICATION_USER_AGENT);
        webView.setContextMenuEnabled(false);
        impact.setStroke(Color.web("#e45c42"));
        impact.setStrokeWidth(2.0);
        impact.setMouseTransparent(true);
        loadingNotice.setMouseTransparent(true);
        loadingNotice.getStyleClass().add("map-loading-notice");
        getChildren().addAll(webView, impact, dartLayer, loadingNotice);
        webEngine.getLoadWorker().stateProperty().addListener((observable, oldState, newState) -> {
            if (newState == State.SUCCEEDED) {
                initializeMap();
            } else if (newState == State.FAILED) {
                loadingNotice.setText("지도를 불러오지 못했습니다. 인터넷 연결을 확인해 주세요.");
            }
        });
        webEngine.loadContent(loadMapHtml());
        webView.widthProperty().addListener((observable, oldValue, newValue) -> invalidateMapSize());
        webView.heightProperty().addListener((observable, oldValue, newValue) -> invalidateMapSize());
    }

    public void setOnMapReady(Runnable handler) {
        mapReadyHandler = Objects.requireNonNull(handler, "handler");
        if (mapReady) {
            mapReadyHandler.run();
        }
    }

    private void initializeMap() {
        try {
            String boundaries = readResource(BOUNDARIES_PATH);
            int featureCount = ((Number) webEngine.executeScript(
                    "window.setAdministrativeRegions(" + toJavaScriptString(boundaries) + ")")).intValue();
            int expectedCount = RegionRepository.defaultRegions().size();
            if (featureCount != expectedCount) {
                throw new IllegalStateException("Map boundaries and selectable regions do not match.");
            }
            mapReady = true;
            loadingNotice.setVisible(false);
            loadingNotice.setManaged(false);
            mapReadyHandler.run();
        } catch (RuntimeException exception) {
            loadingNotice.setText("전국 경계 데이터를 불러오지 못했습니다.");
        }
    }

    private static String loadMapHtml() {
        String template = readResource(MAP_TEMPLATE_PATH);
        String leafletCss = readResource(LEAFLET_CSS_PATH);
        String leafletJs = readResource(LEAFLET_JS_PATH);
        return template.replace("{{LEAFLET_CSS}}", leafletCss)
                .replace("{{LEAFLET_JS}}", leafletJs);
    }

    private static String readResource(String resourcePath) {
        try (var input = Objects.requireNonNull(
                MapView.class.getResourceAsStream(resourcePath),
                "Required map resource is missing: " + resourcePath)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read map resource: " + resourcePath, exception);
        }
    }

    private static String toJavaScriptString(String value) {
        return "\"" + value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\u2028", "\\u2028")
                .replace("\u2029", "\\u2029") + "\"";
    }

    public Point targetFor(Region region) {
        requireMapReady();
        Point geographic = KoreaMapProjection.toGeographic(region.getMapX(), region.getMapY());
        String target = Objects.toString(webEngine.executeScript(
                "window.targetForRegion(" + toJavaScriptString(region.getCode()) + ","
                        + geographic.y() + "," + geographic.x() + ")"));
        String[] coordinates = target.split(",", 2);
        if (coordinates.length != 2) {
            throw new IllegalStateException("Could not project the selected region onto the map.");
        }
        return new Point(Double.parseDouble(coordinates[0]), Double.parseDouble(coordinates[1]));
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
        requireMapReady();
        Point geographic = KoreaMapProjection.toGeographic(selected.getMapX(), selected.getMapY());
        webEngine.executeScript("window.highlightRegion("
                + toJavaScriptString(selected.getCode()) + ","
                + geographic.y() + "," + geographic.x() + ","
                + toJavaScriptString(selected.getName()) + ")");
    }

    public void clearSelection() {
        if (mapReady) {
            webEngine.executeScript("window.clearRegionSelection()");
        }
    }

    public void resetMap() {
        if (mapReady) {
            webEngine.executeScript("window.resetCountryView()");
        }
    }

    private void requireMapReady() {
        if (!mapReady) {
            throw new IllegalStateException("The map is not ready yet.");
        }
    }

    private void invalidateMapSize() {
        if (mapReady) {
            webEngine.executeScript("window.invalidateMapSize()");
        }
    }

    @Override
    protected void layoutChildren() {
        webView.resizeRelocate(0, 0, getWidth(), getHeight());
        dartLayer.resizeRelocate(0, 0, getWidth(), getHeight());
        impact.setLayoutX(0);
        impact.setLayoutY(0);
        loadingNotice.autosize();
        loadingNotice.relocate((getWidth() - loadingNotice.getWidth()) / 2,
                (getHeight() - loadingNotice.getHeight()) / 2);
    }
}
