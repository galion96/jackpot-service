package io.galion.jackpot.infrastructure.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record JackpotConfigurationRequest(
    @NotNull @DecimalMin("0") @Schema(example = "1000.00") BigDecimal initialPool,
    @NotNull @Valid ContributionPolicyDto contribution,
    @NotNull @Valid RewardPolicyDto reward
) {
}
