package com.dartrip.service;

import com.dartrip.repository.JournalStore;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 최근 꽂힌 지역과 찜한 지역을 관리한다. 바뀔 때마다 저장소에 저장한다.
 * 지역은 행정동 코드로 다루며, 화면 표시에 필요한 지역 객체로 바꾸는 일은 호출하는 쪽이 맡는다.
 */
public final class TripJournal {
    /** 기억하는 최근 지역 수. */
    public static final int RECENT_LIMIT = 6;

    private final JournalStore store;
    private final List<String> recentCodes;
    private final Set<String> favoriteCodes;

    public TripJournal(JournalStore store) {
        this.store = Objects.requireNonNull(store, "store");
        JournalStore.Snapshot snapshot = store.load();
        recentCodes = new ArrayList<>(snapshot.recentCodes().stream().distinct().limit(RECENT_LIMIT).toList());
        favoriteCodes = new LinkedHashSet<>(snapshot.favoriteCodes());
    }

    /** 방문한 지역을 맨 앞으로 올리고, 한도를 넘는 가장 오래된 지역은 지운다. */
    public void recordVisit(String regionCode) {
        requireCode(regionCode);
        recentCodes.remove(regionCode);
        recentCodes.add(0, regionCode);
        while (recentCodes.size() > RECENT_LIMIT) {
            recentCodes.remove(recentCodes.size() - 1);
        }
        save();
    }

    /** @return 바뀐 뒤 찜 상태 */
    public boolean toggleFavorite(String regionCode) {
        requireCode(regionCode);
        boolean nowFavorite;
        if (favoriteCodes.contains(regionCode)) {
            favoriteCodes.remove(regionCode);
            nowFavorite = false;
        } else {
            favoriteCodes.add(regionCode);
            nowFavorite = true;
        }
        save();
        return nowFavorite;
    }

    public boolean isFavorite(String regionCode) {
        return favoriteCodes.contains(regionCode);
    }

    /** 가장 최근에 방문한 순서. */
    public List<String> recentCodes() {
        return List.copyOf(recentCodes);
    }

    /** 찜한 순서. */
    public List<String> favoriteCodes() {
        return List.copyOf(favoriteCodes);
    }

    private void save() {
        store.save(new JournalStore.Snapshot(recentCodes, List.copyOf(favoriteCodes)));
    }

    private static void requireCode(String regionCode) {
        if (regionCode == null || regionCode.isBlank()) {
            throw new IllegalArgumentException("regionCode must not be blank");
        }
    }
}
