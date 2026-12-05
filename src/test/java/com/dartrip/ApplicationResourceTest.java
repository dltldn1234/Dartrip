package com.dartrip;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ApplicationResourceTest {
    @Test
    void applicationStylesheetIsPackagedAndReadable() throws IOException {
        // GUI를 시작하지 않고 배포 리소스 누락을 검출한다.
        try (var stylesheet = MainApp.class.getResourceAsStream("/styles/application.css")) {
            assertNotNull(stylesheet, "기본 화면 CSS가 런타임 classpath에 포함되어야 한다.");
            String css = new String(stylesheet.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(css.contains(".result-subtitle"));
            assertTrue(css.contains(".recommendation-scroll"));
            assertTrue(css.contains(".section-title"));
            assertTrue(css.contains(".place-card"));
            assertTrue(css.contains(".map-attribution"));
            assertTrue(css.contains(".brand-label"));
            assertTrue(css.contains(".result-title"));
            assertTrue(css.contains(".throw-button"));
        }
    }
}
