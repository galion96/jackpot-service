package io.galion.jackpot.application;

import io.galion.jackpot.application.service.ContributeBetService;
import io.galion.jackpot.domain.exception.JackpotNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.BetStatus;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.model.JackpotContribution;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContributeBetServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final InMemoryFakes.Bets bets = new InMemoryFakes.Bets();
    private final InMemoryFakes.Jackpots jackpots = new InMemoryFakes.Jackpots();
    private final InMemoryFakes.Contributions contributions = new InMemoryFakes.Contributions();
    private final ContributeBetService service =
        new ContributeBetService(bets, jackpots, contributions, Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void seedJackpot() {
        jackpots.save(Jackpot.create("j1", new JackpotConfiguration(new BigDecimal("1000"),
            new FixedContribution(new BigDecimal("5")), new FixedChanceReward(BigDecimal.ONE)), NOW));
    }

    @Test
    void contributesKnownBetAndRecordsPoolAfterContribution() {
        bets.save(Bet.received("b1", "u1", "j1", new BigDecimal("200"), NOW));

        Optional<JackpotContribution> result = service.contribute("b1", "u1", "j1", new BigDecimal("200"));

        assertThat(result).hasValueSatisfying(c -> {
            assertThat(c.contributionAmount()).isEqualByComparingTo("10.00");
            assertThat(c.currentJackpotAmount()).isEqualByComparingTo("1010.00");
            assertThat(c.stakeAmount()).isEqualByComparingTo("200.00");
        });
        assertThat(jackpots.store.get("j1").currentPool()).isEqualByComparingTo("1010.00");
        assertThat(bets.store.get("b1").status()).isEqualTo(BetStatus.CONTRIBUTED);
    }

    @Test
    void createsBetRecordWhenMessageComesFromAnotherProducer() {
        service.contribute("external", "u9", "j1", new BigDecimal("100"));

        assertThat(bets.store.get("external").status()).isEqualTo(BetStatus.CONTRIBUTED);
        assertThat(contributions.store).hasSize(1);
    }

    @Test
    void redeliveredBetIsSkipped() {
        service.contribute("b1", "u1", "j1", new BigDecimal("200"));

        Optional<JackpotContribution> second = service.contribute("b1", "u1", "j1", new BigDecimal("200"));

        assertThat(second).isEmpty();
        assertThat(contributions.store).hasSize(1);
        assertThat(jackpots.store.get("j1").currentPool()).isEqualByComparingTo("1010.00");
    }

    @Test
    void unknownJackpotIsRejectedWithoutSideEffects() {
        assertThatThrownBy(() -> service.contribute("b1", "u1", "missing", new BigDecimal("200")))
            .isInstanceOf(JackpotNotFoundException.class);
        assertThat(contributions.store).isEmpty();
    }
}
