package io.galion.jackpot.infrastructure.web.dto;

import io.galion.jackpot.infrastructure.json.JackpotConfigurationDto;
import io.galion.jackpot.infrastructure.json.RewardPolicyDto;
import io.galion.jackpot.infrastructure.json.ContributionPolicyDto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateJackpotRequest(
    @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9._:-]+") @Schema(example = "jackpot-fixed") String jackpotId,
    @NotNull @DecimalMin("0") @Schema(example = "1000.00") BigDecimal initialPool,
    @NotNull @Valid ContributionPolicyDto contribution,
    @NotNull @Valid RewardPolicyDto reward
) {

    public JackpotConfigurationDto configuration() {
        return new JackpotConfigurationDto(initialPool, contribution, reward);
    }
}
