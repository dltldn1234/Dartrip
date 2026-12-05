package com.dartrip.component;

import com.dartrip.model.Place;
import com.dartrip.util.PlaceDetailFormatter;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** 추천 목록과 코스 타임라인이 함께 쓰는 장소 카드와 유형 배지를 만든다. */
public final class PlaceCardFactory {
    private static final String DEFAULT_BADGE_STYLE = "badge-default";
    /** 장소 유형 이름별 배지 색 스타일 클래스. */
    private static final Map<String, String> BADGE_STYLES = Map.of(
            "관광지", "badge-tourist",
            "맛집", "badge-restaurant",
            "카페", "badge-cafe",
            "놀거리", "badge-activity");
    private static final Duration HOVER = Duration.millis(140);
    private static final double HOVER_SCALE = 1.03;
    private static final String OPEN_HINT = "지도에서 보기 ↗";

    private PlaceCardFactory() {
    }

    /**
     * 유형 배지와 한글 상세 → 이름 → (있을 때만) 설명·주소 순서의 장소 카드.
     * 카드를 누르거나 포커스 후 Enter를 누르면 {@code onOpen}이 호출된다.
     */
    public static VBox createCard(Place place, Consumer<Place> onOpen) {
        HBox meta = new HBox(8, createBadge(place));
        meta.setAlignment(Pos.CENTER_LEFT);
        PlaceDetailFormatter.formatDetail(place.getDetail()).ifPresent(detail -> {
            Label detailLabel = new Label(detail);
            detailLabel.getStyleClass().add("place-meta");
            meta.getChildren().add(detailLabel);
        });
        Pane metaSpacer = new Pane();
        HBox.setHgrow(metaSpacer, Priority.ALWAYS);
        Label openHint = new Label(OPEN_HINT);
        openHint.getStyleClass().add("place-open-hint");
        openHint.setMinWidth(Label.USE_PREF_SIZE);
        meta.getChildren().addAll(metaSpacer, openHint);
        Label placeName = new Label(place.getName());
        placeName.getStyleClass().add("place-title");
        VBox card = new VBox(6, meta, placeName);
        addOptionalLine(card, PlaceDetailFormatter.meaningfulText(place.getDescription()), "place-description");
        addOptionalLine(card, PlaceDetailFormatter.meaningfulText(place.getAddress()), "place-address");
        card.getStyleClass().add("place-card");
        addHoverLift(card);
        makeOpenable(card, () -> onOpen.accept(place));
        return card;
    }

    public static Label createBadge(Place place) {
        Label badge = new Label(place.getCategoryLabel());
        badge.getStyleClass().addAll("category-badge",
                BADGE_STYLES.getOrDefault(place.getCategoryLabel(), DEFAULT_BADGE_STYLE));
        return badge;
    }

    /** 웹의 hover lift 패턴: 마우스를 올리면 살짝 커진다. */
    public static void addHoverLift(Node node) {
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

    /** 카드에 마우스를 올리면 지도에서 같은 장소의 핀을 강조한다. */
    public static void linkToPin(Node card, PlacePinBoard pinBoard, int index) {
        card.hoverProperty().addListener((observable, wasHovered, hovered) ->
                pinBoard.highlightPin(index, hovered));
    }

    private static void makeOpenable(Node card, Runnable open) {
        card.setCursor(Cursor.HAND);
        card.setFocusTraversable(true);
        card.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                open.run();
            }
        });
        card.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                open.run();
                event.consume();
            }
        });
    }

    private static void addOptionalLine(VBox card, Optional<String> text, String styleClass) {
        text.ifPresent(value -> {
            Label line = new Label(value);
            line.getStyleClass().add(styleClass);
            card.getChildren().add(line);
        });
    }
}
