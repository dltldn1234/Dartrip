package com.dartrip.service;

import com.dartrip.model.*;
import java.util.*;

/** Deterministic, rule-based regional recommendations. */
public final class RecommendationManager {
    public enum Category { ALL, TOURIST_SPOT, RESTAURANT, CAFE, ACTIVITY }
    private final List<Region> regions;
    public RecommendationManager(List<Region> regions) { this.regions = List.copyOf(Objects.requireNonNull(regions)); }
    public List<Place> recommend(Region region, Category category, TravelStyle style, int limit) {
        Objects.requireNonNull(region); Objects.requireNonNull(category); Objects.requireNonNull(style);
        if (limit < 0) throw new IllegalArgumentException("limit must not be negative");
        if (!regions.contains(region)) throw new IllegalArgumentException("Unknown region");
        return region.getPlaces().stream().filter(p -> category == Category.ALL || matches(p, category))
                .distinct().sorted(Comparator.comparingInt((Place p) -> score(p, style)).reversed().thenComparing(Place::getName))
                .limit(limit).toList();
    }
    public List<Place> recommend(Region region, TravelStyle style) { return recommend(region, Category.ALL, style, Integer.MAX_VALUE); }
    private int score(Place p, TravelStyle s) {
        return switch (s) { case HEALING -> p instanceof Cafe ? 3 : p instanceof TouristSpot ? 2 : 1;
            case FOOD -> p instanceof Restaurant ? 3 : p instanceof Cafe ? 2 : 1;
            case SIGHTSEEING -> p instanceof TouristSpot ? 3 : 1;
            case ACTIVITY -> p instanceof ActivitySpot ? 3 : 1;
            case RANDOM -> 0; };
    }
    private boolean matches(Place p, Category c) { return switch(c) {
        case ALL -> true; case TOURIST_SPOT -> p instanceof TouristSpot; case RESTAURANT -> p instanceof Restaurant;
        case CAFE -> p instanceof Cafe; case ACTIVITY -> p instanceof ActivitySpot; }; }
}
