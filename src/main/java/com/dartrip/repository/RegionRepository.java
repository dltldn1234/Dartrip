package com.dartrip.repository;

import com.dartrip.model.Region;
import com.dartrip.util.KoreaMapProjection;
import com.dartrip.util.MapCoordinateConverter.Point;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/** 전국 행정동 경계 자료와 대응하는 여행 가능 지역 데이터 제공자. */
public final class RegionRepository {
    private static final String REGION_DATA_PATH = "/data/korea-administrative-regions.tsv";
    private static final List<Region> DEFAULT_REGIONS = loadDefaultRegions();

    private RegionRepository() {
    }

    public static List<Region> defaultRegions() {
        return DEFAULT_REGIONS;
    }

    private static List<Region> loadDefaultRegions() {
        try (var input = Objects.requireNonNull(
                     RegionRepository.class.getResourceAsStream(REGION_DATA_PATH),
                     "Required nationwide administrative region data is missing.");
                var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            return reader.lines().map(RegionRepository::parseRegion).toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read nationwide administrative region data.", exception);
        }
    }

    private static Region parseRegion(String line) {
        String[] fields = line.split("\\t", -1);
        if (fields.length != 4) {
            throw new IllegalStateException("Invalid administrative region row: " + line);
        }
        String code = fields[0];
        String name = fields[1];
        double longitude = Double.parseDouble(fields[2]);
        double latitude = Double.parseDouble(fields[3]);
        Point normalized = KoreaMapProjection.toNormalized(longitude, latitude);
        return new Region(name, code, normalized.x(), normalized.y());
    }
}
