package com.dartrip.service;

import com.dartrip.model.ActivitySpot;
import com.dartrip.model.Cafe;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.model.Restaurant;
import com.dartrip.model.TouristSpot;
import com.dartrip.model.TravelStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/** Rule-based recommendations over a selected region's polymorphic Place list. */
public final class RecommendationManager {
    public enum Category {
        ALL("전체"),
        TOURIST_SPOT("관광지"),
        RESTAURANT("맛집"),
        CAFE("카페"),
        ACTIVITY("놀거리");

        private final String label;

        Category(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final List<Region> regions;
    private final RandomGenerator random;

    public RecommendationManager(List<Region> regions) {
        this(regions, RandomGenerator.getDefault());
    }

    public RecommendationManager(List<Region> regions, RandomGenerator random) {
        this.regions = List.copyOf(Objects.requireNonNull(regions, "regions"));
        this.random = Objects.requireNonNull(random, "random");
    }

    public List<Place> recommend(Region region, Category category, TravelStyle style, int limit) {
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(style, "style");
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        if (!regions.contains(region)) {
            throw new IllegalArgumentException("Unknown region");
        }

        List<Place> candidates = region.getPlaces().stream()
                .filter(place -> category == Category.ALL || matches(place, category))
                .distinct()
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        if (style == TravelStyle.RANDOM) {
            shuffle(candidates);
        } else {
            candidates.sort(Comparator.comparingInt((Place place) -> score(place, style))
                    .reversed()
                    .thenComparing(Place::getName));
        }
        return candidates.stream().limit(limit).toList();
    }

    public List<Place> recommend(Region region, TravelStyle style) {
        return recommend(region, Category.ALL, style, Integer.MAX_VALUE);
    }

    private void shuffle(List<Place> places) {
        for (int index = places.size() - 1; index > 0; index--) {
            int swapIndex = random.nextInt(index + 1);
            Place current = places.get(index);
            places.set(index, places.get(swapIndex));
            places.set(swapIndex, current);
        }
    }

    private int score(Place place, TravelStyle style) {
        return switch (style) {
            case HEALING -> place instanceof Cafe ? 3 : place instanceof TouristSpot ? 2 : 1;
            case FOOD -> place instanceof Restaurant ? 3 : place instanceof Cafe ? 2 : 1;
            case SIGHTSEEING -> place instanceof TouristSpot ? 3 : 1;
            case ACTIVITY -> place instanceof ActivitySpot ? 3 : 1;
            case RANDOM -> 0;
        };
    }

    private boolean matches(Place place, Category category) {
        return switch (category) {
            case ALL -> true;
            case TOURIST_SPOT -> place instanceof TouristSpot;
            case RESTAURANT -> place instanceof Restaurant;
            case CAFE -> place instanceof Cafe;
            case ACTIVITY -> place instanceof ActivitySpot;
        };
    }
}
