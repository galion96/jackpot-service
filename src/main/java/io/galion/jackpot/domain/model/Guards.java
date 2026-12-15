package io.galion.jackpot.domain.model;

import io.galion.jackpot.domain.exception.InvalidValueException;

import java.math.BigDecimal;

public final class Guards {

    private Guards() {
    }

    public static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidValueException(field + " must not be blank");
        }
        return value;
    }

    public static BigDecimal requirePositive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) {
            throw new InvalidValueException(field + " must be positive");
        }
        return value;
    }

    public static BigDecimal requireNonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new InvalidValueException(field + " must not be negative");
        }
        return value;
    }

    public static BigDecimal requirePercentage(BigDecimal value, String field) {
        if (value == null || value.signum() < 0 || value.compareTo(Amounts.HUNDRED) > 0) {
            throw new InvalidValueException(field + " must be between 0 and 100");
        }
        return value;
    }
}
