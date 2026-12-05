package com.dartrip.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dartrip.repository.JournalStore;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TripJournalTest {
    /** 마지막으로 저장된 기록을 기억하는 메모리 저장소. */
    private static final class MemoryStore implements JournalStore {
        private Snapshot saved;
        private int saveCount;

        MemoryStore(Snapshot initial) {
            saved = initial;
        }

        @Override
        public Snapshot load() {
            return saved;
        }

        @Override
        public void save(Snapshot snapshot) {
            saved = snapshot;
            saveCount++;
        }
    }

    @Test
    void revisitingMovesARegionToTheFrontWithoutDuplicates() {
        MemoryStore store = new MemoryStore(JournalStore.Snapshot.EMPTY);
        TripJournal journal = new TripJournal(store);

        journal.recordVisit("A");
        journal.recordVisit("B");
        journal.recordVisit("A");

        assertEquals(List.of("A", "B"), journal.recentCodes());
        assertEquals(List.of("A", "B"), store.saved.recentCodes());
        assertEquals(3, store.saveCount);
    }

    @Test
    void keepsOnlyTheMostRecentRegionsUpToTheLimit() {
        TripJournal journal = new TripJournal(new MemoryStore(JournalStore.Snapshot.EMPTY));
        int visits = TripJournal.RECENT_LIMIT + 2;
        IntStream.range(0, visits).forEach(index -> journal.recordVisit("R" + index));

        assertEquals(TripJournal.RECENT_LIMIT, journal.recentCodes().size());
        assertEquals("R" + (visits - 1), journal.recentCodes().get(0));
        assertFalse(journal.recentCodes().contains("R0"));
    }

    @Test
    void togglingFavoriteAddsThenRemovesAndPersists() {
        MemoryStore store = new MemoryStore(JournalStore.Snapshot.EMPTY);
        TripJournal journal = new TripJournal(store);

        assertTrue(journal.toggleFavorite("A"));
        assertTrue(journal.isFavorite("A"));
        assertEquals(List.of("A"), store.saved.favoriteCodes());

        assertFalse(journal.toggleFavorite("A"));
        assertFalse(journal.isFavorite("A"));
        assertEquals(List.of(), store.saved.favoriteCodes());
    }

    @Test
    void restoresSavedRecordsAndTrimsAnOversizedHistory() {
        List<String> stored = IntStream.range(0, TripJournal.RECENT_LIMIT + 3).mapToObj(index -> "R" + index).toList();
        TripJournal journal = new TripJournal(new MemoryStore(
                new JournalStore.Snapshot(stored, List.of("F1", "F2"))));

        assertEquals(stored.subList(0, TripJournal.RECENT_LIMIT), journal.recentCodes());
        assertEquals(List.of("F1", "F2"), journal.favoriteCodes());
    }

    @Test
    void rejectsBlankRegionCodes() {
        TripJournal journal = new TripJournal(new MemoryStore(JournalStore.Snapshot.EMPTY));
        assertThrows(IllegalArgumentException.class, () -> journal.recordVisit(" "));
        assertThrows(IllegalArgumentException.class, () -> journal.toggleFavorite(null));
    }
}
