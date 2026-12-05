package com.dartrip.model;

import java.util.List;
import java.util.Objects;

public record TravelCourse(Region region, TravelPreference preference, List<CourseStop> courseStops,
        String description) {
    public TravelCourse {
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(preference, "preference");
        courseStops = List.copyOf(Objects.requireNonNull(courseStops, "courseStops"));
        Objects.requireNonNull(description, "description");
    }
}
