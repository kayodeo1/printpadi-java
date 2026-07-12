package com.printpadi.pdf;

/**
 * User-facing PDF validation / operation failure.
 * Messages mirror the Django {@code ValidationError} strings where possible.
 */
public class PdfException extends RuntimeException {

    public PdfException(String message) {
        super(message);
    }

    public PdfException(String message, Throwable cause) {
        super(message, cause);
    }
}
