package com.dartrip.model;

import java.util.List;
import java.util.Objects;

public record TravelCourse(Region region, TravelPreference preference, List<CourseStop> courseStops, String description) {
    public TravelCourse { Objects.requireNonNull(region); Objects.requireNonNull(preference); courseStops = List.copyOf(courseStops); Objects.requireNonNull(description); }
}
