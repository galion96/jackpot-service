package io.galion.jackpot.domain.model;

import java.math.BigDecimal;
import java.time.Instant;

public record JackpotReward(String betId,
                            String userId,
                            String jackpotId,
                            BigDecimal rewardAmount,
                            Instant createdAt) {
}
