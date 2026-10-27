package com.dartrip.model;

/** 모든 추천 장소가 공유하는 불변 정보와 유형별 추천 정보 계약. */
public abstract class Place {
    private final String name;
    private final String address;
    private final String description;

    protected Place(String name, String address, String description) {
        this.name = ModelValidation.requireText(name, "name");
        this.address = ModelValidation.requireText(address, "address");
        this.description = ModelValidation.requireText(description, "description");
    }

    public final String getName() {
        return name;
    }

    public final String getAddress() {
        return address;
    }

    public final String getDescription() {
        return description;
    }

    public abstract String getRecommendationInfo();
}
