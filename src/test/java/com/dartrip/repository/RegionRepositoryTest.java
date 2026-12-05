package com.dartrip.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RegionRepositoryTest {
    @Test
    void providesAllNationwideAdministrativeNeighborhoodsFromBoundaryData() {
        var regions = RegionRepository.defaultRegions();
        Set<String> names = new HashSet<>(regions.stream().map(region -> region.getName()).toList());

        assertEquals(3558, regions.size());
        assertEquals(regions.size(), names.size());
        assertTrue(names.contains("서울특별시 종로구 사직동"));
        assertTrue(names.stream().anyMatch(name -> name.startsWith("부산광역시 해운대구")));
        assertTrue(names.stream().anyMatch(name -> name.startsWith("제주특별자치도")));
        regions.forEach(region -> {
            assertTrue(region.getMapX() >= 0 && region.getMapX() <= 1);
            assertTrue(region.getMapY() >= 0 && region.getMapY() <= 1);
        });
    }
}
