package io.galion.jackpot.domain.policy;

import io.galion.jackpot.domain.model.Amounts;

import java.math.BigDecimal;

final class Percentages {

    private Percentages() {
    }

    static void requireValid(BigDecimal value, String field) {
        if (value == null || value.signum() < 0 || value.compareTo(Amounts.HUNDRED) > 0) {
            throw new IllegalArgumentException(field + " must be between 0 and 100");
        }
    }

    static void requireNonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(field + " must not be negative");
        }
    }
}
