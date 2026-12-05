package com.dartrip.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.dartrip.model.Cafe;
import com.dartrip.model.CourseDuration;
import com.dartrip.model.CourseStop;
import com.dartrip.model.Region;
import com.dartrip.model.Restaurant;
import com.dartrip.model.TravelCourse;
import com.dartrip.model.TravelPreference;
import com.dartrip.model.TravelStyle;
import java.util.List;
import org.junit.jupiter.api.Test;

class CourseTextFormatterTest {
    private static final Region REGION = new Region("경상북도 상주시 사벌국면", 0.5, 0.5);

    @Test
    void listsRegionConditionsAndEachStopInOrder() {
        TravelCourse course = new TravelCourse(REGION, preference(), List.of(
                new CourseStop(new Restaurant("운두령횟집", "주소", "설명", "회"), 1, "1시간", "점심"),
                new CourseStop(new Cafe("카페921", "주소", "설명", "커피"), 2, "1시간", "오후")),
                "코스 설명");

        assertEquals(String.join(System.lineSeparator(),
                        "[Dartrip] 경상북도 상주시 사벌국면 · 당일치기 · 먹방",
                        "1. 점심 · 맛집 운두령횟집",
                        "2. 오후 · 카페 카페921"),
                CourseTextFormatter.format(course));
    }

    @Test
    void writesTheDescriptionWhenThereAreNoStops() {
        TravelCourse course = new TravelCourse(REGION, preference(), List.of(), "장소 정보가 없습니다.");

        assertEquals(String.join(System.lineSeparator(),
                        "[Dartrip] 경상북도 상주시 사벌국면 · 당일치기 · 먹방",
                        "장소 정보가 없습니다."),
                CourseTextFormatter.format(course));
    }

    private static TravelPreference preference() {
        return new TravelPreference(TravelStyle.FOOD, CourseDuration.DAY_TRIP,
                TravelPreference.BudgetLevel.MODERATE, TravelPreference.PartySize.TWO);
    }
}
