package com.dartrip.model;

import java.util.Optional;

/** 모든 추천 장소가 공유하는 불변 정보와 유형별 추천 정보 계약. */
public abstract class Place {
    private final String name;
    private final String address;
    private final String description;
    /** 데이터에 좌표가 없는 장소도 있으므로 비어 있을 수 있다. */
    private final GeoPoint location;

    protected Place(String name, String address, String description) {
        this(name, address, description, null);
    }

    /** @param location 지도 위치. 알 수 없으면 null */
    protected Place(String name, String address, String description, GeoPoint location) {
        this.name = ModelValidation.requireText(name, "name");
        this.address = ModelValidation.requireText(address, "address");
        this.description = ModelValidation.requireText(description, "description");
        this.location = location;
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

    public final Optional<GeoPoint> getLocation() {
        return Optional.ofNullable(location);
    }

    /** 화면에 표시할 장소 유형 이름(예: 맛집, 카페). */
    public abstract String getCategoryLabel();

    /** 유형별 상세 정보 원문(대표 메뉴, 특징, 관광지 유형, 체험 종류). */
    public abstract String getDetail();

    public abstract String getRecommendationInfo();
}
