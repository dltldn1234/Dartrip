package com.dartrip.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PlacePolymorphismTest {
    @ParameterizedTest
    @MethodSource("recommendations")
    void dispatchesRecommendationThroughParentType(Place place, String expected) {
        assertEquals(expected, place.getRecommendationInfo());
    }

    @Test
    void exposesCategoryLabelAndRawDetailThroughParentType() {
        List<Place> places = recommendations().map(arguments -> (Place) arguments.get()[0]).toList();

        assertEquals(List.of("관광지", "맛집", "카페", "놀거리"),
                places.stream().map(Place::getCategoryLabel).toList());
        assertEquals(List.of("공원", "비빔밥", "직접 볶은 커피", "도자기"),
                places.stream().map(Place::getDetail).toList());
    }

    @Test
    void regionManagesAllPlaceTypesAndDispatchesTheirRecommendations() {
        Region region = new Region("서울", 0.5, 0.5);
        List<Place> places = recommendations().map(arguments -> (Place) arguments.get()[0]).toList();
        List<String> expected = recommendations().map(arguments -> (String) arguments.get()[1]).toList();

        for (Place place : places) {
            region.addPlace(place);
        }

        assertEquals(places, region.getPlaces());
        assertEquals(expected, region.getPlaces().stream().map(Place::getRecommendationInfo).toList());
        assertEquals(4L, region.getPlaces().stream().map(Place::getRecommendationInfo).distinct().count());
    }

    private static Stream<Arguments> recommendations() {
        // 가상의 최소 데이터이며 실제 추천 장소나 지도 좌표를 의미하지 않는다.
        return Stream.of(
                Arguments.of(new TouristSpot("테스트 공원", "테스트 주소", "산책 공간", "공원"),
                        "관광지: 테스트 공원 | 유형: 공원"),
                Arguments.of(new Restaurant("테스트 식당", "테스트 주소", "식사 공간", "비빔밥"),
                        "맛집: 테스트 식당 | 대표 메뉴: 비빔밥"),
                Arguments.of(new Cafe("테스트 카페", "테스트 주소", "휴식 공간", "직접 볶은 커피"),
                        "카페: 테스트 카페 | 특징: 직접 볶은 커피"),
                Arguments.of(new ActivitySpot("테스트 체험장", "테스트 주소", "체험 공간", "도자기"),
                        "놀거리: 테스트 체험장 | 체험 종류: 도자기"));
    }
}
