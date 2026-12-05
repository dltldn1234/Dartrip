package com.dartrip.service;

import com.dartrip.model.ActivitySpot;
import com.dartrip.model.Cafe;
import com.dartrip.model.CourseDuration;
import com.dartrip.model.CourseStop;
import com.dartrip.model.Place;
import com.dartrip.model.Region;
import com.dartrip.model.Restaurant;
import com.dartrip.model.TouristSpot;
import com.dartrip.model.TravelCourse;
import com.dartrip.model.TravelPreference;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Builds category-balanced candidate schedules without estimating routes or costs. */
public final class TravelCourseManager {
    private static final String UNKNOWN_DURATION = "체류 시간 정보 없음";
    private static final String COURSE_LIMITATIONS =
            "이동 시간·비용·인원 적합성은 검증되지 않았으며 일정에 포함하지 않습니다.";

    private final RecommendationManager recommendations;

    public TravelCourseManager(RecommendationManager recommendations) {
        this.recommendations = Objects.requireNonNull(recommendations, "recommendations");
    }

    public TravelCourse generate(Region region, TravelPreference preference) {
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(preference, "preference");
        List<Place> candidates = recommendations.recommend(region, preference.travelStyle());
        return buildCourse(region, preference, candidates, "");
    }

    public TravelCourse generateAlternative(Region region, TravelPreference preference,
            TravelCourse previousCourse) {
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(preference, "preference");
        Objects.requireNonNull(previousCourse, "previousCourse");
        if (previousCourse.region() != region) {
            throw new IllegalArgumentException("previousCourse must belong to the selected region");
        }

        List<Place> candidates = recommendations.recommend(region, preference.travelStyle());
        Set<Place> previousPlaces = previousCourse.courseStops().stream()
                .map(CourseStop::place)
                .collect(Collectors.toSet());
        List<Place> alternatives = candidates.stream()
                .filter(place -> !previousPlaces.contains(place))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        int expectedStops = Math.min(slotsFor(preference.duration()).size(), candidates.size());
        TravelCourse alternative = buildCourse(region, preference, alternatives, "");
        if (alternative.courseStops().size() < expectedStops) {
            return buildCourse(region, preference, candidates,
                    "대체 후보가 부족해 이전 코스와 일부 또는 전체 장소가 같을 수 있습니다. ");
        }
        return alternative;
    }

    private TravelCourse buildCourse(Region region, TravelPreference preference,
            List<Place> sourceCandidates, String additionalNote) {
        List<Place> candidates = new ArrayList<>(sourceCandidates);
        List<ScheduleSlot> slots = slotsFor(preference.duration());
        List<CourseStop> stops = new ArrayList<>();
        for (ScheduleSlot slot : slots) {
            Place place = takeMatching(candidates, slot.category());
            if (place == null) {
                place = takeFirst(candidates);
            }
            if (place == null) {
                break;
            }
            stops.add(new CourseStop(place, stops.size() + 1, UNKNOWN_DURATION, slot.timeSlot()));
        }

        String description = stops.isEmpty()
                ? "검증된 장소 정보가 없어 코스를 생성할 수 없습니다. " + additionalNote + COURSE_LIMITATIONS
                : "장소 유형과 여행 기간을 기준으로 구성한 추천 일정입니다. " + additionalNote + COURSE_LIMITATIONS;
        return new TravelCourse(region, preference, stops, description);
    }

    private List<ScheduleSlot> slotsFor(CourseDuration duration) {
        return switch (duration) {
            case HALF_DAY -> List.of(
                    new ScheduleSlot(RecommendationManager.Category.TOURIST_SPOT, "오전"),
                    new ScheduleSlot(RecommendationManager.Category.CAFE, "오후"));
            case DAY_TRIP -> List.of(
                    new ScheduleSlot(RecommendationManager.Category.TOURIST_SPOT, "오전"),
                    new ScheduleSlot(RecommendationManager.Category.RESTAURANT, "점심"),
                    new ScheduleSlot(RecommendationManager.Category.CAFE, "오후"),
                    new ScheduleSlot(RecommendationManager.Category.ACTIVITY, "저녁"));
            case TWO_DAYS -> List.of(
                    new ScheduleSlot(RecommendationManager.Category.TOURIST_SPOT, "DAY 1 · 오전"),
                    new ScheduleSlot(RecommendationManager.Category.RESTAURANT, "DAY 1 · 점심"),
                    new ScheduleSlot(RecommendationManager.Category.CAFE, "DAY 1 · 오후"),
                    new ScheduleSlot(RecommendationManager.Category.ACTIVITY, "DAY 1 · 저녁"),
                    new ScheduleSlot(RecommendationManager.Category.TOURIST_SPOT, "DAY 2 · 오전"),
                    new ScheduleSlot(RecommendationManager.Category.RESTAURANT, "DAY 2 · 점심"));
        };
    }

    private Place takeMatching(List<Place> candidates, RecommendationManager.Category category) {
        for (int index = 0; index < candidates.size(); index++) {
            Place candidate = candidates.get(index);
            if (matches(candidate, category)) {
                candidates.remove(index);
                return candidate;
            }
        }
        return null;
    }

    private Place takeFirst(List<Place> candidates) {
        return candidates.isEmpty() ? null : candidates.removeFirst();
    }

    private boolean matches(Place place, RecommendationManager.Category category) {
        return switch (category) {
            case ALL -> true;
            case TOURIST_SPOT -> place instanceof TouristSpot;
            case RESTAURANT -> place instanceof Restaurant;
            case CAFE -> place instanceof Cafe;
            case ACTIVITY -> place instanceof ActivitySpot;
        };
    }

    private record ScheduleSlot(RecommendationManager.Category category, String timeSlot) { }
}
