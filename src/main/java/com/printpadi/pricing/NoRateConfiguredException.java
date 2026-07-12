package com.printpadi.pricing;

/** Port of pricing.NoRateConfigured — the shop hasn't set a price for this combination. */
public class NoRateConfiguredException extends RuntimeException {
    public NoRateConfiguredException(String message) {
        super(message);
    }
}
