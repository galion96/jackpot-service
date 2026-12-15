package io.galion.jackpot.domain.policy;

import io.galion.jackpot.domain.model.Guards;

import java.math.BigDecimal;

public record FixedChanceReward(BigDecimal chancePercentage) implements RewardPolicy {

    public FixedChanceReward {
        Guards.requirePercentage(chancePercentage, "chancePercentage");
    }

    @Override
    public BigDecimal winChancePercentage(PoolState pool) {
        return chancePercentage;
    }
}
