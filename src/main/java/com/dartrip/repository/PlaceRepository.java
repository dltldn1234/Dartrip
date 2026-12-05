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
    private static final String PLACE_DATA_HEADER =
            "regionCode\tcategory\tname\taddress\tdescription\tdetail\tsource";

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
            if (!PLACE_DATA_HEADER.equals(header)) {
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
                if (fields.length != 7) {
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

    private static Place createPlace(String[] fields, int lineNumber) {
        String name = fields[2];
        String address = fields[3];
        String description = fields[4];
        String detail = fields[5];
        return switch (fields[1]) {
            case "TOURIST_SPOT" -> new TouristSpot(name, address, description, detail);
            case "RESTAURANT" -> new Restaurant(name, address, description, detail);
            case "CAFE" -> new Cafe(name, address, description, detail);
            case "ACTIVITY" -> new ActivitySpot(name, address, description, detail);
            default -> throw new IllegalStateException(
                    "Unknown recommendation place category at line " + lineNumber + ": " + fields[1]);
        };
    }
}
