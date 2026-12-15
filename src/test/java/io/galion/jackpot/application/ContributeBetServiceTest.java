package io.galion.jackpot.application;

import io.galion.jackpot.application.model.PlaceBetCommand;
import io.galion.jackpot.application.service.ContributeBetService;
import io.galion.jackpot.domain.exception.JackpotNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.BetStatus;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotContribution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static io.galion.jackpot.TestFixtures.CLOCK;
import static io.galion.jackpot.TestFixtures.NOW;
import static io.galion.jackpot.TestFixtures.fixedConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContributeBetServiceTest {


    private final InMemoryFakes.Bets bets = new InMemoryFakes.Bets();
    private final InMemoryFakes.Jackpots jackpots = new InMemoryFakes.Jackpots();
    private final InMemoryFakes.Contributions contributions = new InMemoryFakes.Contributions();
    private final ContributeBetService service =
        new ContributeBetService(bets, jackpots, contributions, CLOCK);

    private static PlaceBetCommand bet(String betId, String userId, String jackpotId, String amount) {
        return new PlaceBetCommand(betId, userId, jackpotId, new BigDecimal(amount));
    }

    @BeforeEach
    void seedJackpot() {
        jackpots.save(Jackpot.create("j1", fixedConfig("1000", "5", "1"), NOW));
    }

    @Test
    void contributesKnownBetAndRecordsPoolAfterContribution() {
        bets.save(Bet.received("b1", "u1", "j1", new BigDecimal("200"), NOW));

        Optional<JackpotContribution> result = service.contribute(bet("b1", "u1", "j1", "200"));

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
        service.contribute(bet("external", "u9", "j1", "100"));

        assertThat(bets.store.get("external").status()).isEqualTo(BetStatus.CONTRIBUTED);
        assertThat(contributions.store).hasSize(1);
    }

    @Test
    void redeliveredBetIsSkipped() {
        service.contribute(bet("b1", "u1", "j1", "200"));

        Optional<JackpotContribution> second = service.contribute(bet("b1", "u1", "j1", "200"));

        assertThat(second).isEmpty();
        assertThat(contributions.store).hasSize(1);
        assertThat(jackpots.store.get("j1").currentPool()).isEqualByComparingTo("1010.00");
    }

    @Test
    void unknownJackpotIsRejectedWithoutSideEffects() {
        assertThatThrownBy(() -> service.contribute(bet("b1", "u1", "missing", "200")))
            .isInstanceOf(JackpotNotFoundException.class);
        assertThat(contributions.store).isEmpty();
    }
}
