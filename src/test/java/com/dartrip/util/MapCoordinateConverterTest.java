package com.dartrip.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MapCoordinateConverterTest {
    @Test
    void convertsNormalizedRegionCoordinatesIntoRenderedMapBounds() {
        MapCoordinateConverter.MapBounds bounds = MapCoordinateConverter.fit(800, 500, 2, 1);
        MapCoordinateConverter.Point point = MapCoordinateConverter.toScreen(0.25, 0.75, bounds);

        assertEquals(0.0, bounds.x(), 0.001);
        assertEquals(50.0, bounds.y(), 0.001);
        assertEquals(800.0, bounds.width(), 0.001);
        assertEquals(400.0, bounds.height(), 0.001);
        assertEquals(200.0, point.x(), 0.001);
        assertEquals(350.0, point.y(), 0.001);
    }

    @Test
    void fitsMapInsideViewportWithoutDistortingAspectRatio() {
        MapCoordinateConverter.MapBounds bounds = MapCoordinateConverter.fit(400, 400, 2, 1);

        assertEquals(0.0, bounds.x(), 0.001);
        assertEquals(100.0, bounds.y(), 0.001);
        assertEquals(400.0, bounds.width(), 0.001);
        assertEquals(200.0, bounds.height(), 0.001);
    }
}
