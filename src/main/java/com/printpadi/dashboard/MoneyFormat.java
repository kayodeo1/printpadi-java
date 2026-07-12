package com.printpadi.dashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Format money like Django's {@code ₦{{ amount|floatformat:"-2"|intcomma }}}.
 */
public final class MoneyFormat {

    private MoneyFormat() {
    }

    public static String naira(BigDecimal amount) {
        if (amount == null) {
            return "₦0";
        }
        BigDecimal v = amount.setScale(2, RoundingMode.HALF_EVEN);
        // floatformat:"-2" strips trailing zeros after the decimal
        String plain = v.stripTrailingZeros().toPlainString();
        if (plain.contains(".")) {
            // ensure we don't leave a trailing dot
            while (plain.endsWith("0")) {
                plain = plain.substring(0, plain.length() - 1);
            }
            if (plain.endsWith(".")) {
                plain = plain.substring(0, plain.length() - 1);
            }
        }
        int dot = plain.indexOf('.');
        String intPart = dot >= 0 ? plain.substring(0, dot) : plain;
        String frac = dot >= 0 ? plain.substring(dot) : "";
        boolean neg = intPart.startsWith("-");
        if (neg) {
            intPart = intPart.substring(1);
        }
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.US);
        DecimalFormat df = new DecimalFormat("#,###", sym);
        String grouped = df.format(new BigDecimal(intPart.isEmpty() ? "0" : intPart));
        return "₦" + (neg ? "-" : "") + grouped + frac;
    }
}
