package io.galion.jackpot.application.port;

import io.galion.jackpot.domain.model.Jackpot;

import java.util.List;
import java.util.Optional;

public interface JackpotRepository {

    Optional<Jackpot> findById(String jackpotId);

    /** Loads the jackpot with a write lock held for the rest of the transaction. */
    Optional<Jackpot> findByIdForUpdate(String jackpotId);

    List<Jackpot> findAll();

    boolean existsById(String jackpotId);

    Jackpot save(Jackpot jackpot);
}
