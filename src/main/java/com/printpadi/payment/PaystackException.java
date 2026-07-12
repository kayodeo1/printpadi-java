package com.printpadi.payment;

/** Unchecked wrapper for Paystack API failures. */
public class PaystackException extends RuntimeException {

    public PaystackException(String message) {
        super(message);
    }

    public PaystackException(String message, Throwable cause) {
        super(message, cause);
    }
}
