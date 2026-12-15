package io.galion.jackpot.domain.model;

import java.math.BigDecimal;
import java.time.Instant;

public record JackpotContribution(String betId,
                                  String userId,
                                  String jackpotId,
                                  BigDecimal stakeAmount,
                                  BigDecimal contributionAmount,
                                  BigDecimal currentJackpotAmount,
                                  Instant createdAt) {
}
