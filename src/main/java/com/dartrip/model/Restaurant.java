package com.dartrip.model;

public final class Restaurant extends Place {
    private final String signatureMenu;

    public Restaurant(String name, String address, String description, String signatureMenu) {
        this(name, address, description, signatureMenu, null);
    }

    /** @param location 지도 위치. 알 수 없으면 null */
    public Restaurant(String name, String address, String description, String signatureMenu, GeoPoint location) {
        super(name, address, description, location);
        this.signatureMenu = ModelValidation.requireText(signatureMenu, "signatureMenu");
    }

    public String getSignatureMenu() {
        return signatureMenu;
    }

    @Override
    public String getCategoryLabel() {
        return "맛집";
    }

    @Override
    public String getDetail() {
        return signatureMenu;
    }

    @Override
    public String getRecommendationInfo() {
        return "맛집: " + getName() + " | 대표 메뉴: " + signatureMenu;
    }
}
