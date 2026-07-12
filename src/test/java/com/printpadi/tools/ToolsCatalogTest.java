package com.printpadi.tools;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolsCatalogTest {

    @Test
    void elevenToolsPlusFeaturedStamp() {
        assertEquals(11, ToolsCatalog.TOOLS.size());
        assertTrue(ToolsCatalog.get("stamp").isFeatured());
        assertEquals(1, ToolsCatalog.featured().size());
        assertEquals(10, ToolsCatalog.nonFeatured().size());
    }

    @Test
    void chainExcludesCurrentSlug() {
        List<Map.Entry<String, ToolDef>> chain = ToolsCatalog.chainTools("pdf", "compress");
        assertFalse(chain.stream().anyMatch(e -> e.getKey().equals("compress")));
        assertTrue(chain.stream().anyMatch(e -> e.getKey().equals("stamp")));
    }

    @Test
    void lockedPdfOnlyUnlock() {
        List<Map.Entry<String, ToolDef>> chain = ToolsCatalog.chainTools("locked-pdf", "protect");
        assertEquals(1, chain.size());
        assertEquals("unlock", chain.get(0).getKey());
    }

    @Test
    void acceptExtension() {
        ToolDef compress = ToolsCatalog.get("compress");
        assertTrue(compress.acceptsExtension("pdf"));
        assertFalse(compress.acceptsExtension("png"));
        assertNotNull(ToolsCatalog.get("compress-image"));
        assertTrue(ToolsCatalog.get("compress-image").acceptsExtension("jpg"));
    }
}
