package com.printpadi.web;

/** Customer-readable print-option validation error — port of Django's ValidationError messages. */
public class OptionValidationException extends RuntimeException {

    public OptionValidationException(String message) {
        super(message);
    }
}
