package com.example.payment.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money helpers. All monetary values use BigDecimal with a fixed scale of 2
 * to avoid floating point rounding issues.
 */
public final class MoneyUtils {

    public static final int SCALE = 2;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);

    private MoneyUtils() {
    }

    public static BigDecimal normalize(BigDecimal value) {
        if (value == null) {
            return ZERO;
        }
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static boolean isPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }
}
