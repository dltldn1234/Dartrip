package com.dartrip.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.dartrip.util.KoreaMapProjection;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class RegionRepositoryTest {
    @Test
    void regionsUseOpenStreetMapAdministrativeCenterCoordinatesProjectedIntoMapBounds() {
        Map<String, double[]> sourceCoordinates = Map.of(
                "서울", new double[]{126.9782914, 37.5666791},
                "부산", new double[]{129.0752365, 35.1799528},
                "광주", new double[]{126.8306362, 35.1558147},
                "여수", new double[]{127.6598590, 34.7546257},
                "제주", new double[]{126.5313902, 33.4998289});
        var regions = RegionRepository.defaultRegions().stream()
                .collect(Collectors.toMap(region -> region.getName(), region -> region));

        sourceCoordinates.forEach((name, coordinates) -> {
            var expected = KoreaMapProjection.toNormalized(coordinates[0], coordinates[1]);
            assertEquals(expected.x(), regions.get(name).getMapX(), 0.000000001);
            assertEquals(expected.y(), regions.get(name).getMapY(), 0.000000001);
        });
    }
}
