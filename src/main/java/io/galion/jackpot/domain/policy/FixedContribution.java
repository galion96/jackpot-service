package io.galion.jackpot.domain.policy;

import io.galion.jackpot.domain.model.Amounts;
import io.galion.jackpot.domain.model.Guards;

import java.math.BigDecimal;

public record FixedContribution(BigDecimal percentage) implements ContributionPolicy {

    public FixedContribution {
        Guards.requirePercentage(percentage, "percentage");
    }

    @Override
    public BigDecimal contributionFor(BigDecimal stake, PoolState pool) {
        return Amounts.percentOf(stake, percentage);
    }
}
