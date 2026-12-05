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
import java.util.Locale;
import java.util.Map;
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

    /** 유형 점수 한 단계가 키워드 가점보다 항상 크도록 곱하는 값. */
    private static final int CATEGORY_WEIGHT = 10;
    private static final int KEYWORD_BONUS = 1;
    /**
     * 같은 유형 안에서 스타일에 어울리는 장소를 앞세우는 키워드. 장소 상세(유형·메뉴 등)와
     * 이름에서 찾으며, 한글 상세값과 OSM 영문 태그를 함께 둔다.
     */
    private static final Map<TravelStyle, List<String>> STYLE_KEYWORDS = Map.of(
            TravelStyle.HEALING, List.of("공원", "정원", "수목원", "숲", "해변", "해수욕장", "봉우리",
                    "호수", "계곡", "폭포", "전망", "온천", "휴양림", "피크닉", "tea", "dessert", "bakery"),
            TravelStyle.FOOD, List.of("korean", "regional", "local", "seafood", "barbecue", "meat", "noodle",
                    "시장", "맛집", "dessert", "cake", "bakery", "bread"),
            TravelStyle.SIGHTSEEING, List.of("박물관", "미술관", "기념관", "유적", "고고학", "성곽", "명소",
                    "관광지", "전망대", "테마파크", "예술작품", "궁궐", "사찰", "한옥"),
            TravelStyle.ACTIVITY, List.of("체험", "스포츠", "수영장", "골프", "캠핑", "공연장", "영화관",
                    "놀이", "테마파크", "레저", "볼링", "클라이밍", "서핑", "카트"));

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

    /** 유형 점수(가중) + 스타일 키워드 가점. 유형 우선순위는 키워드 가점으로 뒤집히지 않는다. */
    private int score(Place place, TravelStyle style) {
        return categoryScore(place, style) * CATEGORY_WEIGHT + (matchesStyleKeyword(place, style) ? KEYWORD_BONUS : 0);
    }

    private boolean matchesStyleKeyword(Place place, TravelStyle style) {
        String text = (place.getDetail() + " " + place.getName()).toLowerCase(Locale.ROOT);
        return STYLE_KEYWORDS.getOrDefault(style, List.of()).stream().anyMatch(text::contains);
    }

    private int categoryScore(Place place, TravelStyle style) {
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
