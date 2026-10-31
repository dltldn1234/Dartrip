package com.dartrip.controller;

import com.dartrip.component.MapView;
import com.dartrip.model.Region;
import com.dartrip.repository.RegionRepository;
import com.dartrip.service.DartManager;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.util.List;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Owns dart interaction, lifecycle state, and presentation. */
public final class DartController extends BorderPane {
    private static final long FLIGHT_NANOS = 880_000_000L;
    private final DartManager dartManager;
    private final MapView mapView = new MapView();
    private final Button throwButton = new Button("다트 던지기");
    private final Label resultTitle = new Label("오늘의 여행지를 정해볼까요?");
    private final Label resultSubtitle = new Label("다트를 던져 지도의 목적지를 확인하세요.");
    private DartState state = DartState.IDLE;
    private Region selectedRegion;
    private Timeline flightTimeline;
    private Timeline impactTimeline;

    public DartController() {
        this(RegionRepository.defaultRegions());
    }

    public DartController(List<Region> regions) {
        dartManager = new DartManager(regions);
        buildLayout();
        throwButton.setOnAction(event -> throwDart());
    }

    private void buildLayout() {
        Label brand = new Label("DARTRIP");
        brand.getStyleClass().add("brand-label");
        Label eyebrow = new Label("대한민국, 어디든 오늘의 목적지");
        eyebrow.getStyleClass().add("eyebrow-label");
        resultTitle.getStyleClass().add("result-title");
        resultSubtitle.getStyleClass().add("result-subtitle");
        VBox heading = new VBox(8, brand, eyebrow, resultTitle, resultSubtitle);
        heading.setAlignment(Pos.CENTER_LEFT);
        heading.setPadding(new Insets(20, 28, 12, 28));
        setTop(heading);

        mapView.setMinSize(280, 260);
        mapView.setPrefSize(900, 560);
        BorderPane.setMargin(mapView, new Insets(0, 24, 0, 24));
        setCenter(mapView);

        throwButton.getStyleClass().add("throw-button");
        HBox actions = new HBox(throwButton);
        actions.setAlignment(Pos.CENTER);
        actions.setPadding(new Insets(16, 24, 28, 24));
        setBottom(actions);
        setPadding(new Insets(8));
        getStyleClass().add("app-root");
    }

    public DartState getState() {
        return state;
    }

    public Region getSelectedRegion() {
        return selectedRegion;
    }

    private void throwDart() {
        if (state != DartState.IDLE && state != DartState.RESULT) {
            return;
        }
        stopAnimations();
        state = DartState.PREPARING;
        throwButton.setDisable(true);
        throwButton.setText("던지는 중...");
        selectedRegion = null;
        resultTitle.setText("목적지를 향해 날아가는 중");
        resultSubtitle.setText("잠시만 기다려 주세요.");
        resultTitle.setOpacity(1);
        resultSubtitle.setOpacity(1);
        mapView.clearSelection();
        mapView.clearDart();

        try {
            selectedRegion = dartManager.selectRegion();
            Point origin = mapView.launchPoint();
            DartView dart = new DartView();
            mapView.setDart(dart);
            mapView.positionDart(dart, origin.x(), origin.y(), -135);
            state = DartState.FLYING;
            startFlight(dart, origin);
        } catch (RuntimeException exception) {
            stopAnimations();
            state = DartState.IDLE;
            throwButton.setDisable(false);
            throwButton.setText("다트 던지기");
            resultTitle.setText("다시 시도해 주세요");
            resultSubtitle.setText("목적지를 준비하지 못했습니다.");
        }
    }

    private void startFlight(DartView dart, Point origin) {
        long startedAt = System.nanoTime();
        flightTimeline = new Timeline(new KeyFrame(Duration.millis(16), event -> {
            double rawProgress = (double) (System.nanoTime() - startedAt) / FLIGHT_NANOS;
            double progress = Math.min(1.0, Math.max(0.0, rawProgress));
            double eased = Interpolator.EASE_IN.interpolate(0.0, 1.0, progress);
            Point target = mapView.targetFor(selectedRegion);
            double arc = Math.sin(Math.PI * eased) * Math.min(75, mapView.getHeight() * 0.12);
            double x = origin.x() + (target.x() - origin.x()) * eased;
            double y = origin.y() + (target.y() - origin.y()) * eased - arc;
            double nextProgress = Math.min(1.0, eased + 0.01);
            double nextX = origin.x() + (target.x() - origin.x()) * nextProgress;
            double nextY = origin.y() + (target.y() - origin.y()) * nextProgress
                    - Math.sin(Math.PI * nextProgress) * Math.min(75, mapView.getHeight() * 0.12);
            double angle = Math.toDegrees(Math.atan2(nextY - y, nextX - x)) - 180;
            double scale = 0.68 + 0.32 * eased;
            dart.setScaleX(scale);
            dart.setScaleY(scale);
            mapView.positionDart(dart, x, y, angle);
            if (progress >= 1.0) {
                flightTimeline.stop();
                mapView.positionDart(dart, target.x(), target.y(), angle);
                beginImpact(target, dart);
            }
        }));
        flightTimeline.setCycleCount(Timeline.INDEFINITE);
        flightTimeline.play();
    }

    private void beginImpact(Point target, DartView dart) {
        state = DartState.IMPACT;
        mapView.showImpact(target.x(), target.y());
        dart.setScaleX(1.0);
        dart.setScaleY(1.0);
        impactTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(mapView.impactRadiusProperty(), 4),
                        new KeyValue(mapView.impactOpacityProperty(), 0.9)),
                new KeyFrame(Duration.millis(220),
                        new KeyValue(mapView.impactRadiusProperty(), 26, Interpolator.EASE_OUT),
                        new KeyValue(mapView.impactOpacityProperty(), 0.0, Interpolator.EASE_IN),
                        new KeyValue(dart.scaleXProperty(), 0.92, Interpolator.EASE_OUT),
                        new KeyValue(dart.scaleYProperty(), 0.92, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(280), event -> {
                    mapView.positionDart(dart, target.x(), target.y(), dart.getFlightAngle());
                    dart.setScaleX(1.0);
                    dart.setScaleY(1.0);
                    mapView.highlight(selectedRegion);
                    revealResult();
                }));
        impactTimeline.play();
    }

    private void revealResult() {
        state = DartState.RESULT;
        resultTitle.setText("오늘의 여행지는 " + selectedRegion.getName() + "!");
        resultSubtitle.setText("새로운 목적지를 원하면 다시 던져보세요.");
        resultTitle.setOpacity(0);
        resultSubtitle.setOpacity(0);
        resultTitle.setTranslateY(8);
        resultSubtitle.setTranslateY(8);
        Timeline reveal = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(resultTitle.opacityProperty(), 0),
                        new KeyValue(resultSubtitle.opacityProperty(), 0),
                        new KeyValue(resultTitle.translateYProperty(), 8),
                        new KeyValue(resultSubtitle.translateYProperty(), 8)),
                new KeyFrame(Duration.millis(360), event -> {
                    throwButton.setDisable(false);
                    throwButton.setText("다시 던지기");
                },
                        new KeyValue(resultTitle.opacityProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(resultSubtitle.opacityProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(resultTitle.translateYProperty(), 0, Interpolator.EASE_OUT),
                        new KeyValue(resultSubtitle.translateYProperty(), 0, Interpolator.EASE_OUT)));
        reveal.play();
    }

    private void stopAnimations() {
        if (flightTimeline != null) {
            flightTimeline.stop();
        }
        if (impactTimeline != null) {
            impactTimeline.stop();
        }
    }
}
