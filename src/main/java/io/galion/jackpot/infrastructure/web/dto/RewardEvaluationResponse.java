package io.galion.jackpot.infrastructure.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record RewardEvaluationResponse(String betId,
                                       String jackpotId,
                                       boolean won,
                                       BigDecimal rewardAmount,
                                       Instant evaluatedAt) {
}
