package com.printpadi.web;

import jakarta.faces.application.ProjectStage;
import jakarta.faces.context.FacesContext;

/**
 * Environment lookups for the web flow, mirroring the Django settings the views
 * read: {@code DEBUG} and {@code MAX_UPLOAD_MB} (see {@code .env.example}).
 */
public final class WebEnv {

    private WebEnv() {
    }

    /**
     * Port of settings.DEBUG for the simulated-pay branch. Reads the {@code DEBUG}
     * env var when set; otherwise falls back to the JSF project stage so a local
     * TomEE (Development in web.xml) behaves like Django's dev server.
     */
    public static boolean isDebug(FacesContext fc) {
        String raw = System.getenv("DEBUG");
        if (raw != null && !raw.isBlank()) {
            return raw.equalsIgnoreCase("true") || raw.equals("1");
        }
        return fc != null && fc.isProjectStage(ProjectStage.Development);
    }

    /** Port of settings.MAX_UPLOAD_MB (default 30). */
    public static int maxUploadMb() {
        String raw = System.getenv("MAX_UPLOAD_MB");
        if (raw != null && !raw.isBlank()) {
            try {
                return Integer.parseInt(raw.trim());
            } catch (NumberFormatException ignored) {
                // fall through to default
            }
        }
        return 30;
    }
}
