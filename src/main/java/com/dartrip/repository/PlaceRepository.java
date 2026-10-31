package com.dartrip.repository;

import com.dartrip.model.*;
import java.util.List;

/** Current release intentionally supplies no fabricated POI records. */
public final class PlaceRepository {
    private PlaceRepository() { }
    public static List<Place> findByRegion(Region region) { return List.copyOf(region.getPlaces()); }
    public static List<Place> findByRegionAndCategory(Region region, Class<? extends Place> category) {
        return region.getPlaces().stream().filter(category::isInstance).toList();
    }
}
