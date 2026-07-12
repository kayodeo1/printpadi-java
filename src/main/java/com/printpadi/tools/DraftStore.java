package com.printpadi.tools;

import com.printpadi.storage.FileStorage;
import com.printpadi.web.Draft;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Inject;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;

/**
 * Tools-facing facade over the shared session draft list.
 * <p>
 * Django keeps a single {@code print_drafts} session key used by both the PDF
 * tools and the print flow. The web agent owns the CDI {@code @Named("draftStore")}
 * bean ({@link com.printpadi.web.DraftStore}); this class injects that bean by
 * type and adapts it for tool chaining / download endpoints without a second
 * {@code @Named} collision.
 */
@SessionScoped
public class DraftStore implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private com.printpadi.web.DraftStore shared;

    @Inject
    private FileStorage fileStorage;

    /**
     * Persist bytes via FileStorage and append a draft entry.
     *
     * @return the new draft's index (0-based)
     */
    public int add(byte[] data, String originalName, int pageCount) {
        String name = originalName == null || originalName.isBlank() ? "result.bin" : originalName;
        String ext = DraftRegistry.extensionOf(name);
        if (ext.isEmpty()) {
            ext = ".bin";
        }
        shared.addDraft(data, name, pageCount, ext);
        return shared.getDrafts().size() - 1;
    }

    public List<Draft> getDrafts() {
        return shared.getDrafts();
    }

    public Draft get(int index) {
        List<Draft> list = shared.getDrafts();
        if (index < 0 || index >= list.size()) {
            return null;
        }
        return list.get(index);
    }

    public byte[] readBytes(int index) throws IOException {
        Draft d = get(index);
        if (d == null || d.getKey() == null) {
            return null;
        }
        if (!fileStorage.exists(d.getKey())) {
            return null;
        }
        return fileStorage.read(d.getKey());
    }

    public int size() {
        return shared.getDrafts().size();
    }

    /** Extension of a filename including the leading dot (lowercase). */
    public static String extensionOf(String name) {
        return DraftRegistry.extensionOf(name);
    }
}
