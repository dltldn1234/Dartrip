package com.dartrip.util;

import com.dartrip.util.MapCoordinateConverter.Point;

/** Equirectangular projection for the pinned Natural Earth South Korea map bounds. */
public final class KoreaMapProjection {
    private static final double MIN_LONGITUDE = 124.613617;
    private static final double MAX_LONGITUDE = 131.862522;
    private static final double MIN_LATITUDE = 33.197577;
    private static final double MAX_LATITUDE = 38.624335;

    private KoreaMapProjection() {
    }

    public static Point toNormalized(double longitude, double latitude) {
        if (!Double.isFinite(longitude) || !Double.isFinite(latitude)
                || longitude < MIN_LONGITUDE || longitude > MAX_LONGITUDE
                || latitude < MIN_LATITUDE || latitude > MAX_LATITUDE) {
            throw new IllegalArgumentException("좌표가 대한민국 지도 경계 밖에 있습니다.");
        }
        double x = (longitude - MIN_LONGITUDE) / (MAX_LONGITUDE - MIN_LONGITUDE);
        double y = (MAX_LATITUDE - latitude) / (MAX_LATITUDE - MIN_LATITUDE);
        return new Point(x, y);
    }

    public static Point toGeographic(double normalizedX, double normalizedY) {
        if (!Double.isFinite(normalizedX) || !Double.isFinite(normalizedY)
                || normalizedX < 0 || normalizedX > 1 || normalizedY < 0 || normalizedY > 1) {
            throw new IllegalArgumentException("좌표는 0.0~1.0 범위여야 합니다.");
        }
        double longitude = MIN_LONGITUDE + normalizedX * (MAX_LONGITUDE - MIN_LONGITUDE);
        double latitude = MAX_LATITUDE - normalizedY * (MAX_LATITUDE - MIN_LATITUDE);
        return new Point(longitude, latitude);
    }

    public static double aspectRatio() {
        double longitudeSpan = MAX_LONGITUDE - MIN_LONGITUDE;
        double latitudeSpan = MAX_LATITUDE - MIN_LATITUDE;
        double meanLatitudeRadians = Math.toRadians((MIN_LATITUDE + MAX_LATITUDE) / 2.0);
        return longitudeSpan * Math.cos(meanLatitudeRadians) / latitudeSpan;
    }
}
