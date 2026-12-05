package com.dartrip.model;

public final class TouristSpot extends Place {
    private final String attractionType;

    public TouristSpot(String name, String address, String description, String attractionType) {
        super(name, address, description);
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
