package com.dartrip.component;

import com.dartrip.model.CourseDuration;
import com.dartrip.model.CourseStop;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.model.TravelCourse;
import com.dartrip.model.TravelPreference;
import com.dartrip.model.TravelStyle;
import com.dartrip.service.TravelCourseManager;
import com.dartrip.util.CourseTextFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * 선택된 지역의 여행 코스를 기간·스타일 조건으로 만들어 시간대별 타임라인으로 보여 준다.
 * 같은 조건에서 다시 누르면 이전 코스와 겹치지 않는 대체 코스를 만든다.
 */
public final class CoursePanel extends VBox {
    private static final double SPACING = 12;
    private static final double MARKER_COLUMN_WIDTH = 26;
    private static final double NOTE_TOP_GAP = 14;
    /** 코스 생성은 예산·인원을 사용하지 않으므로 화면에서 묻지 않고 기본값을 넘긴다. */
    private static final TravelPreference.BudgetLevel DEFAULT_BUDGET = TravelPreference.BudgetLevel.MODERATE;
    private static final TravelPreference.PartySize DEFAULT_PARTY = TravelPreference.PartySize.TWO;
    private static final String CREATE_TEXT = "코스 만들기";
    private static final String ALTERNATIVE_TEXT = "다른 코스 보기";
    private static final String COPY_TEXT = "코스 복사";
    private static final String COPIED_TEXT = "복사했어요 ✓";
    private static final javafx.util.Duration COPIED_FEEDBACK = javafx.util.Duration.millis(1600);

    private final TravelCourseManager courseManager;
    private final ComboBox<CourseDuration> durationPicker = new ComboBox<>();
    private final ComboBox<TravelStyle> stylePicker = new ComboBox<>();
    private final Button generateButton = new Button(CREATE_TEXT);
    private final Button copyButton = new Button(COPY_TEXT);
    private final PauseTransition copiedReset = new PauseTransition(COPIED_FEEDBACK);
    private final Consumer<Place> onOpenPlace;
    private final PlacePinBoard pinBoard;
    private final VBox timeline = new VBox(0);
    private final Label note = new Label();
    private Region region;
    private TravelCourse currentCourse;

    /** @param onOpenPlace 타임라인의 장소 카드를 눌렀을 때 실행할 동작 */
    /** @param pinBoard 코스를 번호 핀과 경로선으로 그릴 지도 */
    public CoursePanel(TravelCourseManager courseManager, Consumer<Place> onOpenPlace, PlacePinBoard pinBoard) {
        super(SPACING);
        this.courseManager = Objects.requireNonNull(courseManager, "courseManager");
        this.onOpenPlace = Objects.requireNonNull(onOpenPlace, "onOpenPlace");
        this.pinBoard = Objects.requireNonNull(pinBoard, "pinBoard");
        durationPicker.getItems().setAll(CourseDuration.values());
        durationPicker.setValue(CourseDuration.DAY_TRIP);
        stylePicker.getItems().setAll(TravelStyle.values());
        stylePicker.setValue(TravelStyle.RANDOM);
        durationPicker.valueProperty().addListener((observable, oldValue, newValue) -> resetCourse());
        stylePicker.valueProperty().addListener((observable, oldValue, newValue) -> resetCourse());

        HBox filters = new HBox(10, labeledField("여행 기간", durationPicker),
                labeledField("여행 스타일", stylePicker));
        generateButton.getStyleClass().add("course-button");
        generateButton.setMaxWidth(Double.MAX_VALUE);
        generateButton.setOnAction(event -> generateCourse());
        PlaceCardFactory.addHoverLift(generateButton);
        copyButton.getStyleClass().add("course-copy-button");
        copyButton.setMinWidth(USE_PREF_SIZE);
        copyButton.setDisable(true);
        copyButton.setOnAction(event -> copyCourse());
        copiedReset.setOnFinished(event -> copyButton.setText(COPY_TEXT));
        HBox.setHgrow(generateButton, Priority.ALWAYS);
        HBox actions = new HBox(8, generateButton, copyButton);

        timeline.getStyleClass().add("course-timeline");
        ScrollPane scrollPane = new ScrollPane(timeline);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("recommendation-scroll");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        note.getStyleClass().add("course-note");
        note.setWrapText(true);
        note.setMinHeight(USE_PREF_SIZE);
        VBox.setMargin(note, new Insets(NOTE_TOP_GAP, 0, 0, 0));
        getChildren().setAll(filters, actions, scrollPane);
    }

