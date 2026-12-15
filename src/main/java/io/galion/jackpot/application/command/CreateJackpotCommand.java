package io.galion.jackpot.application.command;

import io.galion.jackpot.domain.model.JackpotConfiguration;

public record CreateJackpotCommand(String jackpotId, JackpotConfiguration configuration) {
}
