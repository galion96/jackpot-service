package io.galion.jackpot.domain.policy;

import io.galion.jackpot.domain.model.Amounts;

import java.math.BigDecimal;

/**
 * Starts at {@code initialChancePercentage} and grows linearly by {@code increasePerPoolUnit}
 * percentage points for every currency unit the pool has grown above its initial value.
 * Once the pool reaches {@code poolLimit} the chance is 100 %.
 */
public record VariableChanceReward(BigDecimal initialChancePercentage,
                                   BigDecimal increasePerPoolUnit,
                                   BigDecimal poolLimit) implements RewardPolicy {

    public VariableChanceReward {
        Percentages.requireValid(initialChancePercentage, "initialChancePercentage");
        Percentages.requireNonNegative(increasePerPoolUnit, "increasePerPoolUnit");
        if (poolLimit == null || poolLimit.signum() <= 0) {
            throw new IllegalArgumentException("poolLimit must be positive");
        }
    }

    @Override
    public BigDecimal winChancePercentage(PoolState pool) {
        if (pool.currentPool().compareTo(poolLimit) >= 0) {
            return Amounts.HUNDRED;
        }
        BigDecimal grown = initialChancePercentage.add(increasePerPoolUnit.multiply(pool.growth()));
        return Amounts.clamp(grown, initialChancePercentage, Amounts.HUNDRED);
    }
}
