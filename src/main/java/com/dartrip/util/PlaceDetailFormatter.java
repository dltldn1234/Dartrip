package com.dartrip.util;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 장소 데이터의 원문 값을 화면에 보여 줄 문장으로 다듬는다.
 * OpenStreetMap 영문 태그(cuisine 등)를 한글로 바꾸고, 정보가 없는 자리표시 문구는 숨긴다.
 */
public final class PlaceDetailFormatter {
    private static final String TAG_SEPARATOR = ";";
    private static final String DISPLAY_SEPARATOR = " · ";
    /** 데이터를 가져올 때 값이 없으면 채워 넣은 문구. 화면에는 보여 주지 않는다. */
    private static final Set<String> PLACEHOLDERS = Set.of(
            "주소 정보 없음", "정보 없음", "OpenStreetMap 등록 정보", "음식점");
    private static final Map<String, String> TAG_LABELS = Map.ofEntries(
            Map.entry("korean", "한식"),
            Map.entry("korean_food", "한식"),
            Map.entry("regional", "향토 음식"),
            Map.entry("local", "향토 음식"),
            Map.entry("chinese", "중식"),
            Map.entry("japanese", "일식"),
            Map.entry("western", "양식"),
            Map.entry("international", "세계 음식"),
            Map.entry("asian", "아시아 음식"),
            Map.entry("american", "미국식"),
            Map.entry("italian", "이탈리아식"),
            Map.entry("french", "프랑스식"),
            Map.entry("spanish", "스페인식"),
            Map.entry("german", "독일식"),
            Map.entry("turkish", "튀르키예식"),
            Map.entry("mexican", "멕시코식"),
            Map.entry("vietnamese", "베트남식"),
            Map.entry("thai", "태국식"),
            Map.entry("indian", "인도식"),
            Map.entry("chicken", "치킨"),
            Map.entry("fried_chicken", "치킨"),
            Map.entry("burger", "버거"),
            Map.entry("pizza", "피자"),
            Map.entry("italian_pizza", "피자"),
            Map.entry("seafood", "해산물"),
            Map.entry("fish", "생선 요리"),
            Map.entry("sushi", "초밥"),
            Map.entry("blowfish", "복어 요리"),
            Map.entry("barbecue", "고기구이"),
            Map.entry("grill", "그릴 요리"),
            Map.entry("meat", "고기 요리"),
            Map.entry("beef", "소고기"),
            Map.entry("pork", "돼지고기"),
            Map.entry("duck", "오리 요리"),
            Map.entry("steak", "스테이크"),
            Map.entry("steak_house", "스테이크"),
            Map.entry("noodle", "국수"),
            Map.entry("noodles", "국수"),
            Map.entry("ramen", "라멘"),
            Map.entry("udon", "우동"),
            Map.entry("soba", "소바"),
            Map.entry("pasta", "파스타"),
            Map.entry("curry", "카레"),
            Map.entry("soup", "국·탕"),
            Map.entry("congee", "죽"),
            Map.entry("gimbap", "김밥"),
            Map.entry("tteokbokki", "떡볶이"),
            Map.entry("beef_bowl", "덮밥"),
            Map.entry("kebab", "케밥"),
            Map.entry("hot_dog", "핫도그"),
            Map.entry("sandwich", "샌드위치"),
            Map.entry("toast", "토스트"),
            Map.entry("bagel", "베이글"),
            Map.entry("salad", "샐러드"),
            Map.entry("brunch", "브런치"),
            Map.entry("breakfast", "아침 식사"),
            Map.entry("buffet", "뷔페"),
            Map.entry("diner", "식당"),
            Map.entry("fast_food", "패스트푸드"),
            Map.entry("friture", "튀김"),
            Map.entry("coffee_shop", "커피"),
            Map.entry("coffee", "커피"),
            Map.entry("cafe", "카페"),
            Map.entry("tea", "차"),
            Map.entry("bubble_tea", "버블티"),
            Map.entry("juice", "주스"),
            Map.entry("smoothie", "스무디"),
            Map.entry("dessert", "디저트"),
            Map.entry("cake", "케이크"),
            Map.entry("bread", "빵"),
            Map.entry("bakery", "베이커리"),
            Map.entry("donut", "도넛"),
            Map.entry("waffle", "와플"),
            Map.entry("pretzel", "프레첼"),
            Map.entry("ice_cream", "아이스크림"),
            Map.entry("frozen_yogurt", "프로즌 요거트"));

    private PlaceDetailFormatter() {
    }

    /**
     * 세미콜론으로 구분된 원문 상세 값을 " · "로 이은 한글 표시 문자열로 바꾼다.
     * 알 수 없는 영문 태그는 밑줄을 공백으로 바꿔 그대로 두고, 중복은 한 번만 보여 준다.
     *
     * @return 보여 줄 내용이 없으면 비어 있는 Optional
     */
    public static Optional<String> formatDetail(String rawDetail) {
        if (isPlaceholder(rawDetail)) {
            return Optional.empty();
        }
        Set<String> labels = new LinkedHashSet<>();
        for (String token : rawDetail.split(TAG_SEPARATOR)) {
            String trimmed = token.strip();
            if (!trimmed.isEmpty() && !PLACEHOLDERS.contains(trimmed)) {
                labels.add(translate(trimmed));
            }
        }
        return labels.isEmpty() ? Optional.empty() : Optional.of(String.join(DISPLAY_SEPARATOR, labels));
    }

    /** 자리표시 문구가 아닌 실제 값만 돌려준다. 주소·설명처럼 그대로 보여 줄 텍스트에 쓴다. */
    public static Optional<String> meaningfulText(String text) {
        return isPlaceholder(text) ? Optional.empty() : Optional.of(text.strip());
    }

    private static boolean isPlaceholder(String text) {
        return text == null || text.isBlank() || PLACEHOLDERS.contains(text.strip());
    }

    private static String translate(String token) {
        String key = token.toLowerCase(Locale.ROOT);
        String label = TAG_LABELS.get(key);
        if (label != null) {
            return label;
        }
        return token.replace('_', ' ');
    }
}
