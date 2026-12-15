package io.galion.jackpot.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Amounts {

    public static final int MONEY_SCALE = 2;
    public static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Amounts() {
    }

    public static BigDecimal money(BigDecimal value) {
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal percentOf(BigDecimal amount, BigDecimal percentage) {
        return money(amount.multiply(percentage).divide(HUNDRED, 10, RoundingMode.HALF_UP));
    }

    public static BigDecimal clamp(BigDecimal value, BigDecimal min, BigDecimal max) {
        return value.max(min).min(max);
    }
}
