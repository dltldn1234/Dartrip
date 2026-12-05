package com.dartrip.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dartrip.model.ActivitySpot;
import com.dartrip.model.Cafe;
import com.dartrip.model.GeoPoint;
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
        assertTrue(places.stream().allMatch(place -> place.getLocation().isPresent()),
                "현재 데이터의 모든 장소에는 지도 좌표가 있어야 한다.");
    }

    @Test
    void readsCoordinatesFromLocatedRowsAndAllowsRowsWithoutThem() {
        Place located = PlaceRepository.createPlace(new String[] {
                "1111053000", "CAFE", "테스트 카페", "주소", "설명", "coffee", "OSM", "37.57565", "126.97689"}, 2);
        Place blank = PlaceRepository.createPlace(new String[] {
                "1111053000", "RESTAURANT", "테스트 식당", "주소", "설명", "korean", "OSM", "", ""}, 3);
        Place legacy = PlaceRepository.createPlace(new String[] {
                "1111053000", "ACTIVITY", "테스트 공원", "주소", "설명", "공원", "OSM"}, 4);

        assertEquals(new GeoPoint(37.57565, 126.97689), located.getLocation().orElseThrow());
        assertTrue(blank.getLocation().isEmpty());
        assertTrue(legacy.getLocation().isEmpty());
    }

    @Test
    void rejectsMalformedCoordinates() {
        assertThrows(IllegalStateException.class, () -> PlaceRepository.createPlace(new String[] {
                "1111053000", "CAFE", "테스트 카페", "주소", "설명", "coffee", "OSM", "north", "126.9"}, 5));
        assertThrows(IllegalStateException.class, () -> PlaceRepository.createPlace(new String[] {
                "1111053000", "CAFE", "테스트 카페", "주소", "설명", "coffee", "OSM", "137.5", "126.9"}, 6));
    }
}
