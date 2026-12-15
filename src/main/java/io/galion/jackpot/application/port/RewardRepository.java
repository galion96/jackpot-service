package io.galion.jackpot.application.port;

import io.galion.jackpot.domain.model.JackpotReward;

import java.util.Optional;

public interface RewardRepository {

    Optional<JackpotReward> findByBetId(String betId);

    JackpotReward save(JackpotReward reward);
}
