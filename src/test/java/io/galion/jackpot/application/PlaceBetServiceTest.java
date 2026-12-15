package io.galion.jackpot.application;

import io.galion.jackpot.application.command.PlaceBetCommand;
import io.galion.jackpot.application.service.PlaceBetService;
import io.galion.jackpot.domain.exception.BetConflictException;
import io.galion.jackpot.domain.exception.BetNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.BetStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceBetServiceTest {

    private final InMemoryFakes.Bets bets = new InMemoryFakes.Bets();
    private final InMemoryFakes.Published published = new InMemoryFakes.Published();
    private final PlaceBetService service = new PlaceBetService(bets, new InMemoryFakes.Contributions(),
        new InMemoryFakes.Rewards(), published, Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    private static final PlaceBetCommand COMMAND = new PlaceBetCommand("b1", "u1", "j1", new BigDecimal("100"));

    @Test
    void storesAndPublishesNewBet() {
        Bet bet = service.place(COMMAND);

        assertThat(bet.status()).isEqualTo(BetStatus.RECEIVED);
        assertThat(bet.createdAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(bets.store).containsKey("b1");
        assertThat(published.bets).extracting(Bet::betId).containsExactly("b1");
    }

    @Test
    void identicalResubmissionIsIdempotent() {
        service.place(COMMAND);

        Bet again = service.place(new PlaceBetCommand("b1", "u1", "j1", new BigDecimal("100.00")));

        assertThat(again.betId()).isEqualTo("b1");
        assertThat(published.bets).hasSize(1);
    }

    @Test
    void differentDataUnderSameIdIsRejected() {
        service.place(COMMAND);

        assertThatThrownBy(() -> service.place(new PlaceBetCommand("b1", "u1", "j1", new BigDecimal("101"))))
            .isInstanceOf(BetConflictException.class);
        assertThat(published.bets).hasSize(1);
    }

    @Test
    void detailsOfUnknownBetFail() {
        assertThatThrownBy(() -> service.details("nope")).isInstanceOf(BetNotFoundException.class);
    }
}
