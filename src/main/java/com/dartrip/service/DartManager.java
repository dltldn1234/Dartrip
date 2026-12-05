package com.dartrip.service;

import com.dartrip.model.Region;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/** JavaFX에 의존하지 않는 여행 지역 추첨 서비스. */
public final class DartManager {
    private final List<Region> regions;
    private final RandomGenerator random;
    private Region previousRegion;

    public DartManager(List<Region> regions) {
        this(regions, RandomGenerator.getDefault());
    }

    public DartManager(List<Region> regions, RandomGenerator random) {
        Objects.requireNonNull(regions, "regions");
        if (regions.isEmpty()) {
            throw new IllegalArgumentException("여행 가능 지역이 하나 이상 필요합니다.");
        }
        this.regions = List.copyOf(regions);
        if (this.regions.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("지역 목록에 null을 포함할 수 없습니다.");
        }
        this.random = Objects.requireNonNull(random, "random");
    }

    public Region selectRegion() {
        if (regions.size() == 1) {
            previousRegion = regions.getFirst();
            return previousRegion;
        }
        int selectedIndex = random.nextInt(regions.size() - 1);
        int previousIndex = previousRegion == null ? -1 : regions.indexOf(previousRegion);
        if (previousIndex >= 0 && selectedIndex >= previousIndex) {
            selectedIndex++;
        }
        Region selected = regions.get(selectedIndex);
        previousRegion = selected;
        return selected;
    }
}
