package com.dartrip.repository;

import java.util.List;
import java.util.Objects;

/** 최근 꽂힌 지역과 찜한 지역의 행정동 코드 목록을 읽고 쓰는 저장소. */
public interface JournalStore {
    /** 저장된 기록. 없거나 읽을 수 없으면 빈 기록을 돌려준다. */
    Snapshot load();

    /** 기록을 저장한다. 실패해도 예외를 던지지 않고 앱은 메모리 기록으로 계속 동작한다. */
    void save(Snapshot snapshot);

    /** 최근 순서의 지역 코드와 찜한 순서의 지역 코드. */
    record Snapshot(List<String> recentCodes, List<String> favoriteCodes) {
        public static final Snapshot EMPTY = new Snapshot(List.of(), List.of());

        public Snapshot {
            recentCodes = List.copyOf(Objects.requireNonNull(recentCodes, "recentCodes"));
            favoriteCodes = List.copyOf(Objects.requireNonNull(favoriteCodes, "favoriteCodes"));
        }
    }
}
