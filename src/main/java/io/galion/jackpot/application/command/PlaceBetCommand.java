package io.galion.jackpot.application.command;

import java.math.BigDecimal;

public record PlaceBetCommand(String betId, String userId, String jackpotId, BigDecimal amount) {
}
