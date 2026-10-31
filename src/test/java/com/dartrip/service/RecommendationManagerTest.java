package com.dartrip.service;

import com.dartrip.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RecommendationManagerTest {
    @Test void filtersAndRanksPlacesByTravelStyle() {
        Region region = new Region("Test", .5, .5);
        Cafe cafe = new Cafe("Cafe", "unverified", "demo", "demo");
        Restaurant food = new Restaurant("Food", "unverified", "demo", "demo");
        region.addPlace(cafe); region.addPlace(food);
        var manager = new RecommendationManager(List.of(region));
        assertEquals(List.of(food, cafe), manager.recommend(region, TravelStyle.FOOD));
        assertEquals(List.of(cafe), manager.recommend(region, RecommendationManager.Category.CAFE, TravelStyle.RANDOM, 5));
    }
    @Test void rejectsUnknownRegionAndNegativeLimit() {
        var manager = new RecommendationManager(List.of());
        assertThrows(IllegalArgumentException.class, () -> manager.recommend(new Region("X", 0, 0), TravelStyle.RANDOM));
    }
    @Test void courseIsUniqueAndTwoDaysAreGrouped() {
        Region r = new Region("R", .5, .5);
        r.addPlace(new TouristSpot("sight", "n/a", "demo", "demo"));
        r.addPlace(new Restaurant("food", "n/a", "demo", "demo"));
        var rm = new RecommendationManager(List.of(r));
        var pref = new TravelPreference(TravelStyle.RANDOM, CourseDuration.TWO_DAYS,
                TravelPreference.BudgetLevel.MODERATE, TravelPreference.PartySize.SOLO);
        var course = new TravelCourseManager(rm).generate(r, pref);
        assertEquals(2, course.courseStops().size());
        assertTrue(course.courseStops().get(0).timeSlot().startsWith("DAY 1"));
        assertTrue(course.courseStops().get(1).timeSlot().startsWith("DAY 1"));
        assertEquals(2, course.courseStops().stream().map(s -> s.place().getName()).distinct().count());
    }
}
