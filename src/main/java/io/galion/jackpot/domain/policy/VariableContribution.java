package io.galion.jackpot.domain.policy;

import io.galion.jackpot.domain.model.Amounts;

import java.math.BigDecimal;

/**
 * Starts at {@code initialPercentage} and drops linearly by {@code decreasePerPoolUnit}
 * percentage points for every currency unit the pool has grown above its initial value,
 * never going below {@code minimumPercentage}.
 */
public record VariableContribution(BigDecimal initialPercentage,
                                   BigDecimal minimumPercentage,
                                   BigDecimal decreasePerPoolUnit) implements ContributionPolicy {

    public VariableContribution {
        Percentages.requireValid(initialPercentage, "initialPercentage");
        Percentages.requireValid(minimumPercentage, "minimumPercentage");
        Percentages.requireNonNegative(decreasePerPoolUnit, "decreasePerPoolUnit");
        if (minimumPercentage.compareTo(initialPercentage) > 0) {
            throw new IllegalArgumentException("minimumPercentage must not exceed initialPercentage");
        }
    }

    public BigDecimal currentPercentage(PoolState pool) {
        BigDecimal decayed = initialPercentage.subtract(decreasePerPoolUnit.multiply(pool.growth()));
        return Amounts.clamp(decayed, minimumPercentage, initialPercentage);
    }

    @Override
    public BigDecimal contributionFor(BigDecimal stake, PoolState pool) {
        return Amounts.percentOf(stake, currentPercentage(pool));
    }
}
