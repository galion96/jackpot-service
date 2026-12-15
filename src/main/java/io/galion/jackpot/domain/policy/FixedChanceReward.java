package io.galion.jackpot.domain.policy;

import java.math.BigDecimal;

public record FixedChanceReward(BigDecimal chancePercentage) implements RewardPolicy {

    public FixedChanceReward {
        Percentages.requireValid(chancePercentage, "chancePercentage");
    }

    @Override
    public BigDecimal winChancePercentage(PoolState pool) {
        return chancePercentage;
    }
}
