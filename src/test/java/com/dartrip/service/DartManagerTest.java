package com.dartrip.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dartrip.model.Region;
import com.dartrip.repository.RegionRepository;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DartManagerTest {
    @Test
    void choosesOnlyAvailableRegionsAndAvoidsConsecutiveDuplicates() {
        List<Region> regions = RegionRepository.defaultRegions();
        DartManager manager = new DartManager(regions, new Random(7));
        Region previous = null;

        for (int attempt = 0; attempt < 100; attempt++) {
            Region selected = manager.selectRegion();
            assertTrue(regions.contains(selected));
            if (previous != null) {
                assertNotEquals(previous, selected);
            }
            previous = selected;
        }
    }

    @Test
    void rejectsEmptyRegionList() {
        assertThrows(IllegalArgumentException.class,
                () -> new DartManager(List.of(), new Random(1)));
    }

    @Test
    void permitsRepeatedSelectionWhenOnlyOneRegionExists() {
        Region onlyRegion = new Region("서울", 0.5, 0.5);
        DartManager manager = new DartManager(List.of(onlyRegion), new Random(1));

        assertEquals(onlyRegion, manager.selectRegion());
        assertEquals(onlyRegion, manager.selectRegion());
    }

    @Test
    void usesNationwideAdministrativeRegionsAsInitialDartChoices() {
        List<Region> regions = RegionRepository.defaultRegions();

        assertEquals(3558, regions.size());
        assertTrue(regions.stream().anyMatch(region -> region.getCode().equals("1111053000")));
        assertTrue(regions.stream().anyMatch(region -> region.getName().startsWith("제주특별자치도")));
    }
}
