package com.dartrip.model;

import java.util.ArrayList;
import java.util.List;

/** 지도 정규화 좌표와 해당 지역의 장소 목록을 관리한다. JavaFX와 독립적이다. */
public final class Region {
    private static final double MIN_COORDINATE = 0.0;
    private static final double MAX_COORDINATE = 1.0;

    private final String name;
    private final String code;
    private final double mapX;
    private final double mapY;
    private final List<Place> places;

    public Region(String name, double mapX, double mapY) {
        this(name, name, mapX, mapY);
    }

    public Region(String name, String code, double mapX, double mapY) {
        this.name = ModelValidation.requireText(name, "name");
        this.code = ModelValidation.requireText(code, "code");
        this.mapX = requireCoordinate(mapX, "mapX");
        this.mapY = requireCoordinate(mapY, "mapY");
        this.places = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public double getMapX() {
        return mapX;
    }

    public double getMapY() {
        return mapY;
    }

    /** 조회 시점의 읽기 전용 스냅샷이다. 이후 addPlace 호출에도 변하지 않는다. */
    public List<Place> getPlaces() {
        return List.copyOf(places);
    }

    public void addPlace(Place place) {
        if (place == null) {
            throw new IllegalArgumentException("place는 null일 수 없습니다.");
        }
        places.add(place);
    }

    private static double requireCoordinate(double value, String fieldName) {
        if (!Double.isFinite(value) || value < MIN_COORDINATE || value > MAX_COORDINATE) {
            throw new IllegalArgumentException(fieldName + "는 0.0~1.0의 유한한 값이어야 합니다.");
        }
        return value;
    }
}
