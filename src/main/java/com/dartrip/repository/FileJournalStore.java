package com.dartrip.repository;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

/** 기록을 사용자 홈의 작은 properties 파일에 저장한다. */
public final class FileJournalStore implements JournalStore {
    private static final String RECENT_KEY = "recent";
    private static final String FAVORITES_KEY = "favorites";
    private static final String CODE_SEPARATOR = ",";
    private static final String COMMENT = "Dartrip trip journal";
    private static final System.Logger LOGGER = System.getLogger(FileJournalStore.class.getName());

    private final Path file;

    public FileJournalStore(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    /** {@code ~/.dartrip/journal.properties}에 저장하는 기본 저장소. */
    public static FileJournalStore inUserHome() {
        return new FileJournalStore(Path.of(System.getProperty("user.home"), ".dartrip", "journal.properties"));
    }

    @Override
    public Snapshot load() {
        if (!Files.isRegularFile(file)) {
            return Snapshot.EMPTY;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "여행 기록을 읽지 못해 빈 기록으로 시작합니다: " + file, exception);
            return Snapshot.EMPTY;
        }
        return new Snapshot(codes(properties, RECENT_KEY), codes(properties, FAVORITES_KEY));
    }

    @Override
    public void save(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        Properties properties = new Properties();
        properties.setProperty(RECENT_KEY, String.join(CODE_SEPARATOR, snapshot.recentCodes()));
        properties.setProperty(FAVORITES_KEY, String.join(CODE_SEPARATOR, snapshot.favoriteCodes()));
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                properties.store(writer, COMMENT);
            }
        } catch (IOException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "여행 기록을 저장하지 못했습니다: " + file, exception);
        }
    }

    private static List<String> codes(Properties properties, String key) {
        return Arrays.stream(properties.getProperty(key, "").split(CODE_SEPARATOR))
                .map(String::strip)
                .filter(code -> !code.isEmpty())
                .distinct()
                .toList();
    }
}
