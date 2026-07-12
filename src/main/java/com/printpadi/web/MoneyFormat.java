package com.printpadi.web;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Money display helpers for the Facelets pages, reproducing the Django template
 * filters used on prices: {@code floatformat:"-2"|intcomma} (grouped thousands, two
 * decimals only when there's a fractional part) and the raw {@code Decimal} string.
 *
 * <p>Exposed to EL as {@code #{fmt}}.
 */
@Named("fmt")
@ApplicationScoped
public class MoneyFormat {

    private static final DecimalFormatSymbols US = DecimalFormatSymbols.getInstance(Locale.US);

    /** Port of {@code value|floatformat:"-2"|intcomma}. */
    public String naira(BigDecimal value) {
        BigDecimal v = value == null ? BigDecimal.ZERO : value;
        BigDecimal stripped = v.stripTrailingZeros();
        if (stripped.scale() <= 0) {
            return new DecimalFormat("#,##0", US).format(stripped.toBigInteger());
        }
        return new DecimalFormat("#,##0.00", US).format(v.setScale(2, RoundingMode.HALF_EVEN));
    }

    /** Raw Decimal string, e.g. {@code 247.50} — matches Django's bare {@code {{ value }}}. */
    public String plain(BigDecimal value) {
        return value == null ? "0" : value.toPlainString();
    }
}
