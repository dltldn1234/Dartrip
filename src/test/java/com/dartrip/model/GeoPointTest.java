package com.dartrip.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class GeoPointTest {
    @Test
    void keepsValidLatitudeAndLongitude() {
        GeoPoint point = new GeoPoint(37.5666, 126.9783);
        assertEquals(37.5666, point.latitude());
        assertEquals(126.9783, point.longitude());
    }

    @Test
    void rejectsOutOfRangeOrNonFiniteValues() {
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(90.1, 127));
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(37, -180.1));
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(Double.NaN, 127));
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(37, Double.POSITIVE_INFINITY));
    }

    @Test
    void placesExposeAnOptionalLocation() {
        GeoPoint point = new GeoPoint(35.1, 129.0);
        assertEquals(point, new Cafe("카페", "주소", "설명", "커피", point).getLocation().orElseThrow());
        assertEquals(java.util.Optional.empty(), new Cafe("카페", "주소", "설명", "커피").getLocation());
    }
}
