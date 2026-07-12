package com.printpadi.storage;

import java.util.Locale;
import java.util.UUID;

/**
 * Key-layout helpers shared by the storage implementations, ported from the Django
 * app so R2 objects land in exactly the same places.
 */
public final class StorageKeys {

    private StorageKeys() {
    }

    /** Lower-cased extension including the dot, or {@code .pdf} when absent. */
    public static String extensionOf(String filename) {
        if (filename == null) {
            return ".pdf";
        }
        int slash = Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\'));
        String base = slash >= 0 ? filename.substring(slash + 1) : filename;
        int dot = base.lastIndexOf('.');
        if (dot <= 0 || dot == base.length() - 1) {
            return ".pdf";
        }
        return base.substring(dot).toLowerCase(Locale.ROOT);
    }

    /** Filename without its extension, path-stripped. Port of {@code Path(name).stem}. */
    public static String stemOf(String filename) {
        if (filename == null) {
            return "file";
        }
        int slash = Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\'));
        String base = slash >= 0 ? filename.substring(slash + 1) : filename;
        int dot = base.lastIndexOf('.');
        String stem = dot > 0 ? base.substring(0, dot) : base;
        return stem.isBlank() ? "file" : stem;
    }

    /** {@code <prefix>/<uuid><ext>} — collision-free key preserving the extension. */
    public static String uuidKey(String prefix, String filename) {
        String base = prefix.endsWith("/") ? prefix.substring(0, prefix.length() - 1) : prefix;
        return base + "/" + UUID.randomUUID().toString().replace("-", "") + extensionOf(filename);
    }

    /** {@code drafts/<uuid><ext>} — port of drafts.add_draft's key. */
    public static String draftKey(String filename) {
        return uuidKey("drafts", filename);
    }

    /** {@code orders/<reference>/<stem><ext>} — port of models.job_upload_path. */
    public static String jobKey(String reference, String originalFilename, String storedExt) {
        String ext = storedExt != null && !storedExt.isBlank() ? storedExt : ".pdf";
        if (!ext.startsWith(".")) {
            ext = "." + ext;
        }
        return "orders/" + reference + "/" + stemOf(originalFilename) + ext;
    }
}
