package io.galion.jackpot.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = ContributionPolicyDto.Fixed.class, name = "FIXED"),
    @JsonSubTypes.Type(value = ContributionPolicyDto.Variable.class, name = "VARIABLE")
})
@Schema(description = "How much of each bet's stake goes into the pool", discriminatorProperty = "type",
    oneOf = {ContributionPolicyDto.Fixed.class, ContributionPolicyDto.Variable.class})
public sealed interface ContributionPolicyDto permits ContributionPolicyDto.Fixed, ContributionPolicyDto.Variable {

    @Schema(name = "FixedContribution", description = "Fixed percentage of the stake")
    record Fixed(
        @NotNull @DecimalMin("0") @DecimalMax("100") @Schema(example = "5") BigDecimal percentage
    ) implements ContributionPolicyDto {
    }

    @Schema(name = "VariableContribution",
        description = "Starts at initialPercentage and drops by decreasePerPoolUnit percentage points "
            + "per currency unit of pool growth, never below minimumPercentage")
    record Variable(
        @NotNull @DecimalMin("0") @DecimalMax("100") @Schema(example = "10") BigDecimal initialPercentage,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Schema(example = "2") BigDecimal minimumPercentage,
        @NotNull @DecimalMin("0") @Schema(example = "0.002") BigDecimal decreasePerPoolUnit
    ) implements ContributionPolicyDto {

        @AssertTrue(message = "minimumPercentage must not exceed initialPercentage")
        @Schema(hidden = true)
        public boolean isMinimumWithinInitial() {
            return initialPercentage == null || minimumPercentage == null
                || minimumPercentage.compareTo(initialPercentage) <= 0;
        }
    }
}
