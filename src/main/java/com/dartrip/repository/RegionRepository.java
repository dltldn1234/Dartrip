package com.dartrip.repository;

import com.dartrip.model.Region;
import com.dartrip.util.KoreaMapProjection;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.util.List;

/** 기본 여행 가능 지역 데이터 제공자. 지역 좌표는 OSM 행정 중심 좌표를 사용한다. */
public final class RegionRepository {
    private RegionRepository() {
    }

    public static List<Region> defaultRegions() {
        return List.of(
                region("서울", 126.9782914, 37.5666791),
                region("부산", 129.0752365, 35.1799528),
                region("광주", 126.8306362, 35.1558147),
                region("여수", 127.6598590, 34.7546257),
                region("제주", 126.5313902, 33.4998289));
    }

    private static Region region(String name, double longitude, double latitude) {
        Point normalized = KoreaMapProjection.toNormalized(longitude, latitude);
        return new Region(name, normalized.x(), normalized.y());
    }
}
