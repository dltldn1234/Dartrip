package com.dartrip.model;

public final class Cafe extends Place {
    private final String specialty;

    public Cafe(String name, String address, String description, String specialty) {
        this(name, address, description, specialty, null);
    }

    /** @param location 지도 위치. 알 수 없으면 null */
    public Cafe(String name, String address, String description, String specialty, GeoPoint location) {
        super(name, address, description, location);
        this.specialty = ModelValidation.requireText(specialty, "specialty");
    }

    public String getSpecialty() {
        return specialty;
    }

    @Override
    public String getCategoryLabel() {
        return "카페";
    }

    @Override
    public String getDetail() {
        return specialty;
    }

    @Override
    public String getRecommendationInfo() {
        return "카페: " + getName() + " | 특징: " + specialty;
    }
}
