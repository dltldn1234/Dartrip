package com.dartrip.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** 장소를 외부 지도 서비스에서 바로 찾아볼 수 있는 검색 링크를 만든다. */
public final class MapSearchLink {
    private static final String KAKAO_MAP_SEARCH = "https://map.kakao.com/?q=";
    private static final String FORM_SPACE = "+";
    private static final String URL_SPACE = "%20";

    private MapSearchLink() {
    }

    /**
     * 같은 이름의 장소가 전국에 많으므로 시·군·구 이름을 앞에 붙여 카카오맵에서 검색한다.
     *
     * @param areaName 검색 범위를 좁힐 지역명(예: "경상북도 상주시"). 비어 있으면 장소명만 쓴다.
     */
    public static String kakaoMap(String areaName, String placeName) {
        Objects.requireNonNull(placeName, "placeName");
        String query = areaName == null || areaName.isBlank()
                ? placeName.strip()
                : areaName.strip() + " " + placeName.strip();
        return KAKAO_MAP_SEARCH + URLEncoder.encode(query, StandardCharsets.UTF_8).replace(FORM_SPACE, URL_SPACE);
    }
}
