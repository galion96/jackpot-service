package io.galion.jackpot.application.command;

import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.JackpotContribution;
import io.galion.jackpot.domain.model.JackpotReward;

import java.util.Optional;

public record BetDetails(Bet bet, Optional<JackpotContribution> contribution, Optional<JackpotReward> reward) {
}
