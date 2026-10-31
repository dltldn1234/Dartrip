# Map data sources and licenses

## South Korea boundary

The map boundary in `src/main/resources/images/south-korea.svgpath` is derived from Natural Earth 10m Admin-0 Countries, v5.1.2, feature `ADM0_A3=KOR` (South Korea):

- Source data: https://raw.githubusercontent.com/nvkelso/natural-earth-vector/v5.1.2/geojson/ne_10m_admin_0_countries.geojson
- Natural Earth terms: https://www.naturalearthdata.com/about/terms-of-use/
- License: Natural Earth states its raster and vector map data are public domain and may be modified and redistributed.

The stored path is a derivative: coordinates were projected into a normalized equirectangular viewport, polygon islands below 0.8 square path units were omitted for legibility, and the remaining linework was simplified at 0.85 path units. Bounds are 124.613617°E–131.862522°E and 33.197577°N–38.624335°N. The path uses 1,000 × 1,000 source units and is scaled with a latitude-corrected aspect ratio in the UI.

## Regional marker coordinates

The Seoul, Busan, Gwangju, Yeosu, and Jeju markers use administrative-place coordinates returned by the OpenStreetMap Nominatim search API for the corresponding city names in South Korea. The coordinates are representative administrative-center locations, not individual attractions:

- Seoul: 126.9782914°E, 37.5666791°N
- Busan: 129.0752365°E, 35.1799528°N
- Gwangju: 126.8306362°E, 35.1558147°N
- Yeosu: 127.6598590°E, 34.7546257°N
- Jeju City: 126.5313902°E, 33.4998289°N

OpenStreetMap data is © OpenStreetMap contributors and available under the Open Database License (ODbL) 1.0. Copyright and license: https://www.openstreetmap.org/copyright. The application shows map attribution in the map view.

This map is a country outline and city-center locator, not a road map, navigational map, or source of attraction coordinates. Boundaries and city centers are generalized; the display is for travel-region selection only.
