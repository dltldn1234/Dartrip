package com.dartrip.component;

import com.dartrip.model.GeoPoint;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.repository.RegionRepository;
import com.dartrip.util.KoreaMapProjection;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.concurrent.Worker.State;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.util.Duration;

/**
 * 전국 행정동 경계를 표시하는 OpenStreetMap 웹 지도 패널.
 * 지도 위에 1인칭 다트 레이어와 착탄 효과를 겹쳐 그린다.
 */
public final class MapView extends Pane implements PlacePinBoard {
    private static final String MAP_TEMPLATE_PATH = "/maps/map.html";
    private static final String LEAFLET_CSS_PATH = "/maps/leaflet/leaflet.css";
    private static final String LEAFLET_JS_PATH = "/maps/leaflet/leaflet.js";
    private static final String BOUNDARIES_PATH = "/data/korea-administrative-boundaries.geojson";
    /** 읍·면·동 경계를 합친 전국 외곽선. 지도에서 대한민국 바깥을 가리는 데 쓴다. */
    private static final String OUTLINE_PATH = "/data/korea-outline.geojson";
    private static final String APPLICATION_USER_AGENT =
            "Dartrip/0.1.0-SNAPSHOT";
    private static final double CORNER_RADIUS = 18;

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
    /** map.html resetCountryView의 장면 전환(0.18초 페이드아웃 + 0.18초 페이드인)보다 약간 길게 기다린다. */
    private static final Duration RESET_VIEW_DURATION = Duration.millis(420);

    private final WebView webView = new WebView();
    private final WebEngine webEngine = webView.getEngine();
    private final Circle firstRing = createRing();
    private final Circle secondRing = createRing();
    private final Group effectLayer = new Group(firstRing, secondRing);
    private final Group confettiLayer = new Group();
    private final Group dartLayer = new Group();
    private final RandomGenerator confettiRandom = RandomGenerator.getDefault();
    private Animation confetti;
    private final Label loadingNotice = new Label("전국 지도를 불러오는 중...");
    private final Rectangle clip = new Rectangle();
    private boolean mapReady;
    private boolean zoomedIn;
    private Runnable mapReadyHandler = () -> { };

    public MapView() {
        getStyleClass().add("map-panel");
        webEngine.setJavaScriptEnabled(true);
        webEngine.setUserAgent(APPLICATION_USER_AGENT);
        webView.setContextMenuEnabled(false);
        effectLayer.setMouseTransparent(true);
        confettiLayer.setMouseTransparent(true);
        dartLayer.setMouseTransparent(true);
        loadingNotice.setMouseTransparent(true);
        loadingNotice.getStyleClass().add("map-loading-notice");
        getChildren().addAll(webView, effectLayer, confettiLayer, dartLayer, loadingNotice);

        clip.setArcWidth(CORNER_RADIUS * 2);
        clip.setArcHeight(CORNER_RADIUS * 2);
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);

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

    /** 착탄 링은 반지름·투명도 0으로 시작해 던지기 전에는 보이지 않는다. */
    private static Circle createRing() {
        Circle ring = new Circle(0, Color.TRANSPARENT);
        ring.getStyleClass().add("impact-ring");
        ring.setOpacity(0);
        return ring;
    }

    public void setOnMapReady(Runnable handler) {
        mapReadyHandler = Objects.requireNonNull(handler, "handler");
        if (mapReady) {
            mapReadyHandler.run();
        }
    }

