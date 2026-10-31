package com.dartrip.controller;

import com.dartrip.component.MapView;
import com.dartrip.model.Region;
import com.dartrip.model.Place;
import com.dartrip.model.TravelStyle;
import com.dartrip.model.CourseDuration;
import com.dartrip.model.TravelPreference;
import com.dartrip.service.RecommendationManager;
import com.dartrip.service.TravelCourseManager;
import com.dartrip.repository.RegionRepository;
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
    private final RecommendationManager recommendationManager;
    private VBox recommendationPanel;
    private VBox headingView;
    private HBox actionView;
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
        recommendationManager = new RecommendationManager(regions);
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
        headingView = heading;
        setTop(heading);

        mapView.setMinSize(280, 260);
        mapView.setPrefSize(900, 560);
        BorderPane.setMargin(mapView, new Insets(0, 24, 0, 24));
        setCenter(mapView);

        throwButton.getStyleClass().add("throw-button");
        HBox actions = new HBox(throwButton);
        actions.setAlignment(Pos.CENTER);
        actions.setPadding(new Insets(16, 24, 28, 24));
        actionView = actions;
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
        resultSubtitle.setText("장소 데이터는 아직 제공되지 않습니다.");
        recommendationPanel = new VBox(10);
        recommendationPanel.setPadding(new Insets(18));
        List<Place> places = recommendationManager.recommend(selectedRegion, TravelStyle.RANDOM);
        if (places.isEmpty()) {
            recommendationPanel.getChildren().add(new Label("이 지역의 검증된 장소 데이터가 없습니다."));
        } else {
            places.forEach(place -> {
                VBox card = new VBox(5, new Label(place.getName()), new Label(place.getDescription()),
                        new Label(place.getRecommendationInfo()), new Label("주소: " + place.getAddress()));
                card.getStyleClass().add("place-card");
                recommendationPanel.getChildren().add(card);
            });
        }
        Button makeCourse = new Button("여행 코스 만들기");
        makeCourse.setOnAction(event -> showCourseForm());
        recommendationPanel.getChildren().add(makeCourse);
        mapView.setVisible(false);
        mapView.setManaged(false);
        setCenter(recommendationPanel);
        state = DartState.RESULT;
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

    private void showCourseForm() {
        javafx.scene.control.ComboBox<CourseDuration> duration = new javafx.scene.control.ComboBox<>();
        duration.getItems().setAll(CourseDuration.values()); duration.setValue(CourseDuration.DAY_TRIP);
        javafx.scene.control.ComboBox<TravelStyle> style = new javafx.scene.control.ComboBox<>();
        style.getItems().setAll(TravelStyle.values()); style.setValue(TravelStyle.RANDOM);
        Label budget = new Label("예산·인원: 참고용 (수용 여부 및 가격 데이터 없음)");
        Button generate = new Button("코스 생성");
        VBox form = new VBox(12, new Label(selectedRegion.getName() + " 여행 조건"), duration, style, budget, generate);
        form.setPadding(new Insets(24));
        generate.setOnAction(event -> {
            TravelPreference preference = new TravelPreference(style.getValue(), duration.getValue(),
                    TravelPreference.BudgetLevel.MODERATE, TravelPreference.PartySize.SOLO);
            var course = new TravelCourseManager(recommendationManager).generate(selectedRegion, preference);
            VBox result = new VBox(12, new Label(course.description()));
            if (course.courseStops().isEmpty()) result.getChildren().add(new Label("코스를 만들 장소 데이터가 없습니다."));
            course.courseStops().forEach(stop -> result.getChildren().add(new VBox(5,
                    new Label(stop.timeSlot() + " — " + stop.place().getName()),
                    new Label(stop.place().getRecommendationInfo()), new Label("체류 시간: " + stop.suggestedDuration()))));
            Button again = new Button("다시 생성"); again.setOnAction(e -> showCourseForm());
            Button back = new Button("추천으로 돌아가기"); back.setOnAction(e -> setCenter(recommendationPanel));
            result.getChildren().addAll(again, back); result.setPadding(new Insets(24)); setCenter(result);
        });
        setCenter(form);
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
