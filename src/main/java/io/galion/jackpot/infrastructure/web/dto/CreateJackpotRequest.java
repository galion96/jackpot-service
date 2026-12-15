package io.galion.jackpot.infrastructure.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateJackpotRequest(
    @NotBlank @Size(max = 64) @Schema(example = "jackpot-fixed") String jackpotId,
    @NotNull @Schema(example = "1000.00") BigDecimal initialPool,
    @NotNull @Valid ContributionPolicyDto contribution,
    @NotNull @Valid RewardPolicyDto reward
) {

    public JackpotConfigurationRequest configuration() {
        return new JackpotConfigurationRequest(initialPool, contribution, reward);
    }
}
