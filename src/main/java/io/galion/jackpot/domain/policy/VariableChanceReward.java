package io.galion.jackpot.domain.policy;

import io.galion.jackpot.domain.model.Amounts;
import io.galion.jackpot.domain.model.Guards;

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
        Guards.requirePercentage(initialChancePercentage, "initialChancePercentage");
        Guards.requireNonNegative(increasePerPoolUnit, "increasePerPoolUnit");
        Guards.requirePositive(poolLimit, "poolLimit");
    }

    @Override
    public BigDecimal winChancePercentage(PoolState pool) {
        if (pool.currentPool().compareTo(poolLimit) >= 0) {
            return Amounts.HUNDRED;
        }
        BigDecimal grown = initialChancePercentage.add(increasePerPoolUnit.multiply(pool.growth()));
        return grown.min(Amounts.HUNDRED);
    }
}
