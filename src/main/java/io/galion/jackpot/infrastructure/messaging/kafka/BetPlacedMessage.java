package io.galion.jackpot.infrastructure.messaging.kafka;

import java.math.BigDecimal;

/** Wire format of a bet on the {@code jackpot-bets} topic. */
public record BetPlacedMessage(String betId, String userId, String jackpotId, BigDecimal betAmount) {
}
