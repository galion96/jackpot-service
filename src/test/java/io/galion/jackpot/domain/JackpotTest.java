package io.galion.jackpot.domain;

import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JackpotTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant T1 = Instant.parse("2026-01-02T00:00:00Z");

    private static JackpotConfiguration config(String initialPool, String contributionPct, String chancePct) {
        return new JackpotConfiguration(new BigDecimal(initialPool),
            new FixedContribution(new BigDecimal(contributionPct)), new FixedChanceReward(new BigDecimal(chancePct)));
    }

    @Test
    void contributionGrowsThePool() {
        Jackpot jackpot = Jackpot.create("j", config("1000", "5", "1"), T0);

        BigDecimal contributed = jackpot.contribute(new BigDecimal("200"));

        assertThat(contributed).isEqualByComparingTo("10.00");
        assertThat(jackpot.currentPool()).isEqualByComparingTo("1010.00");
    }

    @Test
    void winIsDecidedByRollAgainstChance() {
        Jackpot jackpot = Jackpot.create("j", config("1000", "5", "25"), T0);

        assertThat(jackpot.wins(0.0)).isTrue();
        assertThat(jackpot.wins(0.2499)).isTrue();
        assertThat(jackpot.wins(0.25)).isFalse();
        assertThat(jackpot.wins(0.99)).isFalse();
        assertThatThrownBy(() -> jackpot.wins(1.0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void zeroChanceNeverWinsAndFullChanceAlwaysWins() {
        assertThat(Jackpot.create("j", config("1000", "5", "0"), T0).wins(0.0)).isFalse();
        assertThat(Jackpot.create("j", config("1000", "5", "100"), T0).wins(0.999999)).isTrue();
    }

    @Test
    void payoutReturnsPoolAndResetsToInitial() {
        Jackpot jackpot = Jackpot.create("j", config("1000", "10", "1"), T0);
        jackpot.contribute(new BigDecimal("500"));

        BigDecimal reward = jackpot.payout(T1);

        assertThat(reward).isEqualByComparingTo("1050.00");
        assertThat(jackpot.currentPool()).isEqualByComparingTo("1000.00");
        assertThat(jackpot.configurationSince()).isEqualTo(T0);
    }

    @Test
    void pendingConfigurationDoesNotTouchRunningCycleAndAppliesOnPayout() {
        Jackpot jackpot = Jackpot.create("j", config("1000", "10", "1"), T0);
        jackpot.contribute(new BigDecimal("100"));
        JackpotConfiguration next = config("2000", "50", "100");

        jackpot.scheduleConfiguration(next, T1);

        assertThat(jackpot.configuration()).isEqualTo(config("1000", "10", "1"));
        assertThat(jackpot.currentPool()).isEqualByComparingTo("1010.00");
        assertThat(jackpot.contribute(new BigDecimal("100"))).isEqualByComparingTo("10.00");
        assertThat(jackpot.pendingConfiguration()).hasValueSatisfying(p -> {
            assertThat(p.configuration()).isEqualTo(next);
            assertThat(p.scheduledAt()).isEqualTo(T1);
        });

        Instant payoutAt = T1.plusSeconds(60);
        assertThat(jackpot.payout(payoutAt)).isEqualByComparingTo("1020.00");
        assertThat(jackpot.configuration()).isEqualTo(next);
        assertThat(jackpot.configurationSince()).isEqualTo(payoutAt);
        assertThat(jackpot.currentPool()).isEqualByComparingTo("2000.00");
        assertThat(jackpot.pendingConfiguration()).isEmpty();
        assertThat(jackpot.contribute(new BigDecimal("100"))).isEqualByComparingTo("50.00");
    }

    @Test
    void laterScheduledConfigurationReplacesEarlierPendingOne() {
        Jackpot jackpot = Jackpot.create("j", config("1000", "10", "1"), T0);
        jackpot.scheduleConfiguration(config("2000", "20", "2"), T1);
        JackpotConfiguration latest = config("3000", "30", "3");

        jackpot.scheduleConfiguration(latest, T1.plusSeconds(1));
        jackpot.payout(T1.plusSeconds(2));

        assertThat(jackpot.configuration()).isEqualTo(latest);
    }
}
