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

    /** 화면에 표시할 장소 유형 이름(예: 맛집, 카페). */
    public abstract String getCategoryLabel();

    /** 유형별 상세 정보 원문(대표 메뉴, 특징, 관광지 유형, 체험 종류). */
    public abstract String getDetail();

    public abstract String getRecommendationInfo();
}
