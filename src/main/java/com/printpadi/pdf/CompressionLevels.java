package com.printpadi.pdf;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Compression presets matching Django {@code tools.pdf_ops.COMPRESSION_LEVELS}:
 * (JPEG quality, longest image side in px).
 */
public final class CompressionLevels {

    public static final String LIGHT = "light";
    public static final String BALANCED = "balanced";
    public static final String STRONG = "strong";
    public static final String DEFAULT = BALANCED;

    /** Immutable map: level name → [jpegQuality 0–100, maxLongestSidePx]. */
    public static final Map<String, int[]> LEVELS;

    static {
        Map<String, int[]> m = new LinkedHashMap<>();
        m.put(LIGHT, new int[]{85, 1800});
        m.put(BALANCED, new int[]{70, 1300});
        m.put(STRONG, new int[]{50, 950});
        LEVELS = Collections.unmodifiableMap(m);
    }

    private CompressionLevels() {
    }

    /**
     * Resolve a level name; unknown/null falls back to {@link #DEFAULT} (balanced),
     * matching Django {@code COMPRESSION_LEVELS.get(level, COMPRESSION_LEVELS["balanced"])}.
     */
    public static int[] resolve(String level) {
        if (level == null) {
            return LEVELS.get(DEFAULT);
        }
        int[] params = LEVELS.get(level);
        return params != null ? params : LEVELS.get(DEFAULT);
    }
}
