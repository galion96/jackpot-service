package io.galion.jackpot.domain;

import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.BetStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BetTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void followsReceivedContributedEvaluatedLifecycle() {
        Bet bet = Bet.received("b1", "u1", "j1", new BigDecimal("10"), NOW);
        assertThat(bet.status()).isEqualTo(BetStatus.RECEIVED);
        assertThatThrownBy(() -> bet.markRewardEvaluated(true, NOW)).isInstanceOf(IllegalStateException.class);

        bet.markContributed();
        assertThat(bet.status()).isEqualTo(BetStatus.CONTRIBUTED);
        assertThatThrownBy(bet::markContributed).isInstanceOf(IllegalStateException.class);

        bet.markRewardEvaluated(true, NOW);
        assertThat(bet.status()).isEqualTo(BetStatus.REWARD_EVALUATED);
        assertThat(bet.rewardWon()).isTrue();
        assertThat(bet.rewardEvaluatedAt()).isEqualTo(NOW);
        assertThatThrownBy(() -> bet.markRewardEvaluated(false, NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void sameAsComparesBusinessFieldsIgnoringScale() {
        Bet bet = Bet.received("b1", "u1", "j1", new BigDecimal("10"), NOW);

        assertThat(bet.sameAs("u1", "j1", new BigDecimal("10.00"))).isTrue();
        assertThat(bet.sameAs("u2", "j1", new BigDecimal("10"))).isFalse();
        assertThat(bet.sameAs("u1", "j1", new BigDecimal("10.01"))).isFalse();
    }

    @Test
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> Bet.received(" ", "u1", "j1", BigDecimal.ONE, NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Bet.received("b1", "u1", "j1", BigDecimal.ZERO, NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Bet.received("b1", "u1", "j1", null, NOW)).isInstanceOf(IllegalArgumentException.class);
    }
}
