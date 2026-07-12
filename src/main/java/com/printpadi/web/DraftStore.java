package com.printpadi.web;

import com.printpadi.storage.FileStorage;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Session-held drafts and saved print options — the JSF equivalent of the Django
 * session keys {@code print_drafts} and {@code print_options}. Port of
 * {@code printing/drafts.py} plus the {@code OPTIONS_SESSION_KEY} handling in
 * {@code printing/views.py}.
 */
@Named("draftStore")
@SessionScoped
public class DraftStore implements Serializable {

    @Inject
    private transient FileStorage storage;

    private final List<Draft> drafts = new ArrayList<>();
    /** Raw per-file option field values (color-0, size-0, ...) saved at the options step. */
    private final Map<String, String> savedOptions = new LinkedHashMap<>();

    /** Port of drafts.add_draft: persist the file, remember its key/name/pages. */
    public void addDraft(byte[] content, String originalName, int pages, String ext) {
        String key = storage.save("drafts", originalName, content);
        drafts.add(new Draft(key, originalName, pages, ext));
    }

    public List<Draft> getDrafts() {
        return drafts;
    }

    public boolean isEmpty() {
        return drafts.isEmpty();
    }

    public Map<String, String> getSavedOptions() {
        return savedOptions;
    }

    public boolean hasSavedOptions() {
        return !savedOptions.isEmpty();
    }

    public void setSavedOptions(Map<String, String> options) {
        savedOptions.clear();
        savedOptions.putAll(options);
    }

    /** Port of drafts.clear_drafts: delete stored files and forget them. */
    public void clearDrafts() {
        for (Draft draft : drafts) {
            try {
                storage.delete(draft.getKey());
            } catch (RuntimeException ignored) {
                // Best-effort cleanup, matching Django's silent delete.
            }
        }
        drafts.clear();
        savedOptions.clear();
    }

    @PreDestroy
    void onSessionEnd() {
        // Abandoned drafts are swept by the storage purge; don't delete on timeout
        // here (the customer may still be paying in another tab).
    }
}
