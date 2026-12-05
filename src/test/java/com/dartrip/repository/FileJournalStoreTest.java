package com.dartrip.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileJournalStoreTest {
    @TempDir
    Path tempDir;

    @Test
    void savesAndRestoresRecentAndFavoriteCodesInOrder() {
        Path file = tempDir.resolve("nested/journal.properties");
        JournalStore.Snapshot snapshot = new JournalStore.Snapshot(
                List.of("4719033000", "1111053000"), List.of("1159062000"));

        new FileJournalStore(file).save(snapshot);

        assertEquals(snapshot, new FileJournalStore(file).load());
    }

    @Test
    void startsEmptyWhenNothingWasSavedYet() {
        assertEquals(JournalStore.Snapshot.EMPTY,
                new FileJournalStore(tempDir.resolve("missing.properties")).load());
    }

    @Test
    void ignoresBlankAndDuplicateEntriesInAHandEditedFile() throws IOException {
        Path file = tempDir.resolve("journal.properties");
        Files.writeString(file, "recent= A, ,B,A\nfavorites=\n", StandardCharsets.UTF_8);

        assertEquals(new JournalStore.Snapshot(List.of("A", "B"), List.of()), new FileJournalStore(file).load());
    }

    @Test
    void keepsRunningWhenTheFileCannotBeWritten() throws IOException {
        Path blocker = tempDir.resolve("not-a-directory");
        Files.writeString(blocker, "file", StandardCharsets.UTF_8);
        FileJournalStore store = new FileJournalStore(blocker.resolve("journal.properties"));

        store.save(new JournalStore.Snapshot(List.of("A"), List.of()));

        assertEquals(JournalStore.Snapshot.EMPTY, store.load());
    }
}
