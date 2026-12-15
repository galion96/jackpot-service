package io.galion.jackpot.domain.policy;

import java.math.BigDecimal;

/**
 * Decides how much of a bet's stake flows into the jackpot pool.
 * New contribution types are added by implementing this interface.
 */
public sealed interface ContributionPolicy permits FixedContribution, VariableContribution {

    BigDecimal contributionFor(BigDecimal stake, PoolState pool);
}