    private void initializeMap() {
        try {
            webEngine.executeScript(
                    "window.setCountryOutline(" + toJavaScriptString(readResource(OUTLINE_PATH)) + ")");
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
                .replace(" ", "\\u2028")
                .replace(" ", "\\u2029") + "\"";
    }

    @Override
    public void showPins(List<Place> places, boolean numbered) {
        if (!mapReady) {
            return;
        }
        StringBuilder pins = new StringBuilder("[");
        for (int index = 0; index < places.size(); index++) {
            Place place = places.get(index);
            Optional<GeoPoint> location = place.getLocation();
            if (location.isEmpty()) {
                continue;
            }
            if (pins.length() > 1) {
                pins.append(',');
            }
            pins.append("{index:").append(index)
                    .append(",lat:").append(location.get().latitude())
                    .append(",lng:").append(location.get().longitude())
                    .append(",name:").append(toJavaScriptString(place.getName()))
                    .append(",category:").append(toJavaScriptString(place.getCategoryLabel()))
                    .append('}');
        }
        pins.append(']');
        webEngine.executeScript("window.showPlacePins(" + pins + "," + numbered + ")");
    }

    @Override
    public void highlightPin(int index, boolean active) {
        if (mapReady) {
            webEngine.executeScript("window.highlightPlacePin(" + index + "," + active + ")");
        }
    }

    @Override
    public void clearPins() {
        if (mapReady) {
            webEngine.executeScript("window.clearPlacePins()");
        }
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
        if (confetti != null) {
            confetti.stop();
            confetti = null;
        }
        confettiLayer.getChildren().clear();
        firstRing.setOpacity(0);
        secondRing.setOpacity(0);
        shakeTargets().forEach(node -> {
            node.setTranslateX(0);
            node.setTranslateY(0);
        });
    }

    /** 다트가 꽂히는 순간의 물결 링과 지도 흔들림. */
    public Animation impactAnimation(Point target) {
        return new ParallelTransition(
                ringAnimation(firstRing, target, Duration.ZERO),
                ringAnimation(secondRing, target, SECOND_RING_DELAY),
                shakeAnimation());
    }

    /** 꽂힌 지점에서 색종이를 터뜨린다. 착탄 애니메이션과 별개로 바로 재생된다. */
    public void celebrate(Point target) {
        if (confetti != null) {
            confetti.stop();
        }
        confettiLayer.getChildren().clear();
        confetti = ConfettiBurst.create(confettiLayer, target, confettiRandom);
        confetti.play();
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
            List<KeyValue> values = new ArrayList<>();
            for (Node node : shakeTargets()) {
                values.add(new KeyValue(node.translateXProperty(),
                        direction * amplitude * SHAKE_HORIZONTAL_RATIO));
                values.add(new KeyValue(node.translateYProperty(), direction * amplitude));
            }
            shake.getKeyFrames().add(new KeyFrame(SHAKE_STEP.multiply(step),
                    values.toArray(KeyValue[]::new)));
        }
        return shake;
    }

    private List<Node> shakeTargets() {
        return List.of(webView, effectLayer, dartLayer);
    }

    /** 선택 지역 경계를 그리고 그 지역으로 부드럽게 확대한다(웹 지도 애니메이션). */
    public void highlight(Region selected) {
        requireMapReady();
        Point geographic = KoreaMapProjection.toGeographic(selected.getMapX(), selected.getMapY());
        webEngine.executeScript("window.highlightRegion("
                + toJavaScriptString(selected.getCode()) + ","
                + geographic.y() + "," + geographic.x() + ","
                + toJavaScriptString(selected.getName()) + ")");
        zoomedIn = true;
    }

    public void clearSelection() {
        if (mapReady) {
            webEngine.executeScript("window.clearRegionSelection()");
        }
    }

    /**
     * 전국 보기로 돌아간다. 확대된 상태였다면 부드럽게 축소하며,
     * 다트 좌표가 정확하도록 호출자는 반환된 시간만큼 기다린 뒤 목표 좌표를 계산해야 한다.
     */
    public Duration resetMap() {
        if (!mapReady) {
            return Duration.ZERO;
        }
        boolean animate = zoomedIn;
        webEngine.executeScript("window.resetCountryView(" + animate + ")");
        zoomedIn = false;
        return animate ? RESET_VIEW_DURATION : Duration.ZERO;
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
        loadingNotice.autosize();
        loadingNotice.relocate((getWidth() - loadingNotice.getWidth()) / 2,
                (getHeight() - loadingNotice.getHeight()) / 2);
    }
}
