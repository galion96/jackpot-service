package io.galion.jackpot.domain;

import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.BetStatus;
import io.galion.jackpot.TestFixtures;
import io.galion.jackpot.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BetTest {

    private static final Instant NOW = TestFixtures.NOW;

    @Test
    void followsReceivedContributedEvaluatedLifecycle() {
        Bet bet = Bet.received("b1", "u1", "j1", new BigDecimal("10"), NOW);
        assertThat(bet.status()).isEqualTo(BetStatus.RECEIVED);
        assertThatThrownBy(() -> bet.markRewardEvaluated(NOW)).isInstanceOf(IllegalStateException.class);

        bet.markContributed();
        assertThat(bet.status()).isEqualTo(BetStatus.CONTRIBUTED);
        assertThatThrownBy(bet::markContributed).isInstanceOf(IllegalStateException.class);

        bet.markRewardEvaluated(NOW);
        assertThat(bet.status()).isEqualTo(BetStatus.REWARD_EVALUATED);
        assertThat(bet.rewardEvaluatedAt()).isEqualTo(NOW);
        assertThatThrownBy(() -> bet.markRewardEvaluated(NOW)).isInstanceOf(IllegalStateException.class);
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
        assertThatThrownBy(() -> Bet.received(" ", "u1", "j1", BigDecimal.ONE, NOW)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> Bet.received("b1", "u1", "j1", BigDecimal.ZERO, NOW)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> Bet.received("b1", "u1", "j1", null, NOW)).isInstanceOf(InvalidValueException.class);
    }
}
