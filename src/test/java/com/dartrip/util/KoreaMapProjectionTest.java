package com.dartrip.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class KoreaMapProjectionTest {
    @Test
    void mapsNaturalEarthBoundsToNormalizedEdges() {
        assertEquals(new MapCoordinateConverter.Point(0, 1),
                KoreaMapProjection.toNormalized(124.613617, 33.197577));
        assertEquals(new MapCoordinateConverter.Point(1, 0),
                KoreaMapProjection.toNormalized(131.862522, 38.624335));
    }

    @Test
    void convertsNormalizedMapCoordinatesBackToLongitudeAndLatitude() {
        var seoul = KoreaMapProjection.toNormalized(126.9782914, 37.5666791);

        assertEquals(new MapCoordinateConverter.Point(126.9782914, 37.5666791),
                KoreaMapProjection.toGeographic(seoul.x(), seoul.y()));
    }

    @Test
    void projectsSeoulWithinItsExpectedGeographicPosition() {
        var seoul = KoreaMapProjection.toNormalized(126.9782914, 37.5666791);

        assertEquals(0.32621126, seoul.x(), 0.00000001);
        assertEquals(0.19489646, seoul.y(), 0.00000001);
        assertEquals(1.08188, KoreaMapProjection.aspectRatio(), 0.00001);
    }

    @Test
    void rejectsCoordinatesOutsideTheMapExtent() {
        assertThrows(IllegalArgumentException.class,
                () -> KoreaMapProjection.toNormalized(126.0, 40.0));
    }
}
