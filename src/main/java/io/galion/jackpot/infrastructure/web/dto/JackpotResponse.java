package io.galion.jackpot.infrastructure.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record JackpotResponse(String jackpotId,
                              BigDecimal currentPool,
                              BigDecimal currentWinChancePercentage,
                              ConfigurationView configuration,
                              Instant configurationSince,
                              PendingConfigurationView pendingConfiguration) {

    public record ConfigurationView(BigDecimal initialPool, ContributionPolicyDto contribution, RewardPolicyDto reward) {
    }

    public record PendingConfigurationView(ConfigurationView configuration, Instant scheduledAt) {
    }
}
