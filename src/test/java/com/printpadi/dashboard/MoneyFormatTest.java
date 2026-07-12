package com.printpadi.dashboard;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyFormatTest {

    @Test
    void formatsWithNairaAndThousands() {
        assertEquals("₦1,234.5", MoneyFormat.naira(new BigDecimal("1234.50")));
        assertEquals("₦1,000", MoneyFormat.naira(new BigDecimal("1000")));
        assertEquals("₦0", MoneyFormat.naira(BigDecimal.ZERO));
        assertEquals("₦10.25", MoneyFormat.naira(new BigDecimal("10.25")));
    }
}
