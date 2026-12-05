package com.dartrip.repository;

import com.dartrip.model.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Loads source-tracked recommendations and provides region-scoped place queries. */
public final class PlaceRepository {

    private static final String PLACE_DATA_PATH = "/data/places.tsv";
    private static final String BASE_HEADER =
            "regionCode\tcategory\tname\taddress\tdescription\tdetail\tsource";
    /** 좌표 열이 붙은 현재 형식. 좌표가 없던 이전 형식도 계속 읽는다. */
    private static final String LOCATED_HEADER = BASE_HEADER + "\tlatitude\tlongitude";
    private static final int BASE_COLUMNS = 7;
    private static final int LOCATED_COLUMNS = 9;

    private PlaceRepository() {
    }

    public static int populate(List<Region> regions) {
        Objects.requireNonNull(regions, "regions");
        Map<String, Region> regionsByCode = new HashMap<>();
        for (Region region : regions) {
            Region nonNullRegion = Objects.requireNonNull(region, "region");
            if (regionsByCode.put(nonNullRegion.getCode(), nonNullRegion) != null) {
                throw new IllegalArgumentException("Region codes must be unique.");
            }
        }

        try (var input = Objects.requireNonNull(
                     PlaceRepository.class.getResourceAsStream(PLACE_DATA_PATH),
                     "Required recommendation place data is missing.");
                var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            int columns;
            if (LOCATED_HEADER.equals(header)) {
                columns = LOCATED_COLUMNS;
            } else if (BASE_HEADER.equals(header)) {
                columns = BASE_COLUMNS;
            } else {
                throw new IllegalStateException("Invalid recommendation place data header.");
            }

            int loadedCount = 0;
            int lineNumber = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.split("\\t", -1);
                if (fields.length != columns) {
                    throw new IllegalStateException("Invalid recommendation place row at line " + lineNumber);
                }
                Region region = regionsByCode.get(fields[0]);
                if (region == null) {
                    continue;
                }
                region.addPlace(createPlace(fields, lineNumber));
                loadedCount++;
            }
            return loadedCount;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read recommendation place data.", exception);
        }
    }

    public static List<Place> findByRegion(Region region) {
        return List.copyOf(Objects.requireNonNull(region, "region").getPlaces());
    }

    public static List<Place> findByRegionAndCategory(Region region, Class<? extends Place> category) {
        Objects.requireNonNull(category, "category");
        return findByRegion(region).stream().filter(category::isInstance).toList();
    }

    static Place createPlace(String[] fields, int lineNumber) {
        String name = fields[2];
        String address = fields[3];
        String description = fields[4];
        String detail = fields[5];
        GeoPoint location = fields.length == LOCATED_COLUMNS ? parseLocation(fields, lineNumber) : null;
        return switch (fields[1]) {
            case "TOURIST_SPOT" -> new TouristSpot(name, address, description, detail, location);
            case "RESTAURANT" -> new Restaurant(name, address, description, detail, location);
            case "CAFE" -> new Cafe(name, address, description, detail, location);
            case "ACTIVITY" -> new ActivitySpot(name, address, description, detail, location);
            default -> throw new IllegalStateException(
                    "Unknown recommendation place category at line " + lineNumber + ": " + fields[1]);
        };
    }

    /** 좌표 칸이 비어 있으면 위치 없음으로, 숫자가 아니거나 범위를 벗어나면 데이터 오류로 본다. */
    private static GeoPoint parseLocation(String[] fields, int lineNumber) {
        String latitude = fields[BASE_COLUMNS];
        String longitude = fields[BASE_COLUMNS + 1];
        if (latitude.isBlank() || longitude.isBlank()) {
            return null;
        }
        try {
            return new GeoPoint(Double.parseDouble(latitude), Double.parseDouble(longitude));
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Invalid place coordinate at line " + lineNumber, exception);
        }
    }
}
