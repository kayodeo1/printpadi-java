package com.printpadi.tools;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the pure {@link DraftRegistry} (session draft bookkeeping).
 * Runtime wiring goes through {@link DraftStore} → {@code web.DraftStore}.
 */
class DraftStoreTest {

    private final DraftRegistry store = new DraftRegistry();

    @AfterEach
    void cleanup() {
        store.clear(true);
    }

    @Test
    void addAndReadRoundTrip() throws Exception {
        byte[] data = "hello-pdf".getBytes(StandardCharsets.UTF_8);
        int idx = store.add(data, "merged.pdf", 3);
        assertEquals(0, idx);
        assertEquals(1, store.size());

        SessionDraft d = store.get(0);
        assertNotNull(d);
        assertEquals("merged.pdf", d.getName());
        assertEquals(3, d.getPages());
        assertTrue(Files.isRegularFile(Path.of(d.getPath())));
        assertArrayEquals(data, store.readBytes(0));
    }

    @Test
    void multipleDraftsPreserveOrder() throws Exception {
        store.add(new byte[] {1}, "a.pdf", 1);
        store.add(new byte[] {2}, "b.pdf", 2);
        assertEquals(2, store.size());
        assertEquals("a.pdf", store.get(0).getName());
        assertEquals("b.pdf", store.get(1).getName());
        assertEquals(1, store.get(0).getPages());
    }

    @Test
    void getOutOfRangeReturnsNull() {
        assertNull(store.get(-1));
        assertNull(store.get(0));
        assertNull(store.get(99));
    }

    @Test
    void clearDeletesFiles() throws Exception {
        int idx = store.add(new byte[] {9}, "x.pdf", 1);
        Path path = Path.of(store.get(idx).getPath());
        assertTrue(Files.exists(path));
        store.clear(true);
        assertEquals(0, store.size());
        assertTrue(Files.notExists(path));
    }

    @Test
    void extensionHelper() {
        assertEquals(".pdf", DraftRegistry.extensionOf("doc.PDF").toLowerCase());
        assertEquals("", DraftRegistry.extensionOf("noext"));
    }
}
