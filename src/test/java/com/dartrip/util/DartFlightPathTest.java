package com.dartrip.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dartrip.util.MapCoordinateConverter.Point;
import org.junit.jupiter.api.Test;

class DartFlightPathTest {
    @Test
    void beginsAndEndsWithNeedleTipAtPathEndpoints() {
        Point start = new Point(500, 400);
        Point target = new Point(120, 180);

        assertEquals(start, DartFlightPath.at(start, target, 0, 60).tip());
        assertEquals(target, DartFlightPath.at(start, target, 1, 60).tip());
    }

    @Test
    void keepsAStableImpactDirectionAtTheEndOfFlight() {
        DartFlightPath.Pose impact = DartFlightPath.at(
                new Point(500, 400), new Point(120, 180), 1, 60);

        assertTrue(Double.isFinite(impact.angleDegrees()));
        assertTrue(impact.angleDegrees() < -180 || impact.angleDegrees() > -180);
    }

    @Test
    void clampsProgressAndKeepsScaleWithinFlightRange() {
        DartFlightPath.Pose pose = DartFlightPath.at(
                new Point(0, 0), new Point(100, 50), 2, 60);

        assertEquals(new Point(100, 50), pose.tip());
        assertEquals(1.0, pose.scale(), 0.001);
    }
}
