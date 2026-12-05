package com.dartrip.model;

/** WGS84 위도·경도. 장소를 지도에 핀으로 표시할 때 쓴다. */
public record GeoPoint(double latitude, double longitude) {
    private static final double MAX_LATITUDE = 90;
    private static final double MAX_LONGITUDE = 180;

    public GeoPoint {
        if (!Double.isFinite(latitude) || Math.abs(latitude) > MAX_LATITUDE) {
            throw new IllegalArgumentException("latitude must be within ±90: " + latitude);
        }
        if (!Double.isFinite(longitude) || Math.abs(longitude) > MAX_LONGITUDE) {
            throw new IllegalArgumentException("longitude must be within ±180: " + longitude);
        }
    }
}
