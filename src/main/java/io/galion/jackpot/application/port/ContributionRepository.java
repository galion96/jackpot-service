package io.galion.jackpot.application.port;

import io.galion.jackpot.domain.model.JackpotContribution;

import java.util.Optional;

public interface ContributionRepository {

    Optional<JackpotContribution> findByBetId(String betId);

    JackpotContribution save(JackpotContribution contribution);
}
