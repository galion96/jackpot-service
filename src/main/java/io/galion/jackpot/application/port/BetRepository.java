package io.galion.jackpot.application.port;

import io.galion.jackpot.domain.model.Bet;

import java.util.Optional;

public interface BetRepository {

    Optional<Bet> findById(String betId);

    /** Loads the bet with a write lock held for the rest of the transaction. */
    Optional<Bet> findByIdForUpdate(String betId);

    Bet save(Bet bet);
}
