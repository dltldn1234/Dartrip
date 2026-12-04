package com.dartrip.controller;

import com.dartrip.component.MapView;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.model.TravelStyle;
import com.dartrip.service.RecommendationManager;
import com.dartrip.repository.RegionRepository;
import com.dartrip.service.DartManager;
import com.dartrip.util.DartFlightPath;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.util.List;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
    private static final long FLIGHT_NANOS = 760_000_000L;
    private static final double FLIGHT_SPIN_DEGREES = 720;
    private static final Duration FRAME = Duration.millis(16);
    private static final Duration WIND_UP = Duration.millis(240);
    private static final double WIND_UP_PULL_PX = 26;
    private static final Duration IDLE_BOB = Duration.millis(1400);
    private static final double IDLE_BOB_PX = 5;
    private static final Duration WOBBLE = Duration.millis(520);
    private static final double WOBBLE_PX = 7;
    private static final double WOBBLE_CYCLES = 4.5;
    private static final double WOBBLE_DECAY = 4.0;
    private static final double NANOS_PER_MILLI = 1_000_000;
    private static final Duration REVEAL = Duration.millis(420);
    private static final double REVEAL_SHIFT_PX = 12;
    private static final Interpolator EASE_OUT_EXPO = Interpolator.SPLINE(0.2, 0.8, 0.2, 1);
    private static final Duration CARD_STAGGER = Duration.millis(70);
    private static final int FIRST_CARD_SLOT = 4;
    private static final Duration HOVER = Duration.millis(140);
    private static final double HOVER_SCALE = 1.03;
    private static final double SIDE_PANEL_WIDTH = 380;
    private static final int RECOMMENDATION_LIMIT = 30;

    private final DartManager dartManager;
    private final RecommendationManager recommendationManager;
    private final MapView mapView = new MapView();
    private final DartView dart = new DartView();
    private final Button throwButton = new Button("다트 던지기");
    private final Label statusChip = new Label();
    private final Label resultTitle = new Label("오늘의 여행지를 정해볼까요?");
    private final Label resultSubtitle =
            new Label("지도를 마주 보고 다트를 던져 보세요. 꽂히는 곳이 오늘의 여행지예요.");
    private final VBox recommendationSection = new VBox(14);
    private final Timeline idleBob = createIdleBob();
    private DartState state = DartState.IDLE;
    private Region selectedRegion;
    private double landedSpin;
    private Animation activeAnimation;

    public DartController() {
        this(RegionRepository.defaultRegions());
    }

    public DartController(List<Region> regions) {
        dartManager = new DartManager(regions);
        recommendationManager = new RecommendationManager(regions);
        buildLayout();
        throwButton.setOnAction(event -> throwDart());
        mapView.widthProperty().addListener((observable, oldValue, newValue) -> redrawDart());
        mapView.heightProperty().addListener((observable, oldValue, newValue) -> redrawDart());
        mapView.setDart(dart);
        updateStatus();
        idleBob.play();
    }

    private void buildLayout() {
        Label brand = new Label("DARTRIP");
        brand.getStyleClass().add("brand-label");
        Label tagline = new Label("찍히는 곳이 오늘의 여행지");
        tagline.getStyleClass().add("eyebrow-label");
        HBox header = new HBox(14, brand, tagline);
        header.setAlignment(Pos.BASELINE_LEFT);
        header.setPadding(new Insets(18, 28, 14, 28));
        setTop(header);

        mapView.setMinSize(320, 300);
        mapView.setPrefSize(820, 620);
        BorderPane.setMargin(mapView, new Insets(0, 12, 24, 24));
        setCenter(mapView);

        statusChip.getStyleClass().add("status-chip");
        resultTitle.getStyleClass().add("result-title");
        resultTitle.setWrapText(true);
        resultSubtitle.getStyleClass().add("result-subtitle");
        resultSubtitle.setWrapText(true);
        throwButton.getStyleClass().add("throw-button");
        throwButton.setMaxWidth(Double.MAX_VALUE);
        throwButton.setDefaultButton(true);
        addHoverLift(throwButton);
        VBox resultCard = new VBox(10, statusChip, resultTitle, resultSubtitle, throwButton);
        resultCard.getStyleClass().add("result-card");
        VBox.setMargin(throwButton, new Insets(8, 0, 0, 0));

        showRecommendationPlaceholder();
        VBox.setVgrow(recommendationSection, Priority.ALWAYS);
        VBox sidePanel = new VBox(16, resultCard, recommendationSection);
        sidePanel.getStyleClass().add("side-panel");
        sidePanel.setPrefWidth(SIDE_PANEL_WIDTH);
        sidePanel.setMinWidth(SIDE_PANEL_WIDTH);
        BorderPane.setMargin(sidePanel, new Insets(0, 24, 24, 12));
        setRight(sidePanel);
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
        selectedRegion = null;
        mapView.clearSelection();
        mapView.clearDart();
        mapView.setDart(dart);
        throwButton.setDisable(true);
        throwButton.setText("던지는 중...");
        setResultText("조준하는 중...", "숨을 고르고, 지도를 향해 던집니다.");
        showRecommendationPlaceholder();

        try {
            selectedRegion = dartManager.selectRegion();
            state = DartState.PREPARING;
            updateStatus();
            playWindUp();
        } catch (RuntimeException exception) {
            stopAnimations();
            selectedRegion = null;
            state = DartState.IDLE;
            updateStatus();
            renderHeldDart();
            throwButton.setDisable(false);
            throwButton.setText("다트 던지기");
            setResultText("다시 시도해 주세요", "목적지를 준비하지 못했습니다.");
        }
    }

    /** 던지기 직전 손을 뒤로 당겼다가 놓는 동작. */
    private void playWindUp() {
        renderHeldDart();
        Timeline windUp = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(dart.translateYProperty(), dart.getTranslateY())),
                new KeyFrame(WIND_UP, new KeyValue(dart.translateYProperty(), WIND_UP_PULL_PX,
                        Interpolator.SPLINE(0.3, 0, 0.2, 1))));
        windUp.setOnFinished(event -> {
            dart.setTranslateY(0);
            state = DartState.FLYING;
            updateStatus();
            setResultText("목적지를 향해 날아가는 중", "어디에 꽂힐까요?");
            startFlight();
        });
        play(windUp);
    }

    private void startFlight() {
        long startedAt = System.nanoTime();
        Timeline flight = new Timeline();
        flight.getKeyFrames().add(new KeyFrame(FRAME, event -> {
            double progress = Math.min(1.0, (double) (System.nanoTime() - startedAt) / FLIGHT_NANOS);
            double spin = FLIGHT_SPIN_DEGREES * progress;
            dart.render(currentPath().at(progress), spin, 0);
            if (progress >= 1.0) {
                flight.stop();
                landedSpin = spin;
                beginImpact();
            }
        }));
        flight.setCycleCount(Animation.INDEFINITE);
        play(flight);
    }

    /** 꽂힌 다트가 감쇠 진동하며 떨리는 동안 지도에 물결과 흔들림을 준다. */
    private void beginImpact() {
        state = DartState.IMPACT;
        updateStatus();
        long startedAt = System.nanoTime();
        double wobbleNanos = WOBBLE.toMillis() * NANOS_PER_MILLI;
        Timeline wobble = new Timeline();
        wobble.getKeyFrames().add(new KeyFrame(FRAME, event -> {
            double progress = Math.min(1.0, (System.nanoTime() - startedAt) / wobbleNanos);
            double offset = WOBBLE_PX * Math.exp(-WOBBLE_DECAY * progress)
                    * Math.sin(2 * Math.PI * WOBBLE_CYCLES * progress) * (1.0 - progress);
            dart.render(currentPath().at(1), landedSpin, offset);
            if (progress >= 1.0) {
                wobble.stop();
                mapView.highlight(selectedRegion);
                revealResult();
            }
        }));
        wobble.setCycleCount(Animation.INDEFINITE);
        mapView.impactAnimation(mapView.targetFor(selectedRegion)).play();
        play(wobble);
    }

    private void revealResult() {
        state = DartState.RESULT;
        updateStatus();
        setResultText("오늘의 여행지는 " + selectedRegion.getName() + "!",
                "여행 스타일과 장소 유형을 골라 추천을 살펴보세요.");
        fadeUp(resultTitle, Duration.ZERO);
        fadeUp(resultSubtitle, CARD_STAGGER);
        throwButton.setDisable(false);
        throwButton.setText("다시 던지기");
        showRecommendations();
    }

    private void showRecommendations() {
        ComboBox<RecommendationManager.Category> categoryPicker = new ComboBox<>();
        categoryPicker.getItems().setAll(RecommendationManager.Category.values());
        categoryPicker.setValue(RecommendationManager.Category.ALL);
        ComboBox<TravelStyle> stylePicker = new ComboBox<>();
        stylePicker.getItems().setAll(TravelStyle.values());
        stylePicker.setValue(TravelStyle.RANDOM);
        HBox filters = new HBox(10, labeledField("장소 유형", categoryPicker),
                labeledField("여행 스타일", stylePicker));

        VBox cards = new VBox(10);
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
        recommendationSection.getChildren().setAll(sectionTitle, filters, scrollPane);
        fadeUp(sectionTitle, CARD_STAGGER.multiply(2));
        fadeUp(filters, CARD_STAGGER.multiply(3));
    }

    private static VBox labeledField(String text, ComboBox<?> field) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        field.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, label, field);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private void refreshRecommendationCards(VBox cards,
            RecommendationManager.Category category, TravelStyle style) {
        cards.getChildren().clear();
        List<Place> places = recommendationManager.recommend(
                selectedRegion, category, style, RECOMMENDATION_LIMIT);
        if (places.isEmpty()) {
            Label emptyState = new Label(
                    "조건에 맞는 검증된 장소 정보가 아직 없습니다.\n다른 유형이나 스타일을 골라 보세요.");
            emptyState.getStyleClass().add("empty-state");
            emptyState.setWrapText(true);
            cards.getChildren().add(emptyState);
            fadeUp(emptyState, CARD_STAGGER.multiply(FIRST_CARD_SLOT));
            return;
        }
        for (int index = 0; index < places.size(); index++) {
            Node card = createPlaceCard(places.get(index));
            cards.getChildren().add(card);
            fadeUp(card, CARD_STAGGER.multiply(FIRST_CARD_SLOT + index));
        }
    }

    private Node createPlaceCard(Place place) {
        Label placeName = new Label(place.getName());
        placeName.getStyleClass().add("place-title");
        Label info = new Label(place.getRecommendationInfo());
        info.getStyleClass().add("place-meta");
        Label description = new Label(place.getDescription());
        Label address = new Label(place.getAddress());
        address.getStyleClass().add("place-address");
        VBox card = new VBox(6, placeName, info, description, address);
        card.getStyleClass().add("place-card");
        addHoverLift(card);
        return card;
    }

    private void showRecommendationPlaceholder() {
        Label hint = new Label("다트가 꽂히면 그 지역의 관광지·맛집·카페·놀거리를 여기에서 보여 드려요.");
        hint.getStyleClass().add("placeholder-text");
        hint.setWrapText(true);
        VBox placeholder = new VBox(hint);
        placeholder.getStyleClass().add("placeholder-card");
        recommendationSection.getChildren().setAll(placeholder);
    }

    /** 대기 중 손에 쥔 다트가 숨 쉬듯 살짝 오르내린다. */
    private Timeline createIdleBob() {
        Timeline bob = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(dart.translateYProperty(), 0)),
                new KeyFrame(IDLE_BOB, new KeyValue(dart.translateYProperty(), IDLE_BOB_PX,
                        Interpolator.EASE_BOTH)));
        bob.setAutoReverse(true);
        bob.setCycleCount(Animation.INDEFINITE);
        return bob;
    }

    private void redrawDart() {
        if (mapView.getWidth() <= 0 || mapView.getHeight() <= 0) {
            return;
        }
        if (state == DartState.IDLE || state == DartState.PREPARING) {
            renderHeldDart();
        } else if (state == DartState.RESULT && selectedRegion != null) {
            dart.render(currentPath().at(1), landedSpin, 0);
        }
    }

    /** 손에 쥔 다트. 대기 중에는 지도 중앙을, 조준 중에는 목적지를 겨눈다. */
    private void renderHeldDart() {
        Point aim = selectedRegion == null ? mapView.viewCenter() : mapView.targetFor(selectedRegion);
        DartFlightPath held = new DartFlightPath(mapView.launchPoint(), aim,
                mapView.viewCenter(), mapView.focalLength());
        dart.render(held.at(0), 0, 0);
    }

    private DartFlightPath currentPath() {
        return new DartFlightPath(mapView.launchPoint(), mapView.targetFor(selectedRegion),
                mapView.viewCenter(), mapView.focalLength());
    }

    private void updateStatus() {
        statusChip.setText(switch (state) {
            case IDLE -> "READY";
            case PREPARING -> "AIMING";
            case FLYING -> "IN FLIGHT";
            case IMPACT, RESULT -> "BULLSEYE";
        });
        statusChip.getStyleClass().removeAll("status-active", "status-hit");
        if (state == DartState.PREPARING || state == DartState.FLYING) {
            statusChip.getStyleClass().add("status-active");
        } else if (state == DartState.IMPACT || state == DartState.RESULT) {
            statusChip.getStyleClass().add("status-hit");
        }
    }

    private void setResultText(String title, String subtitle) {
        resultTitle.setText(title);
        resultSubtitle.setText(subtitle);
    }

    /** 웹의 fade-in-up 패턴: 아래에서 살짝 올라오며 나타난다. */
    private static void fadeUp(Node node, Duration delay) {
        node.setOpacity(0);
        node.setTranslateY(REVEAL_SHIFT_PX);
        Timeline reveal = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(node.opacityProperty(), 0),
                        new KeyValue(node.translateYProperty(), REVEAL_SHIFT_PX)),
                new KeyFrame(REVEAL,
                        new KeyValue(node.opacityProperty(), 1, EASE_OUT_EXPO),
                        new KeyValue(node.translateYProperty(), 0, EASE_OUT_EXPO)));
        reveal.setDelay(delay);
        reveal.play();
    }

    /** 웹의 hover lift 패턴: 마우스를 올리면 살짝 커진다. */
    private static void addHoverLift(Node node) {
        ScaleTransition lift = new ScaleTransition(HOVER, node);
        lift.setInterpolator(Interpolator.EASE_OUT);
        node.hoverProperty().addListener((observable, wasHovered, hovered) -> {
            lift.stop();
            double scale = hovered && !node.isDisabled() ? HOVER_SCALE : 1.0;
            lift.setToX(scale);
            lift.setToY(scale);
            lift.playFromStart();
        });
    }

    private void play(Animation animation) {
        activeAnimation = animation;
        animation.play();
    }

    private void stopAnimations() {
        idleBob.stop();
        dart.setTranslateY(0);
        if (activeAnimation != null) {
            activeAnimation.stop();
        }
    }
}
