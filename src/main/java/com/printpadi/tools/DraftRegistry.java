package com.printpadi.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Pure in-memory/temp-file draft registry used by unit tests and as a fallback
 * mental model of {@code printing.drafts}. Runtime tool chaining uses
 * {@link com.printpadi.web.DraftStore} (shared with the print flow) so
 * "Print this document" sees the same session drafts.
 */
public class DraftRegistry {

    private final List<SessionDraft> drafts = new ArrayList<>();
    private final Path dir;

    public DraftRegistry() {
        this(Path.of(System.getProperty("java.io.tmpdir"), "printpadi-drafts"));
    }

    public DraftRegistry(Path dir) {
        this.dir = dir;
    }

    public int add(byte[] data, String originalName, int pageCount) throws IOException {
        if (data == null) {
            throw new IllegalArgumentException("data");
        }
        String name = originalName == null || originalName.isBlank() ? "result.bin" : originalName;
        String ext = extensionOf(name);
        if (ext.isEmpty()) {
            ext = ".bin";
        }
        Files.createDirectories(dir);
        Path file = dir.resolve(UUID.randomUUID().toString().replace("-", "") + ext);
        Files.write(file, data);
        drafts.add(new SessionDraft(file.toAbsolutePath().toString(), name, pageCount));
        return drafts.size() - 1;
    }

    public List<SessionDraft> getDrafts() {
        return Collections.unmodifiableList(drafts);
    }

    public SessionDraft get(int index) {
        if (index < 0 || index >= drafts.size()) {
            return null;
        }
        return drafts.get(index);
    }

    public byte[] readBytes(int index) throws IOException {
        SessionDraft d = get(index);
        if (d == null) {
            return null;
        }
        Path p = Path.of(d.getPath());
        if (!Files.isRegularFile(p)) {
            return null;
        }
        return Files.readAllBytes(p);
    }

    public int size() {
        return drafts.size();
    }

    public void clear(boolean deleteFiles) {
        if (deleteFiles) {
            for (SessionDraft d : drafts) {
                try {
                    Files.deleteIfExists(Path.of(d.getPath()));
                } catch (IOException ignored) {
                    // best-effort
                }
            }
        }
        drafts.clear();
    }

    public static String extensionOf(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return name.substring(dot).toLowerCase();
    }
}