    /** 새 지역이 정해지면 조건은 유지한 채 첫 코스를 바로 만든다. */
    public void showRegion(Region selectedRegion) {
        region = Objects.requireNonNull(selectedRegion, "selectedRegion");
        currentCourse = null;
        generateCourse();
    }

    private void resetCourse() {
        if (region != null) {
            currentCourse = null;
            generateCourse();
        }
    }

    private void generateCourse() {
        if (region == null) {
            return;
        }
        TravelPreference preference = new TravelPreference(stylePicker.getValue(),
                durationPicker.getValue(), DEFAULT_BUDGET, DEFAULT_PARTY);
        currentCourse = currentCourse == null
                ? courseManager.generate(region, preference)
                : courseManager.generateAlternative(region, preference, currentCourse);
        renderCourse(currentCourse);
        generateButton.setText(currentCourse.courseStops().isEmpty() ? CREATE_TEXT : ALTERNATIVE_TEXT);
        copyButton.setDisable(currentCourse.courseStops().isEmpty());
        copiedReset.stop();
        copyButton.setText(COPY_TEXT);
    }

    /** 현재 코스를 텍스트로 클립보드에 넣고 잠시 "복사했어요"를 보여 준다. */
    private void copyCourse() {
        if (currentCourse == null || currentCourse.courseStops().isEmpty()) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(CourseTextFormatter.format(currentCourse));
        Clipboard.getSystemClipboard().setContent(content);
        copyButton.setText(COPIED_TEXT);
        copiedReset.playFromStart();
    }

    private void renderCourse(TravelCourse course) {
        List<CourseStop> stops = course.courseStops();
        timeline.getChildren().clear();
        if (stops.isEmpty()) {
            Label emptyState = new Label("이 지역에는 코스를 만들 장소 정보가 아직 없습니다.");
            emptyState.getStyleClass().add("empty-state");
            emptyState.setWrapText(true);
            timeline.getChildren().add(emptyState);
        }
        for (int index = 0; index < stops.size(); index++) {
            Node row = createStopRow(stops.get(index), index == stops.size() - 1);
            PlaceCardFactory.linkToPin(row, pinBoard, index);
            timeline.getChildren().add(row);
        }
        // 안내문은 타임라인 끝에 두어 스크롤과 함께 움직이고, 고정 영역을 차지하지 않게 한다.
        note.setText(course.description());
        timeline.getChildren().add(note);
        // 코스 탭이 화면에 있을 때만 지도에 그린다. 숨은 상태라면 탭을 열 때 showOnMap이 그린다.
        if (getScene() != null) {
            showOnMap();
        }
    }

    /** 현재 코스를 지도에 번호 핀과 경로선으로 그린다. */
    public void showOnMap() {
        if (currentCourse == null) {
            pinBoard.clearPins();
            return;
        }
        pinBoard.showPins(currentCourse.courseStops().stream().map(CourseStop::place).toList(), true);
    }

    /** 번호 원과 이어지는 세로선, 시간대 라벨, 장소 카드로 이루어진 타임라인 한 줄. */
    private Node createStopRow(CourseStop stop, boolean last) {
        Label number = new Label(String.valueOf(stop.order()));
        number.getStyleClass().add("course-number");
        VBox connector = new VBox();
        connector.getStyleClass().add("course-connector");
        connector.setVisible(!last);
        VBox.setVgrow(connector, Priority.ALWAYS);
        VBox marker = new VBox(4, number, connector);
        marker.setAlignment(Pos.TOP_CENTER);
        marker.setFillWidth(false);
        marker.setMinWidth(MARKER_COLUMN_WIDTH);
        marker.setPrefWidth(MARKER_COLUMN_WIDTH);

        Label slot = new Label(stop.timeSlot());
        slot.getStyleClass().add("course-slot");
        VBox content = new VBox(6, slot, PlaceCardFactory.createCard(stop.place(), onOpenPlace));
        content.getStyleClass().add("course-stop");
        HBox.setHgrow(content, Priority.ALWAYS);
        return new HBox(10, marker, content);
    }

    private static VBox labeledField(String text, ComboBox<?> field) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        field.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, label, field);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }
}
