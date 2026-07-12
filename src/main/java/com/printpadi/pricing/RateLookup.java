package com.printpadi.pricing;

import com.printpadi.domain.Color;
import com.printpadi.domain.PaperSize;
import com.printpadi.domain.Sides;

import java.math.BigDecimal;

/**
 * Port of pricing.rate_for as a lookup abstraction so the engine stays free of
 * persistence: returns the per-page price for an active option combination, or
 * throws {@link NoRateConfiguredException}.
 */
@FunctionalInterface
public interface RateLookup {
    BigDecimal rateFor(Color color, PaperSize paperSize, Sides sides);
}
