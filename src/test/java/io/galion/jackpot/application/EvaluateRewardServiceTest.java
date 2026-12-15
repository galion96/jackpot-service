package io.galion.jackpot.application;

import io.galion.jackpot.application.command.RewardEvaluation;
import io.galion.jackpot.application.port.RandomSource;
import io.galion.jackpot.application.service.ContributeBetService;
import io.galion.jackpot.application.service.EvaluateRewardService;
import io.galion.jackpot.domain.exception.BetNotContributedException;
import io.galion.jackpot.domain.exception.BetNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.BetStatus;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvaluateRewardServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final InMemoryFakes.Bets bets = new InMemoryFakes.Bets();
    private final InMemoryFakes.Jackpots jackpots = new InMemoryFakes.Jackpots();
    private final InMemoryFakes.Rewards rewards = new InMemoryFakes.Rewards();
    private final ContributeBetService contribute =
        new ContributeBetService(bets, jackpots, new InMemoryFakes.Contributions(), CLOCK);

    @BeforeEach
    void seed() {
        jackpots.save(Jackpot.create("j1", new JackpotConfiguration(new BigDecimal("1000"),
            new FixedContribution(new BigDecimal("10")), new FixedChanceReward(new BigDecimal("50"))), NOW));
        contribute.contribute("b1", "u1", "j1", new BigDecimal("500"));
    }

    private EvaluateRewardService service(RandomSource random) {
        return new EvaluateRewardService(bets, jackpots, rewards, random, CLOCK);
    }

    @Test
    void winningBetReceivesWholePoolAndJackpotResets() {
        RewardEvaluation result = service(InMemoryFakes.rolling(0.1)).evaluate("b1");

        assertThat(result.won()).isTrue();
        assertThat(result.rewardAmount()).hasValue(new BigDecimal("1050.00"));
        assertThat(result.evaluatedAt()).isEqualTo(NOW);
        assertThat(jackpots.store.get("j1").currentPool()).isEqualByComparingTo("1000.00");
        assertThat(rewards.store).singleElement().satisfies(r -> {
            assertThat(r.betId()).isEqualTo("b1");
            assertThat(r.userId()).isEqualTo("u1");
            assertThat(r.rewardAmount()).isEqualByComparingTo("1050.00");
        });
        assertThat(bets.store.get("b1").status()).isEqualTo(BetStatus.REWARD_EVALUATED);
    }

    @Test
    void losingBetLeavesPoolUntouched() {
        RewardEvaluation result = service(InMemoryFakes.rolling(0.9)).evaluate("b1");

        assertThat(result.won()).isFalse();
        assertThat(result.rewardAmount()).isEmpty();
        assertThat(jackpots.store.get("j1").currentPool()).isEqualByComparingTo("1050.00");
        assertThat(rewards.store).isEmpty();
        assertThat(bets.store.get("b1").rewardWon()).isFalse();
    }

    @Test
    void secondEvaluationReturnsRecordedOutcomeInsteadOfNewDraw() {
        service(InMemoryFakes.rolling(0.9)).evaluate("b1");

        RewardEvaluation again = service(InMemoryFakes.rolling(0.0)).evaluate("b1");

        assertThat(again.won()).isFalse();
        assertThat(rewards.store).isEmpty();
    }

    @Test
    void recordedWinIsReturnedAgain() {
        service(InMemoryFakes.rolling(0.0)).evaluate("b1");

        RewardEvaluation again = service(InMemoryFakes.rolling(0.99)).evaluate("b1");

        assertThat(again.won()).isTrue();
        assertThat(again.rewardAmount()).hasValue(new BigDecimal("1050.00"));
        assertThat(jackpots.store.get("j1").currentPool()).isEqualByComparingTo("1000.00");
    }

    @Test
    void betThatHasNotContributedCannotBeEvaluated() {
        bets.save(Bet.received("fresh", "u1", "j1", BigDecimal.TEN, NOW));

        assertThatThrownBy(() -> service(InMemoryFakes.rolling(0.0)).evaluate("fresh"))
            .isInstanceOf(BetNotContributedException.class);
        assertThatThrownBy(() -> service(InMemoryFakes.rolling(0.0)).evaluate("missing"))
            .isInstanceOf(BetNotFoundException.class);
    }
}
