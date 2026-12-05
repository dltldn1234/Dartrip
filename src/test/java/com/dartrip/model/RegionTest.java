package com.dartrip.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class RegionTest {
    @Test
    void createsRegionWithNormalizedCoordinatesAndNoPlaces() {
        Region region = new Region(" 서울 ", 0.25, 0.75);

        assertEquals("서울", region.getName());
        assertEquals(0.25, region.getMapX());
        assertEquals(0.75, region.getMapY());
        assertTrue(region.getPlaces().isEmpty());
    }

    @Test
    void splitsAdministrativePathIntoLocalAndParentNames() {
        Region region = new Region("경기도 고양시일산서구 가좌동", "4128760000", 0.5, 0.5);

        assertEquals("가좌동", region.getLocalName());
        assertEquals("경기도 고양시일산서구", region.getParentName());
    }

    @Test
    void singleWordNameIsItsOwnLocalNameWithoutParent() {
        Region region = new Region("세종", 0.5, 0.5);

        assertEquals("세종", region.getLocalName());
        assertEquals("", region.getParentName());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n", "\u2003"})
    void rejectsMissingName(String name) {
        assertThrows(IllegalArgumentException.class, () -> new Region(name, 0.5, 0.5));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 1.0})
    void acceptsCoordinateBoundaries(double coordinate) {
        Region region = new Region("부산", coordinate, coordinate);

        assertEquals(coordinate, region.getMapX());
        assertEquals(coordinate, region.getMapY());
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.001, 1.001, Double.NaN,
            Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY})
    void rejectsInvalidCoordinateOnEitherAxis(double coordinate) {
        assertThrows(IllegalArgumentException.class, () -> new Region("광주", coordinate, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new Region("광주", 0.5, coordinate));
    }

    @Test
    void addsPlacesInOrderAndRejectsNullWithoutChangingState() {
        Region region = new Region("여수", 0.5, 0.5);
        Place first = new TouristSpot("테스트 전망대", "테스트 주소", "테스트 설명", "전망대");
        Place second = new Cafe("테스트 카페", "테스트 주소", "테스트 설명", "바다 전망");

        region.addPlace(first);
        region.addPlace(second);

        assertThrows(IllegalArgumentException.class, () -> region.addPlace(null));
        assertEquals(List.of(first, second), region.getPlaces());
    }

    @Test
    void protectsCollectionAndReturnsSnapshot() {
        Region region = new Region("제주", 0.5, 0.5);
        Place first = new Cafe("테스트 카페", "테스트 주소", "테스트 설명", "커피");
        region.addPlace(first);
        List<Place> snapshot = region.getPlaces();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(first));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.remove(0));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.set(0, first));
        assertThrows(UnsupportedOperationException.class, snapshot::clear);

        region.addPlace(new Restaurant("테스트 식당", "테스트 주소", "테스트 설명", "국수"));
        assertEquals(List.of(first), snapshot);
        assertEquals(2, region.getPlaces().size());
    }
}
