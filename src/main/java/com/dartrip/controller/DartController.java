package com.dartrip.controller;

import com.dartrip.component.CoursePanel;
import com.dartrip.component.JournalBar;
import com.dartrip.component.MapView;
import com.dartrip.component.PlaceCardFactory;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.model.TravelStyle;
import com.dartrip.repository.FileJournalStore;
import com.dartrip.repository.PlaceRepository;
import com.dartrip.repository.RegionRepository;
import com.dartrip.service.DartManager;
import com.dartrip.service.RecommendationManager;
import com.dartrip.service.TravelCourseManager;
import com.dartrip.service.TripJournal;
import com.dartrip.util.DartFlightPath;
import com.dartrip.util.MapSearchLink;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Owns dart interaction, lifecycle state, and presentation. */
public final class DartController extends BorderPane {
    private static final long FLIGHT_NANOS = 760_000_000L;
    private static final double FLIGHT_SPIN_DEGREES = 720;
    private static final Duration FRAME = Duration.millis(16);
    private static final Duration WOBBLE = Duration.millis(520);
    private static final double WOBBLE_RADIANS = 0.16;
    private static final double WOBBLE_CYCLES = 4.5;
    private static final double WOBBLE_DECAY = 4.0;
    private static final double NANOS_PER_MILLI = 1_000_000;
    private static final Duration DART_HANDOFF = Duration.millis(220);
    private static final Duration REVEAL = Duration.millis(420);
    private static final double REVEAL_SHIFT_PX = 12;
    private static final Interpolator EASE_OUT_EXPO = Interpolator.SPLINE(0.2, 0.8, 0.2, 1);
    private static final Duration CARD_STAGGER = Duration.millis(70);
    private static final int FIRST_CARD_SLOT = 4;
    private static final double SIDE_PANEL_WIDTH = 380;
    private static final int RECOMMENDATION_LIMIT = 30;
    private static final String EMPTY_COUNT = "";
    private static final String HIT_CARD_STYLE = "result-card-hit";
    private static final String FAVORITE_ON_STYLE = "favorite-on";
    private static final double JOURNAL_BAR_INSET = 14;
    private static final DateTimeFormatter TRIP_DATE_FORMAT = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN);
    private static final Duration TITLE_POP = Duration.millis(460);
    private static final double TITLE_POP_FROM = 0.82;
    /** ease-out-back 곡선의 넘침 정도(표준값). */
    private static final double OVERSHOOT_AMOUNT = 1.70158;
    /** 살짝 넘쳤다가 제자리로 오는 ease-out-back 곡선. SPLINE은 0~1 밖 제어점을 받지 않아 직접 계산한다. */
    private static final Interpolator OVERSHOOT = new Interpolator() {
        @Override
        protected double curve(double t) {
            double shifted = t - 1;
            return 1 + (OVERSHOOT_AMOUNT + 1) * shifted * shifted * shifted
                    + OVERSHOOT_AMOUNT * shifted * shifted;
        }
    };
    private static final List<String> GUIDE_STEPS = List.of(
            "다트 던지기를 누르면 지도를 향해 다트가 날아가요.",
            "다트가 꽂힌 읍·면·동이 오늘의 여행지예요.",
            "여행 스타일과 장소 유형을 골라 가볼 곳을 추천받아요.");

    private final DartManager dartManager;
    private final RecommendationManager recommendationManager;
    private final MapView mapView = new MapView();
    private final DartView dart = new DartView();
    private final Button throwButton = new Button("지도 준비 중...");
    private final Label statusChip = new Label();
    private final Label tripDate = new Label();
    private final VBox resultCard = new VBox(10);
    private final Label resultEyebrow = new Label();
    private final Label resultTitle = new Label("오늘의 여행지를 정해볼까요?");
    private final Label resultSubtitle =
            new Label("지도를 마주 보고 다트를 던져 보세요. 꽂히는 곳이 오늘의 여행지예요.");
    private final VBox recommendationSection = new VBox(14);
    private final CoursePanel coursePanel;
    private final String datasetSummary;
    private final Consumer<String> linkOpener;
    private final TripJournal journal;
    private final Map<String, Region> regionsByCode = new HashMap<>();
    private final JournalBar journalBar = new JournalBar(this::reopenRegion);
    private final Button favoriteButton = new Button();
    /** 추천 장소 탭에 지금 보이는 장소. 탭을 다시 열 때 지도 핀을 되살리는 데 쓴다. */
    private List<Place> shownPlaces = List.of();
    private boolean courseTabActive;
    private DartState state = DartState.IDLE;
    private Region selectedRegion;
    private double landedSpin;
    private Animation activeAnimation;

    /** @param linkOpener 외부 링크(지도 검색 등)를 기본 브라우저로 여는 동작 */
    public DartController(Consumer<String> linkOpener) {
        this(RegionRepository.defaultRegions(), linkOpener, new TripJournal(FileJournalStore.inUserHome()));
    }

    /** @param journal 최근·찜 기록. 테스트·검증에서는 임시 저장소를 넘긴다. */
    public DartController(List<Region> regions, Consumer<String> linkOpener, TripJournal journal) {
        this.linkOpener = Objects.requireNonNull(linkOpener, "linkOpener");
        this.journal = Objects.requireNonNull(journal, "journal");
        regions.forEach(region -> regionsByCode.put(region.getCode(), region));
        PlaceRepository.populate(regions);
        datasetSummary = summarizeDataset(regions);
        dartManager = new DartManager(regions);
        recommendationManager = new RecommendationManager(regions);
        coursePanel = new CoursePanel(new TravelCourseManager(recommendationManager), this::openPlace, mapView);
        buildLayout();
        throwButton.setOnAction(event -> throwDart());
        throwButton.setDisable(true);
        mapView.setOnMapReady(() -> {
            throwButton.setDisable(false);
            throwButton.setText("다트 던지기");
        });
        updateStatus();
    }

    private void buildLayout() {
        Label brand = new Label("DARTRIP");
        brand.getStyleClass().add("brand-label");
        Label tagline = new Label("찍히는 곳이 오늘의 여행지");
        tagline.getStyleClass().add("eyebrow-label");
        Pane headerSpacer = new Pane();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        Label datasetChip = new Label(datasetSummary);
        datasetChip.getStyleClass().add("dataset-chip");
        HBox header = new HBox(14, brand, tagline, headerSpacer, datasetChip);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 28, 14, 28));
        setTop(header);

        mapView.setMinSize(320, 300);
        mapView.setPrefSize(820, 620);
        StackPane.setAlignment(journalBar, Pos.BOTTOM_LEFT);
        StackPane.setMargin(journalBar, new Insets(0, 0, JOURNAL_BAR_INSET, JOURNAL_BAR_INSET));
        StackPane mapStack = new StackPane(mapView, journalBar);
        BorderPane.setMargin(mapStack, new Insets(0, 12, 24, 24));
        setCenter(mapStack);
        refreshJournal();

        statusChip.getStyleClass().add("status-chip");
        resultEyebrow.getStyleClass().add("result-eyebrow");
        resultEyebrow.setWrapText(true);
        showEyebrow("");
        resultTitle.getStyleClass().add("result-title");
        resultTitle.setWrapText(true);
        resultTitle.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        resultSubtitle.getStyleClass().add("result-subtitle");
        resultSubtitle.setWrapText(true);
        resultSubtitle.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        throwButton.getStyleClass().add("throw-button");
        throwButton.setMaxWidth(Double.MAX_VALUE);
        throwButton.setDefaultButton(true);
        PlaceCardFactory.addHoverLift(throwButton);
        tripDate.getStyleClass().add("trip-date");
        showTripDate(false);
        Pane statusSpacer = new Pane();
        HBox.setHgrow(statusSpacer, Priority.ALWAYS);
        HBox statusRow = new HBox(8, statusChip, statusSpacer, tripDate);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        favoriteButton.getStyleClass().add("favorite-button");
        favoriteButton.setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        favoriteButton.setOnAction(event -> toggleFavorite());
        showFavoriteButton(false);
        HBox.setHgrow(resultTitle, Priority.ALWAYS);
        resultTitle.setMaxWidth(Double.MAX_VALUE);
        HBox titleRow = new HBox(10, resultTitle, favoriteButton);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        resultCard.getChildren().setAll(statusRow, resultEyebrow, titleRow, resultSubtitle, throwButton);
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
        resultCard.getStyleClass().remove(HIT_CARD_STYLE);
        showTripDate(false);
        showFavoriteButton(false);
        throwButton.setDisable(true);
        throwButton.setText("던지는 중...");
        showEyebrow("");
        setResultText("조준하는 중...", "숨을 고르고, 지도를 향해 던집니다.");
        showRecommendationPlaceholder();

        try {
            selectedRegion = dartManager.selectRegion();
            state = DartState.PREPARING;
            updateStatus();
            // 확대된 지도가 전국 보기로 돌아온 뒤에 목표 좌표를 계산해야 정확히 꽂힌다.
            PauseTransition waitForMap = new PauseTransition(mapView.resetMap());
            waitForMap.setOnFinished(event -> launchDart());
            play(waitForMap);
        } catch (RuntimeException exception) {
            recoverFromFailure();
        }
    }

    private void recoverFromFailure() {
        stopAnimations();
        selectedRegion = null;
        state = DartState.IDLE;
        updateStatus();
        mapView.clearDart();
        throwButton.setDisable(false);
        throwButton.setText("다트 던지기");
        showEyebrow("");
        setResultText("다시 시도해 주세요", "목적지를 준비하지 못했습니다.");
    }

    /** 다트는 대기 중에는 보이지 않고, 던지는 순간 지도 위에 나타나 날아간다. */
    private void launchDart() {
        state = DartState.FLYING;
        updateStatus();
        setResultText("목적지를 향해 날아가는 중", "어디에 꽂힐까요?");
        try {
            DartFlightPath path = currentPath();
            dart.setOpacity(1);
            dart.render(path.at(0), 0, 0);
            mapView.setDart(dart);
            startFlight(path);
        } catch (RuntimeException exception) {
            recoverFromFailure();
        }
    }

    private void startFlight(DartFlightPath path) {
        long startedAt = System.nanoTime();
        Timeline flight = new Timeline();
        flight.getKeyFrames().add(new KeyFrame(FRAME, event -> {
            double progress = Math.min(1.0, (double) (System.nanoTime() - startedAt) / FLIGHT_NANOS);
            double spin = FLIGHT_SPIN_DEGREES * progress;
            dart.render(path.at(progress), spin, 0);
            if (progress >= 1.0) {
                flight.stop();
                landedSpin = spin;
                beginImpact(path.at(1));
            }
        }));
        flight.setCycleCount(Animation.INDEFINITE);
        play(flight);
    }

    /** 꽂힌 다트가 감쇠 진동하며 떨리는 동안 지도에 물결과 흔들림을 준다. */
    private void beginImpact(DartFlightPath.Pose landed) {
        state = DartState.IMPACT;
        updateStatus();
        setResultText("꽂혔어요!", "어디인지 확인하는 중...");
        long startedAt = System.nanoTime();
        double wobbleNanos = WOBBLE.toMillis() * NANOS_PER_MILLI;
        Timeline wobble = new Timeline();
        wobble.getKeyFrames().add(new KeyFrame(FRAME, event -> {
            double progress = Math.min(1.0, (System.nanoTime() - startedAt) / wobbleNanos);
            double angle = WOBBLE_RADIANS * Math.exp(-WOBBLE_DECAY * progress)
                    * Math.sin(2 * Math.PI * WOBBLE_CYCLES * progress) * (1.0 - progress);
            dart.render(landed, landedSpin, angle);
            if (progress >= 1.0) {
                wobble.stop();
                handOffToMap();
            }
        }));
        wobble.setCycleCount(Animation.INDEFINITE);
        mapView.impactAnimation(landed.tip()).play();
        mapView.celebrate(landed.tip());
        play(wobble);
    }

    /** JavaFX 다트를 지우고 같은 자리의 웹 지도 마커로 넘긴 뒤 해당 지역으로 확대한다. */
    private void handOffToMap() {
        try {
            mapView.highlight(selectedRegion);
        } catch (RuntimeException exception) {
            recoverFromFailure();
            return;
        }
        FadeTransition fade = new FadeTransition(DART_HANDOFF, dart);
        fade.setToValue(0);
        fade.setOnFinished(event -> {
            mapView.clearDart();
            revealResult(false);
        });
        play(fade);
    }

    /** @param revisit 다트 없이 내 여행지 칩으로 다시 연 경우 */
    private void revealResult(boolean revisit) {
        state = DartState.RESULT;
        updateStatus();
        if (revisit) {
            statusChip.setText("다시 보기");
        }
        showEyebrow(selectedRegion.getParentName());
        tripDate.setText(revisit ? "내 여행지" : LocalDate.now().format(TRIP_DATE_FORMAT) + "의 여행지");
        showTripDate(true);
        if (!resultCard.getStyleClass().contains(HIT_CARD_STYLE)) {
            resultCard.getStyleClass().add(HIT_CARD_STYLE);
        }
        // 아래 탭과 선택 상자가 다음 행동을 보여 주므로 부제는 비워 목록 공간을 넓힌다.
        setResultText(revisit ? selectedRegion.getLocalName()
                : selectedRegion.getLocalName() + "에 꽂혔어요!", "");
        fadeUp(resultEyebrow, Duration.ZERO);
        fadeUp(resultTitle, Duration.ZERO);
        popIn(resultTitle);
        fadeUp(tripDate, CARD_STAGGER);
        throwButton.setDisable(false);
        throwButton.setText("다시 던지기");
        journal.recordVisit(selectedRegion.getCode());
        refreshJournal();
        updateFavoriteButton();
        showFavoriteButton(true);
        showRecommendations();
    }

    /** 기록 칩을 누르면 다트 없이 그 지역으로 바로 이동해 결과를 다시 보여 준다. */
    private void reopenRegion(Region region) {
        if (state != DartState.IDLE && state != DartState.RESULT) {
            return;
        }
        stopAnimations();
        mapView.clearDart();
        selectedRegion = region;
        try {
            mapView.highlight(region);
        } catch (RuntimeException exception) {
            recoverFromFailure();
            return;
        }
        revealResult(true);
    }

    private void toggleFavorite() {
        if (selectedRegion == null) {
            return;
        }
        journal.toggleFavorite(selectedRegion.getCode());
        updateFavoriteButton();
        popIn(favoriteButton);
        refreshJournal();
    }

    private void updateFavoriteButton() {
        boolean favorite = selectedRegion != null && journal.isFavorite(selectedRegion.getCode());
        favoriteButton.setText(favorite ? "★" : "☆");
        favoriteButton.setTooltip(new Tooltip(favorite ? "찜 해제" : "찜하기"));
        favoriteButton.getStyleClass().remove(FAVORITE_ON_STYLE);
        if (favorite) {
            favoriteButton.getStyleClass().add(FAVORITE_ON_STYLE);
        }
    }

    private void showFavoriteButton(boolean visible) {
        favoriteButton.setVisible(visible);
        favoriteButton.setManaged(visible);
    }

    /** 저장된 코드 중 현재 데이터에 있는 지역만 칩으로 보여 준다. */
    private void refreshJournal() {
        journalBar.show(toRegions(journal.favoriteCodes()), toRegions(journal.recentCodes()));
    }

    private List<Region> toRegions(List<String> codes) {
        return codes.stream().map(regionsByCode::get).filter(Objects::nonNull).toList();
    }

    /** 결과 영역: "추천 장소"와 "여행 코스"를 전환해 보여 준다. */
    private void showRecommendations() {
        courseTabActive = false;
        Label countLabel = new Label();
        countLabel.getStyleClass().add("count-chip");
        VBox placesView = createPlacesView(countLabel);
        VBox.setVgrow(placesView, Priority.ALWAYS);
        VBox.setVgrow(coursePanel, Priority.ALWAYS);
        coursePanel.showRegion(selectedRegion);

        ToggleGroup viewToggle = new ToggleGroup();
        ToggleButton placesTab = createTab("추천 장소", viewToggle);
        ToggleButton courseTab = createTab("여행 코스", viewToggle);
        Pane headerSpacer = new Pane();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox tabs = new HBox(4, placesTab, courseTab);
        tabs.getStyleClass().add("view-tabs");
        HBox header = new HBox(8, tabs, headerSpacer, countLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(placesView);
        VBox.setVgrow(content, Priority.ALWAYS);
        viewToggle.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);
                return;
            }
            boolean showCourse = newToggle == courseTab;
            courseTabActive = showCourse;
            content.getChildren().setAll(showCourse ? coursePanel : placesView);
            if (showCourse) {
                coursePanel.showOnMap();
            } else {
                mapView.showPins(shownPlaces, false);
            }
            countLabel.setManaged(!showCourse);
            countLabel.setVisible(!showCourse && !countLabel.getText().equals(EMPTY_COUNT));
            fadeUp(content, Duration.ZERO);
        });
        placesTab.setSelected(true);

        Label dataAttribution = new Label(
                "© OpenStreetMap 기여자 · 추천 장소 데이터 ODbL 1.0 · openstreetmap.org/copyright");
        dataAttribution.getStyleClass().add("map-attribution");
        dataAttribution.setWrapText(true);
        recommendationSection.getChildren().setAll(header, content, dataAttribution);
        fadeUp(header, CARD_STAGGER.multiply(2));
        fadeUp(content, CARD_STAGGER.multiply(3));
    }

    private VBox createPlacesView(Label countLabel) {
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
        refreshRecommendationCards(cards, countLabel, categoryPicker.getValue(), stylePicker.getValue());
        categoryPicker.valueProperty().addListener((observable, oldValue, newValue) ->
                refreshRecommendationCards(cards, countLabel, newValue, stylePicker.getValue()));
        stylePicker.valueProperty().addListener((observable, oldValue, newValue) ->
                refreshRecommendationCards(cards, countLabel, categoryPicker.getValue(), newValue));

        ScrollPane scrollPane = new ScrollPane(cards);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("recommendation-scroll");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        return new VBox(14, filters, scrollPane);
    }

    private static ToggleButton createTab(String text, ToggleGroup group) {
        ToggleButton tab = new ToggleButton(text);
        tab.setToggleGroup(group);
        tab.getStyleClass().add("view-tab");
        return tab;
    }

    private static VBox labeledField(String text, ComboBox<?> field) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        field.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, label, field);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private void refreshRecommendationCards(VBox cards, Label countLabel,
            RecommendationManager.Category category, TravelStyle style) {
        cards.getChildren().clear();
        List<Place> places = recommendationManager.recommend(
                selectedRegion, category, style, RECOMMENDATION_LIMIT);
        shownPlaces = places;
        if (!courseTabActive) {
            mapView.showPins(places, false);
        }
        countLabel.setText(places.isEmpty() ? EMPTY_COUNT : places.size() + "곳");
        countLabel.setVisible(!places.isEmpty());
        if (places.isEmpty()) {
            Label emptyState = new Label(
                    "조건에 맞는 장소 정보가 아직 없습니다.\n다른 유형이나 스타일을 골라 보세요.");
            emptyState.getStyleClass().add("empty-state");
            emptyState.setWrapText(true);
            cards.getChildren().add(emptyState);
            fadeUp(emptyState, CARD_STAGGER.multiply(FIRST_CARD_SLOT));
            return;
        }
        for (int index = 0; index < places.size(); index++) {
            Node card = PlaceCardFactory.createCard(places.get(index), this::openPlace);
            PlaceCardFactory.linkToPin(card, mapView, index);
            cards.getChildren().add(card);
            fadeUp(card, CARD_STAGGER.multiply(FIRST_CARD_SLOT + index));
        }
    }

    /** 같은 이름의 장소가 많으므로 꽂힌 시·군·구 이름과 함께 카카오맵에서 검색한다. */
    private void openPlace(Place place) {
        if (selectedRegion != null) {
            linkOpener.accept(MapSearchLink.kakaoMap(selectedRegion.getParentName(), place.getName()));
        }
    }

    /** 결과가 나오기 전: 이용 방법 3단계 안내. */
    private void showRecommendationPlaceholder() {
        Label heading = new Label("이렇게 즐겨요");
        heading.getStyleClass().add("guide-heading");
        VBox placeholder = new VBox(12, heading);
        for (int index = 0; index < GUIDE_STEPS.size(); index++) {
            Label number = new Label(String.valueOf(index + 1));
            number.getStyleClass().add("guide-number");
            number.setMinSize(javafx.scene.layout.Region.USE_PREF_SIZE, javafx.scene.layout.Region.USE_PREF_SIZE);
            Label text = new Label(GUIDE_STEPS.get(index));
            text.getStyleClass().add("placeholder-text");
            text.setWrapText(true);
            HBox step = new HBox(10, number, text);
            step.setAlignment(Pos.TOP_LEFT);
            placeholder.getChildren().add(step);
        }
        placeholder.getStyleClass().add("placeholder-card");
        recommendationSection.getChildren().setAll(placeholder);
    }

    private static String summarizeDataset(List<Region> regions) {
        long placeCount = regions.stream().mapToLong(region -> region.getPlaces().size()).sum();
        NumberFormat format = NumberFormat.getIntegerInstance(Locale.KOREA);
        return "전국 " + format.format(regions.size()) + "개 읍·면·동 · 장소 "
                + format.format(placeCount) + "곳";
    }

    private void showEyebrow(String text) {
        resultEyebrow.setText(text);
        boolean visible = !text.isEmpty();
        resultEyebrow.setVisible(visible);
        resultEyebrow.setManaged(visible);
    }

    private DartFlightPath currentPath() {
        return new DartFlightPath(mapView.launchPoint(), mapView.targetFor(selectedRegion),
                mapView.viewCenter(), mapView.focalLength());
    }

    private void updateStatus() {
        statusChip.setText(switch (state) {
            case IDLE -> "준비 완료";
            case PREPARING -> "조준 중";
            case FLYING -> "비행 중";
            case IMPACT, RESULT -> "명중!";
        });
        statusChip.getStyleClass().removeAll("status-active", "status-hit");
        if (state == DartState.PREPARING || state == DartState.FLYING) {
            statusChip.getStyleClass().add("status-active");
        } else if (state == DartState.IMPACT || state == DartState.RESULT) {
            statusChip.getStyleClass().add("status-hit");
        }
    }

    /** 부제가 비어 있으면 자리를 차지하지 않도록 숨긴다. */
    private void setResultText(String title, String subtitle) {
        resultTitle.setText(title);
        resultSubtitle.setText(subtitle);
        boolean hasSubtitle = !subtitle.isEmpty();
        resultSubtitle.setVisible(hasSubtitle);
        resultSubtitle.setManaged(hasSubtitle);
    }

    private void showTripDate(boolean visible) {
        tripDate.setVisible(visible);
        tripDate.setManaged(visible);
    }

    /** 명중한 지역명이 작게 시작해 살짝 튀어나오듯 커진다. */
    private static void popIn(Node node) {
        ScaleTransition pop = new ScaleTransition(TITLE_POP, node);
        pop.setFromX(TITLE_POP_FROM);
        pop.setFromY(TITLE_POP_FROM);
        pop.setToX(1);
        pop.setToY(1);
        pop.setInterpolator(OVERSHOOT);
        pop.play();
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

    private void play(Animation animation) {
        activeAnimation = animation;
        animation.play();
    }

    private void stopAnimations() {
        if (activeAnimation != null) {
            activeAnimation.stop();
        }
    }
}
