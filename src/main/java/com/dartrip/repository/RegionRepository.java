package com.dartrip.repository;

import com.dartrip.model.Region;
import java.util.List;

/** 기본 여행 가능 지역 데이터 제공자. */
public final class RegionRepository {
    private RegionRepository() {
    }

    public static List<Region> defaultRegions() {
        return List.of(
                new Region("서울", 0.48, 0.18),
                new Region("부산", 0.78, 0.78),
                new Region("광주", 0.42, 0.65),
                new Region("여수", 0.55, 0.82),
                new Region("제주", 0.25, 0.96));
    }
}
