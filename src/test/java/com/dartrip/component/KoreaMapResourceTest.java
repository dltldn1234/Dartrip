package com.dartrip.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class KoreaMapResourceTest {
    @Test
    void packagesAllAdministrativeRegionBoundariesAndLeafletAssets() throws IOException {
        try (var input = KoreaMapResourceTest.class.getResourceAsStream(
                "/data/korea-administrative-boundaries.geojson")) {
            assertNotNull(input, "전국 행정구역 경계가 런타임 리소스에 포함되어야 한다.");
            String geoJson = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(3558L, geoJson.split("\"adm_cd2\"", -1).length - 1);
            assertTrue(geoJson.contains("서울특별시 종로구 사직동"));
            assertTrue(geoJson.contains("전남광주통합특별시"));
        }

        assertNotNull(KoreaMapResourceTest.class.getResourceAsStream(
                "/maps/leaflet/leaflet.js"));
        assertNotNull(KoreaMapResourceTest.class.getResourceAsStream(
                "/maps/leaflet/leaflet.css"));
        assertNotNull(KoreaMapResourceTest.class.getResourceAsStream("/maps/map.html"));
    }

    @Test
    void packagesSouthKoreaOutlineForMaskingAreasOutsideTheCountry() throws IOException {
        try (var input = KoreaMapResourceTest.class.getResourceAsStream("/data/korea-outline.geojson")) {
            assertNotNull(input, "대한민국 바깥을 가릴 전국 외곽선이 런타임 리소스에 포함되어야 한다.");
            String outline = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(outline.contains("\"type\":\"MultiPolygon\""));
            assertTrue(outline.contains("SGIS"), "원자료 출처 표시를 유지해야 한다.");
        }
        try (var input = KoreaMapResourceTest.class.getResourceAsStream("/maps/map.html")) {
            String mapHtml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(mapHtml.contains("window.setCountryOutline"));
        }
    }

    @Test
    void packagesStreetMapAttributionAndAdministrativeSelectionHooks() throws IOException {
        try (var input = KoreaMapResourceTest.class.getResourceAsStream("/maps/map.html")) {
            assertNotNull(input, "Interactive nationwide map template must be packaged.");
            String mapHtml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(mapHtml.contains("https://tile.openstreetmap.org/{z}/{x}/{y}.png"));
            assertTrue(mapHtml.contains("OpenStreetMap contributors"));
            assertTrue(mapHtml.contains("window.setAdministrativeRegions"));
            assertTrue(mapHtml.contains("regionsByCode.set(code, feature)"));
            assertTrue(mapHtml.contains("window.highlightRegion"));
            assertTrue(mapHtml.contains("window.targetForRegion"));
        }
    }

    @Test
    void rendersOnlyTheSelectedAdministrativeRegionOnTheFixedMap() throws IOException {
        try (var input = KoreaMapResourceTest.class.getResourceAsStream("/maps/map.html")) {
            assertNotNull(input, "Interactive nationwide map template must be packaged.");
            String mapHtml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(mapHtml.contains("regionsByCode.set(code, feature)"));
            assertTrue(mapHtml.contains("L.geoJSON(feature, {"));
            assertTrue(mapHtml.contains("map.fitBounds(nationalBounds"));
            assertTrue(!mapHtml.contains("L.geoJSON(data, {"));
        }
    }

    @Test
    void packagedMapContainsClosedSouthKoreaBoundaryPaths() throws IOException {
        try (var input = KoreaMapResourceTest.class.getResourceAsStream("/images/south-korea.svgpath")) {
            assertTrue(input != null, "Natural Earth map path must be packaged.");
            String path = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(52L, path.lines().filter(line -> line.startsWith("M ")).count());
            assertEquals(52L, path.lines().filter(line -> line.endsWith(" Z")).count());
            assertTrue(path.contains("L "));
            assertTrue(!path.toLowerCase().contains("nan"));
            assertTrue(!path.toLowerCase().contains("infinity"));
        }
    }
}
