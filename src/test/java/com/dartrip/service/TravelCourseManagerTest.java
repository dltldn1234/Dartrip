package com.dartrip.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.dartrip.model.TravelStyle;
import java.util.List;
import org.junit.jupiter.api.Test;

class TravelCourseManagerTest {
    @Test
    void arrangesDayTripStopsAroundMealAndActivitySlots() {
        Region region = regionWithEveryCategory();
        TravelCourseManager manager = new TravelCourseManager(
                new RecommendationManager(List.of(region)));
        TravelPreference preference = preference(CourseDuration.DAY_TRIP, TravelStyle.RANDOM);

        TravelCourse course = manager.generate(region, preference);

        assertEquals(List.of(TouristSpot.class, Restaurant.class, Cafe.class, ActivitySpot.class),
                course.courseStops().stream().map(stop -> stop.place().getClass()).toList());
        assertEquals(List.of("오전", "점심", "오후", "저녁"),
                course.courseStops().stream().map(CourseStop::timeSlot).toList());
    }

    @Test
    void groupsTwoDayScheduleByDayAndKeepsPlaceOrderUnique() {
        Region region = regionWithEveryCategory();
        region.addPlace(new TouristSpot("추가 산책로", "미등록", "설명 미등록", "산책"));
        region.addPlace(new Restaurant("추가 식당", "미등록", "설명 미등록", "메뉴 미등록"));
        region.addPlace(new ActivitySpot("추가 체험", "미등록", "설명 미등록", "종류 미등록"));
        TravelCourse course = new TravelCourseManager(new RecommendationManager(List.of(region)))
                .generate(region, preference(CourseDuration.TWO_DAYS, TravelStyle.RANDOM));

        assertEquals(6, course.courseStops().size());
        assertEquals(List.of("DAY 1 · 오전", "DAY 1 · 점심", "DAY 1 · 오후", "DAY 1 · 저녁",
                        "DAY 2 · 오전", "DAY 2 · 점심"),
                course.courseStops().stream().map(CourseStop::timeSlot).toList());
        assertEquals(6, course.courseStops().stream().map(CourseStop::place).distinct().count());
    }

    @Test
    void returnsAvailableStopsWithoutInventingPlacesWhenCandidatesAreMissing() {
        Region region = new Region("테스트 지역", 0.5, 0.5);
        region.addPlace(new Cafe("테스트 카페", "정보 없음", "설명 미등록", "특징 미등록"));
        TravelCourseManager manager = new TravelCourseManager(
                new RecommendationManager(List.of(region)));

        TravelCourse course = manager.generate(region,
                preference(CourseDuration.DAY_TRIP, TravelStyle.RANDOM));

        assertEquals(1, course.courseStops().size());
        assertTrue(course.description().contains("이동 시간"));
        assertTrue(course.description().contains("비용"));
    }

    @Test
    void generatesADifferentCourseWhenEnoughPlacesRemain() {
        Region region = new Region("테스트 지역", 0.5, 0.5);
        for (int index = 0; index < 8; index++) {
            region.addPlace(new TouristSpot("명소 " + index, "정보 없음", "설명 미등록", "유형 미등록"));
        }
        TravelCourseManager manager = new TravelCourseManager(new RecommendationManager(List.of(region)));
        TravelPreference preference = preference(CourseDuration.DAY_TRIP, TravelStyle.RANDOM);
        TravelCourse first = manager.generate(region, preference);

        TravelCourse alternative = manager.generateAlternative(region, preference, first);

        assertEquals(4, alternative.courseStops().size());
        assertTrue(alternative.courseStops().stream().noneMatch(stop -> first.courseStops().stream()
                .anyMatch(previous -> previous.place() == stop.place())));
    }

    @Test
    void keepsTheOnlyCourseWhenThereAreNoAlternativePlaces() {
        Region region = new Region("테스트 지역", 0.5, 0.5);
        region.addPlace(new Cafe("유일한 카페", "정보 없음", "설명 미등록", "특징 미등록"));
        TravelCourseManager manager = new TravelCourseManager(new RecommendationManager(List.of(region)));
        TravelPreference preference = preference(CourseDuration.HALF_DAY, TravelStyle.RANDOM);
        TravelCourse first = manager.generate(region, preference);

        TravelCourse repeated = manager.generateAlternative(region, preference, first);

        assertEquals(first.courseStops(), repeated.courseStops());
        assertTrue(repeated.description().contains("후보가 부족"));
    }

    @Test
    void rejectsPreviousCourseFromAnotherRegion() {
        Region firstRegion = new Region("첫 지역", 0.5, 0.5);
        Region otherRegion = new Region("다른 지역", 0.6, 0.6);
        TravelCourseManager manager = new TravelCourseManager(
                new RecommendationManager(List.of(firstRegion, otherRegion)));
        TravelPreference preference = preference(CourseDuration.HALF_DAY, TravelStyle.RANDOM);
        TravelCourse previous = manager.generate(firstRegion, preference);

        assertThrows(IllegalArgumentException.class,
                () -> manager.generateAlternative(otherRegion, preference, previous));
    }

