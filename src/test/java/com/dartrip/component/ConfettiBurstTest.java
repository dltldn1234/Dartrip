package com.dartrip.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dartrip.component.ConfettiBurst.Particle;
import com.dartrip.util.MapCoordinateConverter.Point;
import org.junit.jupiter.api.Test;

class ConfettiBurstTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void particleStartsAtTheImpactPoint() {
        Point start = Particle.launched(Math.toRadians(-90), 300, 90).offsetAt(0);
        assertEquals(0, start.x(), TOLERANCE);
        assertEquals(0, start.y(), TOLERANCE);
    }

    @Test
    void upwardLaunchRisesFirstThenGravityPullsItBackDown() {
        Particle particle = Particle.launched(Math.toRadians(-90), 310, 0);
        double peakSeconds = 310 / Particle.GRAVITY;

        assertTrue(particle.offsetAt(peakSeconds / 2).y() < 0, "처음에는 위로 올라가야 한다.");
        assertTrue(particle.offsetAt(peakSeconds).y() < particle.offsetAt(peakSeconds * 2.5).y(),
                "정점 이후에는 다시 아래로 떨어져야 한다.");
        assertTrue(particle.offsetAt(peakSeconds * 2.5).y() > 0, "충분히 지나면 출발점보다 아래에 있어야 한다.");
    }

    @Test
    void horizontalDriftAndSpinGrowLinearlyWithTime() {
        Particle particle = Particle.launched(0, 200, 360);
        assertEquals(100, particle.offsetAt(0.5).x(), TOLERANCE);
        assertEquals(180, particle.rotationAt(0.5), TOLERANCE);
    }
}
