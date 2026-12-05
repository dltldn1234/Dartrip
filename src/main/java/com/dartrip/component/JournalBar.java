package com.dartrip.component;

import com.dartrip.model.Region;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

/** 지도 위에 떠 있는 찜(★)·최근 지역 칩 줄. 칩을 누르면 그 지역을 다시 연다. */
public final class JournalBar extends HBox {
    private static final double SPACING = 6;
    /** 지도를 가리지 않도록 한 줄에 보여 줄 최대 칩 수. */
    private static final int MAX_CHIPS = 7;
    private static final String FAVORITE_MARK = "★ ";

    private final Consumer<Region> onSelect;

    public JournalBar(Consumer<Region> onSelect) {
        super(SPACING);
        this.onSelect = Objects.requireNonNull(onSelect, "onSelect");
        getStyleClass().add("journal-bar");
        setAlignment(Pos.CENTER_LEFT);
        setPickOnBounds(false);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        show(List.of(), List.of());
    }

    /** 찜한 지역을 먼저, 이어서 찜하지 않은 최근 지역을 보여 준다. 둘 다 없으면 숨긴다. */
    public void show(List<Region> favorites, List<Region> recent) {
        Set<Region> ordered = new LinkedHashSet<>(favorites);
        ordered.addAll(recent);
        getChildren().clear();
        if (!ordered.isEmpty()) {
            Label title = new Label("내 여행지");
            title.getStyleClass().add("journal-title");
            getChildren().add(title);
        }
        Set<Region> favoriteSet = Set.copyOf(favorites);
        ordered.stream().limit(MAX_CHIPS)
                .forEach(region -> getChildren().add(createChip(region, favoriteSet.contains(region))));
        setVisible(!ordered.isEmpty());
        setManaged(!ordered.isEmpty());
    }

    private Button createChip(Region region, boolean favorite) {
        Button chip = new Button((favorite ? FAVORITE_MARK : "") + region.getLocalName());
        chip.getStyleClass().add("journal-chip");
        if (favorite) {
            chip.getStyleClass().add("journal-chip-favorite");
        }
        chip.setTooltip(new Tooltip(region.getName()));
        chip.setFocusTraversable(false);
        chip.setOnAction(event -> onSelect.accept(region));
        return chip;
    }
}
