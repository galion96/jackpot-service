package io.galion.jackpot.domain.policy;

import java.math.BigDecimal;

/** Decides the chance (0-100 %) that a contributing bet wins the jackpot. */
public sealed interface RewardPolicy permits FixedChanceReward, VariableChanceReward {

    BigDecimal winChancePercentage(PoolState pool);
}
