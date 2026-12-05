package com.dartrip.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.dartrip.model.Cafe;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.model.Restaurant;
import com.dartrip.model.TouristSpot;
import com.dartrip.model.TravelStyle;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RecommendationManagerTest {
    @Test
    void filtersByCategoryAndRanksMatchingPlacesFirst() {
        Region region = new Region("Test", 0.5, 0.5);
        Cafe cafe = new Cafe("Cafe", "정보 없음", "OSM 태그 확인 장소", "정보 없음");
        Restaurant restaurant = new Restaurant("Food", "정보 없음", "OSM 태그 확인 장소", "정보 없음");
        region.addPlace(cafe);
        region.addPlace(restaurant);
        RecommendationManager manager = new RecommendationManager(List.of(region), new Random(4));

        assertEquals(List.of(restaurant, cafe), manager.recommend(region, TravelStyle.FOOD));
        assertEquals(List.of(cafe), manager.recommend(region,
                RecommendationManager.Category.CAFE, TravelStyle.RANDOM, 5));
    }

    @Test
    void ordersRandomRecommendationsUsingInjectedRandomGenerator() {
        Region region = new Region("Test", 0.5, 0.5);
        region.addPlace(new TouristSpot("Alpha", "정보 없음", "demo", "tourism"));
        region.addPlace(new TouristSpot("Beta", "정보 없음", "demo", "tourism"));
        region.addPlace(new TouristSpot("Gamma", "정보 없음", "demo", "tourism"));
        RecommendationManager first = new RecommendationManager(List.of(region), new Random(17));
        RecommendationManager second = new RecommendationManager(List.of(region), new Random(17));

        List<Place> firstOrder = first.recommend(region, TravelStyle.RANDOM);
        List<Place> secondOrder = second.recommend(region, TravelStyle.RANDOM);

        assertEquals(firstOrder, secondOrder);
    }

    @Test
    void handlesNoRecommendationsAndRejectsUnknownRegion() {
        Region known = new Region("Known", 0.5, 0.5);
        RecommendationManager manager = new RecommendationManager(List.of(known));

        assertEquals(List.of(), manager.recommend(known, TravelStyle.RANDOM));
        assertThrows(IllegalArgumentException.class,
                () -> manager.recommend(new Region("Unknown", 0.5, 0.5), TravelStyle.RANDOM));
    }

    @Test
    void rejectsNegativeRecommendationLimit() {
        Region region = new Region("Test", 0.5, 0.5);
        RecommendationManager manager = new RecommendationManager(List.of(region));

        assertThrows(IllegalArgumentException.class, () -> manager.recommend(
                region, RecommendationManager.Category.ALL, TravelStyle.RANDOM, -1));
    }
}
