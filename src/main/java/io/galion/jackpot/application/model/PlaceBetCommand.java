package io.galion.jackpot.application.model;

import io.galion.jackpot.domain.model.Bet;

import java.math.BigDecimal;
import java.time.Instant;

/** A bet as received from a client or from the bets topic. */
public record PlaceBetCommand(String betId, String userId, String jackpotId, BigDecimal amount) {

    public Bet toBet(Instant now) {
        return Bet.received(betId, userId, jackpotId, amount, now);
    }
}
