package com.dartrip.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dartrip.model.ActivitySpot;
import com.dartrip.model.Cafe;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.model.Restaurant;
import com.dartrip.model.TouristSpot;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlaceRepositoryTest {
    @Test
    void loadsVerifiedNationwidePlacesIntoTheirAdministrativeRegions() {
        List<Region> regions = RegionRepository.defaultRegions().stream()
                .map(region -> new Region(region.getName(), region.getCode(),
                        region.getMapX(), region.getMapY()))
                .toList();

        int loadedCount = PlaceRepository.populate(regions);
        List<Place> places = regions.stream()
                .flatMap(region -> PlaceRepository.findByRegion(region).stream())
                .toList();

        assertTrue(loadedCount > 0);
        assertEquals(loadedCount, places.size());
        assertTrue(places.stream().anyMatch(place -> place instanceof TouristSpot));
        assertTrue(places.stream().anyMatch(place -> place instanceof Restaurant));
        assertTrue(places.stream().anyMatch(place -> place instanceof Cafe));
        assertTrue(places.stream().anyMatch(place -> place instanceof ActivitySpot));
        assertTrue(places.stream().anyMatch(place -> place.getName().equals("노들섬")));
    }
}
