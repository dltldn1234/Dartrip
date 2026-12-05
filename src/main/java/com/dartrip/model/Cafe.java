package com.dartrip.model;

public final class Cafe extends Place {
    private final String specialty;

    public Cafe(String name, String address, String description, String specialty) {
        super(name, address, description);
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
