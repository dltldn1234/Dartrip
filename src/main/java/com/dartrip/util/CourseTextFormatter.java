package com.dartrip.util;

import com.dartrip.model.CourseStop;
import com.dartrip.model.TravelCourse;
import java.util.Objects;
import java.util.StringJoiner;

/** 여행 코스를 메신저·메모에 붙여 넣기 좋은 일반 텍스트로 정리한다. */
public final class CourseTextFormatter {
    private static final String HEADER_PREFIX = "[Dartrip] ";
    private static final String SEPARATOR = " · ";

    private CourseTextFormatter() {
    }

    /**
     * 첫 줄에 지역·기간·스타일, 이어서 "번호. 시간대 · 유형 장소명" 형식의 일정을 쓴다.
     * 장소가 없으면 일정 대신 코스 설명을 쓴다.
     */
    public static String format(TravelCourse course) {
        Objects.requireNonNull(course, "course");
        StringJoiner lines = new StringJoiner(System.lineSeparator());
        lines.add(HEADER_PREFIX + course.region().getName() + SEPARATOR
                + course.preference().duration() + SEPARATOR + course.preference().travelStyle());
        if (course.courseStops().isEmpty()) {
            lines.add(course.description());
            return lines.toString();
        }
        for (CourseStop stop : course.courseStops()) {
            lines.add(stop.order() + ". " + stop.timeSlot() + SEPARATOR
                    + stop.place().getCategoryLabel() + " " + stop.place().getName());
        }
        return lines.toString();
    }
}
