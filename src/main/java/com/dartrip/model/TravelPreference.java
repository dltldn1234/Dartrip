package com.dartrip.model;

import java.util.Objects;

/** User-selected style and practical constraints for a travel course. */
public record TravelPreference(TravelStyle travelStyle, CourseDuration duration,
        BudgetLevel budgetLevel, PartySize partySize) {
    public TravelPreference {
        Objects.requireNonNull(travelStyle, "travelStyle");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(budgetLevel, "budgetLevel");
        Objects.requireNonNull(partySize, "partySize");
    }

    public enum BudgetLevel {
        LOW("저예산"),
        MODERATE("보통"),
        FLEXIBLE("여유");

        private final String label;

        BudgetLevel(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum PartySize {
        SOLO("혼자"),
        TWO("2명"),
        THREE_TO_FOUR("3~4명"),
        FIVE_PLUS("5명 이상");

        private final String label;

        PartySize(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
