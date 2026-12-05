package com.dartrip.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PlaceDetailFormatterTest {
    @Test
    void translatesOpenStreetMapTagsIntoKorean() {
        assertEquals(Optional.of("일식"), PlaceDetailFormatter.formatDetail("japanese"));
        assertEquals(Optional.of("커피"), PlaceDetailFormatter.formatDetail("Coffee_Shop"));
    }

    @Test
    void joinsMultipleTagsAndShowsDuplicatesOnce() {
        assertEquals(Optional.of("커피 · 도넛"),
                PlaceDetailFormatter.formatDetail("coffee_shop; donut;coffee"));
    }

    @Test
    void keepsKoreanDetailsAndReadableUnknownTags() {
        assertEquals(Optional.of("산·봉우리"), PlaceDetailFormatter.formatDetail("산·봉우리"));
        assertEquals(Optional.of("bubble waffle"), PlaceDetailFormatter.formatDetail("bubble_waffle"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "정보 없음", "음식점", " OpenStreetMap 등록 정보 ", "정보 없음;음식점"})
    void hidesMissingOrPlaceholderDetails(String rawDetail) {
        assertTrue(PlaceDetailFormatter.formatDetail(rawDetail).isEmpty());
    }

    @Test
    void meaningfulTextDropsPlaceholdersButKeepsRealValues() {
        assertTrue(PlaceDetailFormatter.meaningfulText("주소 정보 없음").isEmpty());
        assertTrue(PlaceDetailFormatter.meaningfulText(null).isEmpty());
        assertEquals(Optional.of("송파로 182"), PlaceDetailFormatter.meaningfulText(" 송파로 182 "));
    }
}
