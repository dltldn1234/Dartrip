package com.dartrip.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dartrip.util.MapCoordinateConverter.Point;
import org.junit.jupiter.api.Test;

class DartFlightPathTest {
    private static final Point LAUNCH = new Point(560, 620);
    private static final Point TARGET = new Point(320, 180);
    private static final Point CENTER = new Point(450, 330);
    private static final double FOCAL = 660;
    private static final double EPSILON = 1e-6;

    private final DartFlightPath path = new DartFlightPath(LAUNCH, TARGET, CENTER, FOCAL);

    @Test
    void needleTipStartsInHandAndEndsExactlyOnTarget() {
        assertPoint(LAUNCH, path.at(0).tip());
        assertPoint(TARGET, path.at(1).tip());
    }

    @Test
    void dartShrinksAsItFliesAwayFromTheViewer() {
        double previous = Double.MAX_VALUE;
        for (int step = 0; step <= 10; step++) {
            double scale = path.at(step / 10.0).tipScale();
            assertTrue(scale < previous, "원근 배율은 비행할수록 줄어야 합니다.");
            previous = scale;
        }
        assertEquals(FOCAL, path.at(1).tipScale(), EPSILON);
    }

    @Test
    void tailStaysCloserToTheViewerThanTheNeedle() {
        for (int step = 0; step <= 4; step++) {
            DartFlightPath.Pose pose = path.at(step / 4.0);
            assertTrue(pose.tailScale() > pose.tipScale(), "꼬리 깃이 바늘보다 카메라에 가까워야 합니다.");
            assertTrue(pose.depth(DartFlightPath.DART_LENGTH, 0, 0) < pose.depth(0, 0, 0));
        }
    }

    @Test
    void localAxisProjectsOntoTipAndTail() {
        DartFlightPath.Pose pose = path.at(0.4);
        assertPoint(pose.tip(), pose.project(0, 0, 0));
        assertPoint(pose.tail(), pose.project(DartFlightPath.DART_LENGTH, 0, 0));
    }

    @Test
    void upOffsetPointsTowardTheTopOfTheScreen() {
        DartFlightPath.Pose pose = path.at(0.3);
        double along = DartFlightPath.DART_LENGTH;
        Point center = pose.project(along, 0, 0);
        Point up = pose.project(along, 0, 0.01);
        Point down = pose.project(along, 0, -0.01);
        assertTrue(up.y() < center.y() && center.y() < down.y(), "up 오프셋은 화면 위쪽이어야 합니다.");
    }

    @Test
    void flightArcsAboveTheStraightScreenLine() {
        DartFlightPath.Pose middle = path.at(0.5);
        double straightY = LAUNCH.y() + (TARGET.y() - LAUNCH.y()) * 0.5;
        assertTrue(middle.tip().y() < straightY, "포물선 비행은 직선 경로보다 위로 떠야 합니다.");
    }

    @Test
    void clampsProgressOutsideFlightRange() {
        assertPoint(TARGET, path.at(2).tip());
        assertPoint(LAUNCH, path.at(-1).tip());
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> new DartFlightPath(null, TARGET, CENTER, FOCAL));
        assertThrows(IllegalArgumentException.class,
                () -> new DartFlightPath(LAUNCH, TARGET, CENTER, 0));
        assertThrows(IllegalArgumentException.class, () -> path.at(Double.NaN));
    }

    private static void assertPoint(Point expected, Point actual) {
        assertEquals(expected.x(), actual.x(), EPSILON);
        assertEquals(expected.y(), actual.y(), EPSILON);
    }
}
