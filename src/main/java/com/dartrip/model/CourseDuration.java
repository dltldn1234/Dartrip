package com.dartrip.model;

public enum CourseDuration {
    HALF_DAY("반나절"),
    DAY_TRIP("당일치기"),
    TWO_DAYS("1박 2일");

    private final String label;

    CourseDuration(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
