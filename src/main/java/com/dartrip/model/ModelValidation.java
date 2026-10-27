package com.dartrip.model;

/** 모델 간 동일한 문자열 검증 정책을 공유하며 외부 API로 노출하지 않는다. */
final class ModelValidation {
    private ModelValidation() {
    }

    static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + "은(는) 비어 있을 수 없습니다.");
        }
        return value.strip();
    }
}
