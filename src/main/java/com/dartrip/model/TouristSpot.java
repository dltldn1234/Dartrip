package com.dartrip.model;

public final class TouristSpot extends Place {
    private final String attractionType;

    public TouristSpot(String name, String address, String description, String attractionType) {
        this(name, address, description, attractionType, null);
    }

    /** @param location 지도 위치. 알 수 없으면 null */
    public TouristSpot(String name, String address, String description, String attractionType, GeoPoint location) {
        super(name, address, description, location);
        this.attractionType = ModelValidation.requireText(attractionType, "attractionType");
    }

    public String getAttractionType() {
        return attractionType;
    }

    @Override
    public String getCategoryLabel() {
        return "관광지";
    }

    @Override
    public String getDetail() {
        return attractionType;
    }

    @Override
    public String getRecommendationInfo() {
        return "관광지: " + getName() + " | 유형: " + attractionType;
    }
}
