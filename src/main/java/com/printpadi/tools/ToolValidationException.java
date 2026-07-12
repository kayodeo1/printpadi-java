package com.printpadi.tools;

/**
 * User-facing tool form error. Messages match Django {@code ValidationError}
 * strings from {@code tools.views} / {@code printing.files.validate_upload}.
 */
public class ToolValidationException extends Exception {

    public ToolValidationException(String message) {
        super(message);
    }
}
