package com.printpadi.storage;

import java.io.InputStream;

/**
 * Storage abstraction for customer artwork — the Java equivalent of Django's
 * {@code default_storage}. Files never live inside the webapp: an implementation
 * writes to Cloudflare R2 in production or a local directory in dev.
 *
 * <p>Keys are storage-relative paths, matching the Django layout ported from
 * {@code printing/drafts.py} ({@code drafts/<uuid><ext>}) and
 * {@code printing/models.job_upload_path} ({@code orders/<reference>/<name>}).
 */
public interface FileStorage {

    /**
     * Save {@code content} under a fresh, collision-free key inside {@code prefix},
     * preserving the extension of {@code filename}. Mirrors
     * {@code default_storage.save("drafts/<uuid><ext>", file)}.
     *
     * @return the full storage key the bytes were written to
     */
    String save(String prefix, String filename, byte[] content);

    /**
     * Save {@code content} at an exact key, overwriting any existing object.
     * Used for the deterministic {@code orders/<reference>/<name>} job layout.
     *
     * @return {@code key}
     */
    String saveAt(String key, byte[] content);

    /** Read the whole object at {@code key} into memory. */
    byte[] read(String key);

    /** Open a stream to the object at {@code key} (caller closes). */
    InputStream open(String key);

    /** Delete the object at {@code key}; silently ignores a missing object. */
    void delete(String key);

    /** Whether an object exists at {@code key}. */
    boolean exists(String key);
}
