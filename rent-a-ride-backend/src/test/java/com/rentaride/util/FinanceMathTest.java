package com.rentaride.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FinanceMathTest {

    @Test
    void thousandAtTenPercent_gives100Commission_and900VendorEarning() {
        BigDecimal gross = new BigDecimal("1000.00");
        BigDecimal commission = FinanceMath.commission(gross, new BigDecimal("10.00"));
        assertEquals(new BigDecimal("100.00"), commission);
        assertEquals(new BigDecimal("900.00"), FinanceMath.vendorEarning(gross, commission));
    }

    @Test
    void roundsHalfUp_andSplitAlwaysSumsToGross() {
        BigDecimal gross = new BigDecimal("999.99");
        BigDecimal commission = FinanceMath.commission(gross, new BigDecimal("10.00"));   // 99.999 -> 100.00
        BigDecimal earning = FinanceMath.vendorEarning(gross, commission);
        assertEquals(new BigDecimal("100.00"), commission);
        assertEquals(new BigDecimal("899.99"), earning);
        assertEquals(gross, commission.add(earning));
    }

    @Test
    void halfCentRoundsUp() {
        assertEquals(new BigDecimal("0.01"), FinanceMath.commission(new BigDecimal("0.05"), new BigDecimal("10.00")));
    }

    @Test
    void zeroAndFullRates() {
        BigDecimal gross = new BigDecimal("250.00");
        assertEquals(new BigDecimal("0.00"), FinanceMath.commission(gross, new BigDecimal("0.00")));
        assertEquals(new BigDecimal("250.00"), FinanceMath.commission(gross, new BigDecimal("100.00")));
    }
}
