package com.dartrip.model;

import java.util.Objects;

public record TravelPreference(TravelStyle travelStyle, CourseDuration duration, BudgetLevel budgetLevel, PartySize partySize) {
    public enum BudgetLevel { LOW, MODERATE, FLEXIBLE }
    public enum PartySize { SOLO, TWO, THREE_TO_FOUR, FIVE_PLUS }
    public TravelPreference { Objects.requireNonNull(travelStyle); Objects.requireNonNull(duration); Objects.requireNonNull(budgetLevel); Objects.requireNonNull(partySize); }
}
