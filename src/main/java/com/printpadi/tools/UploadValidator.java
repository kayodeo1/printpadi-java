package com.printpadi.tools;

import java.util.Set;

/**
 * Port of {@code printing.files.validate_upload}: extension allow-list and size cap.
 * Default max matches Django {@code MAX_UPLOAD_MB=30}.
 */
public final class UploadValidator {

    public static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");

    private UploadValidator() {
    }

    public static int maxUploadMb() {
        String raw = System.getenv("MAX_UPLOAD_MB");
        if (raw == null || raw.isBlank()) {
            return 30;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return 30;
        }
    }

    public static long maxUploadBytes() {
        return (long) maxUploadMb() * 1024L * 1024L;
    }

    public static void validate(ToolInputFile file) throws ToolValidationException {
        if (file == null) {
            throw new ToolValidationException("Choose a file first.");
        }
        String ext = file.extension();
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new ToolValidationException(
                    "“" + file.getName() + "”: only PDF, JPG and PNG files are supported for now.");
        }
        if (file.getSize() > maxUploadBytes()) {
            throw new ToolValidationException(
                    "“" + file.getName() + "” is too large — max " + maxUploadMb() + " MB.");
        }
    }
}
