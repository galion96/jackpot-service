package io.galion.jackpot.infrastructure.json;

import io.galion.jackpot.infrastructure.json.RewardPolicyDto;
import io.galion.jackpot.infrastructure.json.ContributionPolicyDto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Initial pool plus one contribution and one reward policy; used on input and output. */
public record JackpotConfigurationDto(
    @NotNull @DecimalMin("0") @Schema(example = "1000.00") BigDecimal initialPool,
    @NotNull @Valid ContributionPolicyDto contribution,
    @NotNull @Valid RewardPolicyDto reward
) {
}
