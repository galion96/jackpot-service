package io.galion.jackpot.infrastructure.web.dto;

import io.galion.jackpot.infrastructure.json.JackpotConfigurationDto;
import java.math.BigDecimal;
import java.time.Instant;

public record JackpotResponse(String jackpotId,
                              BigDecimal currentPool,
                              BigDecimal currentWinChancePercentage,
                              JackpotConfigurationDto configuration,
                              Instant configurationSince,
                              PendingConfigurationView pendingConfiguration) {

    public record PendingConfigurationView(JackpotConfigurationDto configuration, Instant scheduledAt) {
    }
}
