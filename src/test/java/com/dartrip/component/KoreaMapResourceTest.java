package com.dartrip.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class KoreaMapResourceTest {
    @Test
    void packagedMapContainsClosedSouthKoreaBoundaryPaths() throws IOException {
        try (var input = KoreaMapResourceTest.class.getResourceAsStream("/images/south-korea.svgpath")) {
            assertTrue(input != null, "Natural Earth map path must be packaged.");
            String path = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(52L, path.lines().filter(line -> line.startsWith("M ")).count());
            assertEquals(52L, path.lines().filter(line -> line.endsWith(" Z")).count());
            assertTrue(path.contains("L "));
            assertTrue(!path.toLowerCase().contains("nan"));
            assertTrue(!path.toLowerCase().contains("infinity"));
        }
    }
}
