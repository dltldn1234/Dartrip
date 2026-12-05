package com.dartrip.model;

public final class ActivitySpot extends Place {
    private final String activityType;

    public ActivitySpot(String name, String address, String description, String activityType) {
        super(name, address, description);
        this.activityType = ModelValidation.requireText(activityType, "activityType");
    }

    public String getActivityType() {
        return activityType;
    }

    @Override
    public String getCategoryLabel() {
        return "놀거리";
    }

    @Override
    public String getDetail() {
        return activityType;
    }

    @Override
    public String getRecommendationInfo() {
        return "놀거리: " + getName() + " | 체험 종류: " + activityType;
    }
}
