package io.galion.jackpot.infrastructure.web.dto;

import io.galion.jackpot.domain.model.BetStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BetResponse(String betId,
                          String userId,
                          String jackpotId,
                          BigDecimal betAmount,
                          BetStatus status,
                          Instant createdAt,
                          ContributionView contribution,
                          RewardView reward) {

    public record ContributionView(BigDecimal contributionAmount, BigDecimal jackpotAmountAfter, Instant createdAt) {
    }

    public record RewardView(BigDecimal rewardAmount, Instant createdAt) {
    }
}
