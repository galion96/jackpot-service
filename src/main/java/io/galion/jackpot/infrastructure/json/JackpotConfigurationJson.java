package io.galion.jackpot.infrastructure.json;

import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.ContributionPolicy;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import io.galion.jackpot.domain.policy.RewardPolicy;
import io.galion.jackpot.domain.policy.VariableChanceReward;
import io.galion.jackpot.domain.policy.VariableContribution;

/**
 * The one JSON shape of a jackpot configuration, shared by the REST API, the seed file and
 * the database column. A new policy type is added here, in the DTO subtypes and in the domain.
 */
public final class JackpotConfigurationJson {

    private JackpotConfigurationJson() {
    }

    public static JackpotConfiguration toDomain(JackpotConfigurationDto dto) {
        return new JackpotConfiguration(dto.initialPool(), toDomain(dto.contribution()), toDomain(dto.reward()));
    }

    public static JackpotConfigurationDto toDto(JackpotConfiguration configuration) {
        return new JackpotConfigurationDto(configuration.initialPool(),
            toDto(configuration.contributionPolicy()), toDto(configuration.rewardPolicy()));
    }

    static ContributionPolicy toDomain(ContributionPolicyDto dto) {
        return switch (dto) {
            case ContributionPolicyDto.Fixed f -> new FixedContribution(f.percentage());
            case ContributionPolicyDto.Variable v ->
                new VariableContribution(v.initialPercentage(), v.minimumPercentage(), v.decreasePerPoolUnit());
        };
    }

    static RewardPolicy toDomain(RewardPolicyDto dto) {
        return switch (dto) {
            case RewardPolicyDto.Fixed f -> new FixedChanceReward(f.chancePercentage());
            case RewardPolicyDto.Variable v ->
                new VariableChanceReward(v.initialChancePercentage(), v.increasePerPoolUnit(), v.poolLimit());
        };
    }

    static ContributionPolicyDto toDto(ContributionPolicy policy) {
        return switch (policy) {
            case FixedContribution f -> new ContributionPolicyDto.Fixed(f.percentage());
            case VariableContribution v ->
                new ContributionPolicyDto.Variable(v.initialPercentage(), v.minimumPercentage(), v.decreasePerPoolUnit());
        };
    }

    static RewardPolicyDto toDto(RewardPolicy policy) {
        return switch (policy) {
            case FixedChanceReward f -> new RewardPolicyDto.Fixed(f.chancePercentage());
            case VariableChanceReward v ->
                new RewardPolicyDto.Variable(v.initialChancePercentage(), v.increasePerPoolUnit(), v.poolLimit());
        };
    }
}
