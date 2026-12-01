package com.rentaride.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** All authoritative money maths: BigDecimal only, 2 decimal places, HALF_UP. */
public final class FinanceMath {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private FinanceMath() {
    }

    /** Platform commission = gross x rate / 100, rounded HALF_UP to 2 decimals. */
    public static BigDecimal commission(BigDecimal gross, BigDecimal ratePercent) {
        return gross.multiply(ratePercent).divide(HUNDRED, SCALE, ROUNDING);
    }

    /** Vendor earnings = gross - commission (no other fees or taxes in the MVP). */
    public static BigDecimal vendorEarning(BigDecimal gross, BigDecimal commission) {
        return gross.subtract(commission).setScale(SCALE, ROUNDING);
    }
}
