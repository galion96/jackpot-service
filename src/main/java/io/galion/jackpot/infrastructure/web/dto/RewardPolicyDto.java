package io.galion.jackpot.infrastructure.web.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = RewardPolicyDto.Fixed.class, name = "FIXED"),
    @JsonSubTypes.Type(value = RewardPolicyDto.Variable.class, name = "VARIABLE")
})
@Schema(description = "Chance that a contributing bet wins the jackpot", discriminatorProperty = "type",
    oneOf = {RewardPolicyDto.Fixed.class, RewardPolicyDto.Variable.class})
public sealed interface RewardPolicyDto permits RewardPolicyDto.Fixed, RewardPolicyDto.Variable {

    @Schema(name = "FixedChanceReward", description = "Fixed win chance in percent")
    record Fixed(
        @NotNull @DecimalMin("0") @DecimalMax("100") @Schema(example = "1") BigDecimal chancePercentage
    ) implements RewardPolicyDto {
    }

    @Schema(name = "VariableChanceReward",
        description = "Starts at initialChancePercentage and grows by increasePerPoolUnit percentage points "
            + "per currency unit of pool growth; 100 % once the pool reaches poolLimit")
    record Variable(
        @NotNull @DecimalMin("0") @DecimalMax("100") @Schema(example = "0.5") BigDecimal initialChancePercentage,
        @NotNull @DecimalMin("0") @Schema(example = "0.01") BigDecimal increasePerPoolUnit,
        @NotNull @Positive @Schema(example = "15000.00") BigDecimal poolLimit
    ) implements RewardPolicyDto {
    }
}
