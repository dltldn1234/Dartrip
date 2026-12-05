package com.dartrip.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MapSearchLinkTest {
    private static final String PREFIX = "https://map.kakao.com/?q=";

    @Test
    void searchesThePlaceWithinItsDistrictOnKakaoMap() {
        String link = MapSearchLink.kakaoMap("경상북도 상주시", "경천대관광지");

        assertEquals(PREFIX, link.substring(0, PREFIX.length()));
        assertEquals("경상북도 상주시 경천대관광지", decodedQuery(link));
    }

    @Test
    void encodesSpacesAndSymbolsSoTheLinkIsAValidUri() {
        String link = MapSearchLink.kakaoMap(" 서울특별시 종로구 ", "카페 & 베이커리 #1");

        URI.create(link);
        assertEquals(-1, link.indexOf(' '));
        assertEquals(-1, link.indexOf('+'));
        assertEquals("서울특별시 종로구 카페 & 베이커리 #1", decodedQuery(link));
    }

    @Test
    void fallsBackToPlaceNameWithoutArea() {
        assertEquals("계방산", decodedQuery(MapSearchLink.kakaoMap("  ", "계방산")));
        assertEquals("계방산", decodedQuery(MapSearchLink.kakaoMap(null, "계방산")));
        assertThrows(NullPointerException.class, () -> MapSearchLink.kakaoMap("상주시", null));
    }

    private static String decodedQuery(String link) {
        return URLDecoder.decode(link.substring(PREFIX.length()), StandardCharsets.UTF_8);
    }
}
