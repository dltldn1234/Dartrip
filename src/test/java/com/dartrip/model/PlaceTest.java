package com.dartrip.model;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PlaceTest {
    @Test
    void initializesCommonAndSpecificFieldsWithStrippedText() {
        TouristSpot touristSpot = new TouristSpot(" 관광지 ", " 주소 ", " 설명 ", " 공원 ");
        Restaurant restaurant = new Restaurant(" 식당 ", " 주소 ", " 설명 ", " 국수 ");
        Cafe cafe = new Cafe(" 카페 ", " 주소 ", " 설명 ", " 전망 ");
        ActivitySpot activitySpot = new ActivitySpot(" 체험장 ", " 주소 ", " 설명 ", " 카약 ");

        List<Place> places = List.of(touristSpot, restaurant, cafe, activitySpot);
        assertEquals(List.of("관광지", "식당", "카페", "체험장"),
                places.stream().map(Place::getName).toList());
        for (Place place : places) {
            assertEquals("주소", place.getAddress());
            assertEquals("설명", place.getDescription());
        }
        assertEquals("공원", touristSpot.getAttractionType());
        assertEquals("국수", restaurant.getSignatureMenu());
        assertEquals("전망", cafe.getSpecialty());
        assertEquals("카약", activitySpot.getActivityType());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n", "\u2003"})
    void rejectsMissingTextInEveryFieldOfEveryPlaceType(String invalid) {
        for (Function<String[], Place> constructor : constructors()) {
            for (int field = 0; field < 4; field++) {
                String[] values = {"이름", "주소", "설명", "유형별 정보"};
                values[field] = invalid;
                assertThrows(IllegalArgumentException.class, () -> constructor.apply(values));
            }
        }
    }

    @Test
    void definesAbstractRecommendationContract() throws NoSuchMethodException {
        assertTrue(Modifier.isAbstract(Place.class.getModifiers()));
        var method = Place.class.getDeclaredMethod("getRecommendationInfo");
        assertTrue(Modifier.isPublic(method.getModifiers()));
        assertTrue(Modifier.isAbstract(method.getModifiers()));
        assertEquals(String.class, method.getReturnType());
    }

    @ParameterizedTest
    @MethodSource("modelTypes")
    void keepsModelFieldsPrivateAndFinalAndExposesNoSetters(Class<?> type) {
        for (var field : type.getDeclaredFields()) {
            assertTrue(Modifier.isPrivate(field.getModifiers()), field.getName());
            assertTrue(Modifier.isFinal(field.getModifiers()), field.getName());
        }
        assertTrue(Stream.of(type.getMethods()).noneMatch(method -> method.getName().startsWith("set")));
    }

    private static Stream<Class<?>> modelTypes() {
        return Stream.of(Region.class, Place.class, TouristSpot.class,
                Restaurant.class, Cafe.class, ActivitySpot.class);
    }

    private static List<Function<String[], Place>> constructors() {
        return List.of(
                values -> new TouristSpot(values[0], values[1], values[2], values[3]),
                values -> new Restaurant(values[0], values[1], values[2], values[3]),
                values -> new Cafe(values[0], values[1], values[2], values[3]),
                values -> new ActivitySpot(values[0], values[1], values[2], values[3]));
    }
}
