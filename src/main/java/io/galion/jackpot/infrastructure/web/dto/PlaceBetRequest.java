package io.galion.jackpot.infrastructure.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PlaceBetRequest(
    @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9._:-]+") @Schema(example = "bet-1001") String betId,
    @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9._:-]+") @Schema(example = "user-42") String userId,
    @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9._:-]+") @Schema(example = "jackpot-fixed") String jackpotId,
    @NotNull @Positive @Digits(integer = 17, fraction = 2) @Schema(example = "100.00") BigDecimal betAmount
) {
}
