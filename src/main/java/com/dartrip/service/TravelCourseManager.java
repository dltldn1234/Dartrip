package com.dartrip.service;

import com.dartrip.model.*;
import java.util.*;

/** Builds category-balanced candidate schedules; travel times and costs are not estimated. */
public final class TravelCourseManager {
    private final RecommendationManager recommendations;
    public TravelCourseManager(RecommendationManager recommendations) { this.recommendations = Objects.requireNonNull(recommendations); }
    public TravelCourse generate(Region region, TravelPreference preference) {
        Objects.requireNonNull(region); Objects.requireNonNull(preference);
        List<Place> candidates = new ArrayList<>(recommendations.recommend(region, preference.travelStyle()));
        int target = switch (preference.duration()) { case HALF_DAY -> 2; case DAY_TRIP -> 4; case TWO_DAYS -> 6; };
        List<Place> chosen = new ArrayList<>();
        // Interleave types where possible, preserving deterministic recommendation order.
        while (!candidates.isEmpty() && chosen.size() < target) {
            Place next = candidates.stream().filter(p -> chosen.stream().noneMatch(c -> c.getName().equals(p.getName())))
                    .filter(p -> chosen.isEmpty() || !p.getClass().equals(chosen.get(chosen.size()-1).getClass())).findFirst()
                    .orElseGet(() -> candidates.stream().filter(p -> chosen.stream().noneMatch(c -> c.getName().equals(p.getName()))).findFirst().orElse(null));
            if (next == null) break;
            chosen.add(next); candidates.remove(next);
        }
        List<CourseStop> stops = new ArrayList<>();
        String[] slots = preference.duration() == CourseDuration.HALF_DAY
                ? new String[]{"오전", "오후"} : preference.duration() == CourseDuration.DAY_TRIP
                ? new String[]{"오전", "점심", "오후", "저녁"} : new String[]{"DAY 1 · 오전", "DAY 1 · 점심", "DAY 1 · 오후", "DAY 1 · 저녁", "DAY 2 · 오전", "DAY 2 · 오후"};
        for (int i=0;i<chosen.size();i++) stops.add(new CourseStop(chosen.get(i), i+1, "정보 미제공", slots[i]));
        return new TravelCourse(region, preference, stops, "카테고리 기반 추천 일정입니다. 이동 시간·비용·수용 인원은 검증되지 않았으며 포함하지 않습니다.");
    }
}
