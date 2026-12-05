package com.dartrip.controller;

import com.dartrip.component.MapView;
import com.dartrip.model.Region;
import com.dartrip.model.Place;
import com.dartrip.model.TravelStyle;
import com.dartrip.service.RecommendationManager;
import com.dartrip.repository.RegionRepository;
import com.dartrip.repository.PlaceRepository;
import com.dartrip.service.DartManager;
import com.dartrip.util.DartFlightPath;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.util.List;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Owns dart interaction, lifecycle state, and presentation. */
public final class DartController extends BorderPane {
    private static final long FLIGHT_NANOS = 880_000_000L;
    private final DartManager dartManager;
    private final MapView mapView = new MapView();
    private final HBox workspace = new HBox(16);
    private final Button throwButton = new Button("다트 던지기");
    private final RecommendationManager recommendationManager;
    private VBox recommendationPanel;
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
        PlaceRepository.populate(regions);
        dartManager = new DartManager(regions);
        recommendationManager = new RecommendationManager(regions);
        buildLayout();
        throwButton.setOnAction(event -> throwDart());
        throwButton.setDisable(true);
        mapView.setOnMapReady(() -> throwButton.setDisable(false));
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

        mapView.setMinSize(260, 260);
        mapView.setPrefSize(900, 560);
        HBox.setHgrow(mapView, Priority.ALWAYS);
        workspace.getChildren().setAll(mapView);
        setCenter(workspace);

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
        if (recommendationPanel != null) {
            recommendationPanel.setVisible(false);
            recommendationPanel.setManaged(false);
        }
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
        mapView.resetMap();

        try {
            selectedRegion = dartManager.selectRegion();
            Point origin = mapView.launchPoint();
            Point target = mapView.targetFor(selectedRegion);
            DartView dart = new DartView();
            mapView.setDart(dart);
            mapView.positionDart(dart, origin.x(), origin.y(), -135);
            state = DartState.FLYING;
            startFlight(dart, origin, target);
        } catch (RuntimeException exception) {
            stopAnimations();
            state = DartState.IDLE;
            throwButton.setDisable(false);
            throwButton.setText("다트 던지기");
            resultTitle.setText("다시 시도해 주세요");
            resultSubtitle.setText("목적지를 준비하지 못했습니다.");
        }
    }

    private void startFlight(DartView dart, Point origin, Point target) {
        long startedAt = System.nanoTime();
        flightTimeline = new Timeline(new KeyFrame(Duration.millis(16), event -> {
            double rawProgress = (double) (System.nanoTime() - startedAt) / FLIGHT_NANOS;
            double progress = Math.min(1.0, Math.max(0.0, rawProgress));
            double eased = Interpolator.EASE_IN.interpolate(0.0, 1.0, progress);
            double arcHeight = Math.min(75, mapView.getHeight() * 0.12);
            DartFlightPath.Pose pose = DartFlightPath.at(origin, target, eased, arcHeight);
            dart.setScaleX(pose.scale());
            dart.setScaleY(pose.scale());
            mapView.positionDart(dart, pose.tip().x(), pose.tip().y(), pose.angleDegrees());
            if (progress >= 1.0) {
                flightTimeline.stop();
                mapView.positionDart(dart, target.x(), target.y(), pose.angleDegrees());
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
        resultSubtitle.setText("여행 스타일과 장소 유형을 선택해 추천을 살펴보세요.");

        ComboBox<RecommendationManager.Category> categoryPicker = new ComboBox<>();
        categoryPicker.getItems().setAll(RecommendationManager.Category.values());
        categoryPicker.setValue(RecommendationManager.Category.ALL);
        ComboBox<TravelStyle> stylePicker = new ComboBox<>();
        stylePicker.getItems().setAll(TravelStyle.values());
        stylePicker.setValue(TravelStyle.RANDOM);
        HBox filters = new HBox(10, new Label("장소 유형"), categoryPicker,
                new Label("여행 스타일"), stylePicker);
        filters.setAlignment(Pos.CENTER_LEFT);

        VBox cards = new VBox(12);
        cards.getStyleClass().add("recommendation-list");
        refreshRecommendationCards(cards, categoryPicker.getValue(), stylePicker.getValue());
        categoryPicker.valueProperty().addListener((observable, oldValue, newValue) ->
                refreshRecommendationCards(cards, newValue, stylePicker.getValue()));
        stylePicker.valueProperty().addListener((observable, oldValue, newValue) ->
                refreshRecommendationCards(cards, categoryPicker.getValue(), newValue));

        ScrollPane scrollPane = new ScrollPane(cards);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("recommendation-scroll");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        Label sectionTitle = new Label(selectedRegion.getName() + " 추천 장소");
        sectionTitle.getStyleClass().add("section-title");
        Label dataAttribution = new Label(
                "© OpenStreetMap 기여자 · 추천 장소 데이터 ODbL 1.0 · openstreetmap.org/copyright");
        dataAttribution.getStyleClass().add("map-attribution");
        dataAttribution.setWrapText(true);
        recommendationPanel = new VBox(14, sectionTitle, filters, scrollPane, dataAttribution);
        recommendationPanel.setPadding(new Insets(18, 28, 24, 28));
        recommendationPanel.setMinWidth(220);
        recommendationPanel.setPrefWidth(360);
        recommendationPanel.setMaxWidth(440);
        recommendationPanel.setVisible(true);
        recommendationPanel.setManaged(true);
        if (!workspace.getChildren().contains(recommendationPanel)) {
            workspace.getChildren().add(recommendationPanel);
        }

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

    private void refreshRecommendationCards(VBox cards,
            RecommendationManager.Category category, TravelStyle style) {
        cards.getChildren().clear();
        List<Place> places = recommendationManager.recommend(selectedRegion, category, style, 30);
        if (places.isEmpty()) {
            Label emptyState = new Label("조건에 맞는 검증된 장소 정보가 아직 없습니다.");
            emptyState.getStyleClass().add("empty-state");
            cards.getChildren().add(emptyState);
            return;
        }
        places.forEach(place -> {
            Label placeName = new Label(place.getName());
            placeName.getStyleClass().add("place-title");
            VBox card = new VBox(6, placeName,
                    new Label(place.getRecommendationInfo()),
                    new Label(place.getDescription()),
                    new Label("주소: " + place.getAddress()));
            card.getStyleClass().add("place-card");
            cards.getChildren().add(card);
        });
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
