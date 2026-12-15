package io.galion.jackpot.domain.model;

import io.galion.jackpot.domain.policy.ContributionPolicy;
import io.galion.jackpot.domain.policy.RewardPolicy;

import java.math.BigDecimal;
import java.util.Objects;

public record JackpotConfiguration(BigDecimal initialPool,
                                   ContributionPolicy contributionPolicy,
                                   RewardPolicy rewardPolicy) {

    public JackpotConfiguration {
        initialPool = Amounts.money(Guards.requireNonNegative(initialPool, "initialPool"));
        Objects.requireNonNull(contributionPolicy, "contributionPolicy");
        Objects.requireNonNull(rewardPolicy, "rewardPolicy");
    }
}
