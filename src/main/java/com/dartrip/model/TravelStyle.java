package com.dartrip.model;

/** Rules-based preference used to order place recommendations. */
public enum TravelStyle {
    HEALING("힐링"),
    FOOD("먹방"),
    SIGHTSEEING("관광"),
    ACTIVITY("액티비티"),
    RANDOM("랜덤");

    private final String label;

    TravelStyle(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
