package io.galion.jackpot.domain;

import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import io.galion.jackpot.domain.policy.PoolState;
import io.galion.jackpot.domain.policy.VariableChanceReward;
import io.galion.jackpot.domain.policy.VariableContribution;
import io.galion.jackpot.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PolicyTest {

    private static PoolState pool(String initial, String current) {
        return new PoolState(new BigDecimal(initial), new BigDecimal(current));
    }

    @Test
    void fixedContributionTakesPercentageOfStake() {
        var policy = new FixedContribution(new BigDecimal("5"));

        assertThat(policy.contributionFor(new BigDecimal("100.00"), pool("1000", "1000")))
            .isEqualByComparingTo("5.00");
        assertThat(policy.contributionFor(new BigDecimal("33.33"), pool("1000", "1000")))
            .isEqualByComparingTo("1.67");
    }

    @Test
    void variableContributionDecreasesLinearlyWithPoolGrowthDownToMinimum() {
        var policy = new VariableContribution(new BigDecimal("10"), new BigDecimal("2"), new BigDecimal("0.002"));

        assertThat(policy.currentPercentage(pool("5000", "5000"))).isEqualByComparingTo("10");
        assertThat(policy.currentPercentage(pool("5000", "6000"))).isEqualByComparingTo("8");
        assertThat(policy.currentPercentage(pool("5000", "9000"))).isEqualByComparingTo("2");
        assertThat(policy.currentPercentage(pool("5000", "50000"))).isEqualByComparingTo("2");
        assertThat(policy.contributionFor(new BigDecimal("100"), pool("5000", "6000"))).isEqualByComparingTo("8.00");
    }

    @Test
    void variableContributionRejectsMinimumAboveInitial() {
        assertThatThrownBy(() -> new VariableContribution(new BigDecimal("2"), new BigDecimal("5"), BigDecimal.ONE))
            .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void fixedChanceIgnoresPool() {
        var policy = new FixedChanceReward(new BigDecimal("1.5"));

        assertThat(policy.winChancePercentage(pool("1000", "999999"))).isEqualByComparingTo("1.5");
    }

    @Test
    void variableChanceGrowsWithPoolAndBecomesCertainAtLimit() {
        var policy = new VariableChanceReward(new BigDecimal("0.5"), new BigDecimal("0.01"), new BigDecimal("15000"));

        assertThat(policy.winChancePercentage(pool("5000", "5000"))).isEqualByComparingTo("0.5");
        assertThat(policy.winChancePercentage(pool("5000", "6000"))).isEqualByComparingTo("10.5");
        assertThat(policy.winChancePercentage(pool("5000", "14999.99"))).isEqualByComparingTo("100");
        assertThat(policy.winChancePercentage(pool("5000", "15000"))).isEqualByComparingTo("100");
    }

    @Test
    void percentagesOutsideZeroToHundredAreRejected() {
        assertThatThrownBy(() -> new FixedContribution(new BigDecimal("101"))).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new FixedChanceReward(new BigDecimal("-1"))).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new VariableChanceReward(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO))
            .isInstanceOf(InvalidValueException.class);
    }
}
