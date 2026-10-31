package com.dartrip.util;

/** Maps normalized Region coordinates into aspect-ratio-preserving screen bounds. */
public final class MapCoordinateConverter {
    private MapCoordinateConverter() {
    }

    public static MapBounds fit(double viewportWidth, double viewportHeight,
            double sourceWidth, double sourceHeight) {
        if (!Double.isFinite(viewportWidth) || !Double.isFinite(viewportHeight)
                || !Double.isFinite(sourceWidth) || !Double.isFinite(sourceHeight)
                || viewportWidth <= 0 || viewportHeight <= 0 || sourceWidth <= 0 || sourceHeight <= 0) {
            throw new IllegalArgumentException("지도와 표시 영역의 크기는 양의 유한 값이어야 합니다.");
        }
        double scale = Math.min(viewportWidth / sourceWidth, viewportHeight / sourceHeight);
        double width = sourceWidth * scale;
        double height = sourceHeight * scale;
        return new MapBounds((viewportWidth - width) / 2, (viewportHeight - height) / 2, width, height);
    }

    public static Point toScreen(double normalizedX, double normalizedY, MapBounds bounds) {
        if (!Double.isFinite(normalizedX) || !Double.isFinite(normalizedY)
                || normalizedX < 0 || normalizedX > 1 || normalizedY < 0 || normalizedY > 1) {
            throw new IllegalArgumentException("좌표는 0.0~1.0 범위여야 합니다.");
        }
        return new Point(bounds.x() + normalizedX * bounds.width(),
                bounds.y() + normalizedY * bounds.height());
    }

    public record MapBounds(double x, double y, double width, double height) {
    }

    public record Point(double x, double y) {
    }
}
