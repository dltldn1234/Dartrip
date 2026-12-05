package com.dartrip.model;

public final class ActivitySpot extends Place {
    private final String activityType;

    public ActivitySpot(String name, String address, String description, String activityType) {
        this(name, address, description, activityType, null);
    }

    /** @param location 지도 위치. 알 수 없으면 null */
    public ActivitySpot(String name, String address, String description, String activityType, GeoPoint location) {
        super(name, address, description, location);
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
