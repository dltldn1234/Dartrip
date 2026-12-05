package com.dartrip.model;

public final class Restaurant extends Place {
    private final String signatureMenu;

    public Restaurant(String name, String address, String description, String signatureMenu) {
        super(name, address, description);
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
