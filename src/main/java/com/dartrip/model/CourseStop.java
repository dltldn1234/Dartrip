package com.dartrip.model;

import java.util.Objects;

public record CourseStop(Place place, int order, String suggestedDuration, String timeSlot) {
    public CourseStop {
        Objects.requireNonNull(place, "place");
        if (order < 1) {
            throw new IllegalArgumentException("order must be positive");
        }
        Objects.requireNonNull(suggestedDuration, "suggestedDuration");
        Objects.requireNonNull(timeSlot, "timeSlot");
    }
}
