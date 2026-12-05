package com.dartrip.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.dartrip.util.MapCoordinateConverter;
import org.junit.jupiter.api.Test;

class DartGeometryTest {
    @Test
    void mapCoordinateTargetsRemainCenteredAcrossWindowSizes() {
        var small = MapCoordinateConverter.fit(520, 420, 0.78, 1);
        var large = MapCoordinateConverter.fit(1100, 700, 0.78, 1);
        var first = MapCoordinateConverter.toScreen(0.5, 0.5, small);
        var second = MapCoordinateConverter.toScreen(0.5, 0.5, large);

        assertEquals(260.0, first.x(), 0.001);
        assertEquals(210.0, first.y(), 0.001);
        assertEquals(550.0, second.x(), 0.001);
        assertEquals(350.0, second.y(), 0.001);
    }

    @Test
    void enumExposesExplicitThrowLifecycle() {
        assertEquals("IDLE", DartState.IDLE.name());
        assertEquals("FLYING", DartState.FLYING.name());
        assertEquals("RESULT", DartState.RESULT.name());
    }
}
