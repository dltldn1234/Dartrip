package com.dartrip.component;

import com.dartrip.model.Place;
import com.dartrip.util.PlaceDetailFormatter;
import java.util.Map;
import java.util.Optional;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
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

    private PlaceCardFactory() {
    }

    /** 유형 배지와 한글 상세 → 이름 → (있을 때만) 설명·주소 순서의 장소 카드. */
    public static VBox createCard(Place place) {
        HBox meta = new HBox(8, createBadge(place));
        meta.setAlignment(Pos.CENTER_LEFT);
        PlaceDetailFormatter.formatDetail(place.getDetail()).ifPresent(detail -> {
            Label detailLabel = new Label(detail);
            detailLabel.getStyleClass().add("place-meta");
            meta.getChildren().add(detailLabel);
        });
        Label placeName = new Label(place.getName());
        placeName.getStyleClass().add("place-title");
        VBox card = new VBox(6, meta, placeName);
        addOptionalLine(card, PlaceDetailFormatter.meaningfulText(place.getDescription()), "place-description");
        addOptionalLine(card, PlaceDetailFormatter.meaningfulText(place.getAddress()), "place-address");
        card.getStyleClass().add("place-card");
        addHoverLift(card);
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

    private static void addOptionalLine(VBox card, Optional<String> text, String styleClass) {
        text.ifPresent(value -> {
            Label line = new Label(value);
            line.getStyleClass().add(styleClass);
            card.getChildren().add(line);
        });
    }
}