    @Test
    void returnsAnEmptyCourseWhenTheRegionHasNoVerifiedPlaces() {
        Region region = new Region("빈 지역", 0.5, 0.5);
        TravelCourse course = new TravelCourseManager(new RecommendationManager(List.of(region)))
                .generate(region, preference(CourseDuration.HALF_DAY, TravelStyle.RANDOM));

        assertTrue(course.courseStops().isEmpty());
        assertTrue(course.description().contains("코스를 생성할 수 없습니다"));
    }

    @Test
    void rejectsRegionsNotProvidedToTheRecommendationService() {
        Region known = new Region("등록 지역", 0.5, 0.5);
        Region unknown = new Region("미등록 지역", 0.6, 0.6);
        TravelCourseManager manager = new TravelCourseManager(new RecommendationManager(List.of(known)));

        assertThrows(IllegalArgumentException.class,
                () -> manager.generate(unknown, preference(CourseDuration.HALF_DAY, TravelStyle.RANDOM)));
    }

    @Test
    void buildsADifferentDayPlanForEachTravelStyle() {
        Region region = regionWithSeveralPlacesPerCategory();
        TravelCourseManager manager = new TravelCourseManager(new RecommendationManager(List.of(region)));

        assertEquals(List.of(Cafe.class, Restaurant.class, Cafe.class, Restaurant.class),
                stopTypes(manager.generate(region, preference(CourseDuration.DAY_TRIP, TravelStyle.FOOD))));
        assertEquals(List.of(TouristSpot.class, Restaurant.class, TouristSpot.class, TouristSpot.class),
                stopTypes(manager.generate(region,
                        preference(CourseDuration.DAY_TRIP, TravelStyle.SIGHTSEEING))));
        assertEquals(List.of(ActivitySpot.class, Restaurant.class, ActivitySpot.class, ActivitySpot.class),
                stopTypes(manager.generate(region, preference(CourseDuration.DAY_TRIP, TravelStyle.ACTIVITY))));
        assertEquals(List.of(TouristSpot.class, Restaurant.class, Cafe.class, TouristSpot.class),
                stopTypes(manager.generate(region, preference(CourseDuration.DAY_TRIP, TravelStyle.HEALING))));
    }

    @Test
    void halfDayUsesMorningAndAfternoonOfTheStylePlan() {
        Region region = regionWithSeveralPlacesPerCategory();
        TravelCourseManager manager = new TravelCourseManager(new RecommendationManager(List.of(region)));

        TravelCourse course = manager.generate(region,
                preference(CourseDuration.HALF_DAY, TravelStyle.ACTIVITY));

        assertEquals(List.of(ActivitySpot.class, ActivitySpot.class), stopTypes(course));
        assertEquals(List.of("오전", "오후"),
                course.courseStops().stream().map(CourseStop::timeSlot).toList());
    }

    @Test
    void prefersStyleMatchingPlacesWithinTheSameCategory() {
        Region region = new Region("테스트 지역", 0.5, 0.5);
        TouristSpot museum = new TouristSpot("가 박물관", "정보 없음", "설명 미등록", "박물관");
        TouristSpot park = new TouristSpot("나 공원", "정보 없음", "설명 미등록", "공원");
        region.addPlace(museum);
        region.addPlace(park);
        TravelCourseManager manager = new TravelCourseManager(new RecommendationManager(List.of(region)));

        assertEquals(park, manager.generate(region,
                preference(CourseDuration.HALF_DAY, TravelStyle.HEALING)).courseStops().getFirst().place());
        assertEquals(museum, manager.generate(region,
                preference(CourseDuration.HALF_DAY, TravelStyle.SIGHTSEEING)).courseStops().getFirst().place());
    }

    private static List<Class<?>> stopTypes(TravelCourse course) {
        return course.courseStops().stream().<Class<?>>map(stop -> stop.place().getClass()).toList();
    }

    private static Region regionWithSeveralPlacesPerCategory() {
        Region region = new Region("테스트 지역", 0.5, 0.5);
        for (int index = 0; index < 3; index++) {
            region.addPlace(new TouristSpot("명소 " + index, "정보 없음", "설명 미등록", "유형 미등록"));
            region.addPlace(new Restaurant("식당 " + index, "정보 없음", "설명 미등록", "메뉴 미등록"));
            region.addPlace(new Cafe("카페 " + index, "정보 없음", "설명 미등록", "특징 미등록"));
            region.addPlace(new ActivitySpot("체험 " + index, "정보 없음", "설명 미등록", "종류 미등록"));
        }
        return region;
    }

    private static Region regionWithEveryCategory() {
        Region region = new Region("테스트 지역", 0.5, 0.5);
        region.addPlace(new TouristSpot("테스트 명소", "정보 없음", "설명 미등록", "유형 미등록"));
        region.addPlace(new Restaurant("테스트 식당", "정보 없음", "설명 미등록", "메뉴 미등록"));
        region.addPlace(new Cafe("테스트 카페", "정보 없음", "설명 미등록", "특징 미등록"));
        region.addPlace(new ActivitySpot("테스트 체험", "정보 없음", "설명 미등록", "종류 미등록"));
        return region;
    }

    private static TravelPreference preference(CourseDuration duration, TravelStyle style) {
        return new TravelPreference(style, duration,
                TravelPreference.BudgetLevel.MODERATE, TravelPreference.PartySize.TWO);
    }
}
