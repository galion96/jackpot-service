package io.galion.jackpot.infrastructure.web.dto;

import io.galion.jackpot.application.command.BetDetails;
import io.galion.jackpot.application.command.CreateJackpotCommand;
import io.galion.jackpot.application.command.RewardEvaluation;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.ContributionPolicy;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import io.galion.jackpot.domain.policy.RewardPolicy;
import io.galion.jackpot.domain.policy.VariableChanceReward;
import io.galion.jackpot.domain.policy.VariableContribution;

import java.util.Optional;

public final class PolicyMapper {

    private PolicyMapper() {
    }

    public static CreateJackpotCommand toCommand(CreateJackpotRequest request) {
        return new CreateJackpotCommand(request.jackpotId(), toDomain(request.configuration()));
    }

    public static JackpotConfiguration toDomain(JackpotConfigurationRequest request) {
        return new JackpotConfiguration(request.initialPool(), toDomain(request.contribution()), toDomain(request.reward()));
    }

    public static ContributionPolicy toDomain(ContributionPolicyDto dto) {
        return switch (dto) {
            case ContributionPolicyDto.Fixed f -> new FixedContribution(f.percentage());
            case ContributionPolicyDto.Variable v ->
                new VariableContribution(v.initialPercentage(), v.minimumPercentage(), v.decreasePerPoolUnit());
        };
    }

    public static RewardPolicy toDomain(RewardPolicyDto dto) {
        return switch (dto) {
            case RewardPolicyDto.Fixed f -> new FixedChanceReward(f.chancePercentage());
            case RewardPolicyDto.Variable v ->
                new VariableChanceReward(v.initialChancePercentage(), v.increasePerPoolUnit(), v.poolLimit());
        };
    }

    public static ContributionPolicyDto toDto(ContributionPolicy policy) {
        return switch (policy) {
            case FixedContribution f -> new ContributionPolicyDto.Fixed(f.percentage());
            case VariableContribution v ->
                new ContributionPolicyDto.Variable(v.initialPercentage(), v.minimumPercentage(), v.decreasePerPoolUnit());
        };
    }

    public static RewardPolicyDto toDto(RewardPolicy policy) {
        return switch (policy) {
            case FixedChanceReward f -> new RewardPolicyDto.Fixed(f.chancePercentage());
            case VariableChanceReward v ->
                new RewardPolicyDto.Variable(v.initialChancePercentage(), v.increasePerPoolUnit(), v.poolLimit());
        };
    }

    public static JackpotResponse toResponse(Jackpot jackpot) {
        return new JackpotResponse(
            jackpot.id(),
            jackpot.currentPool(),
            jackpot.winChancePercentage(),
            toView(jackpot.configuration()),
            jackpot.configurationSince(),
            jackpot.pendingConfiguration()
                .map(p -> new JackpotResponse.PendingConfigurationView(toView(p.configuration()), p.scheduledAt()))
                .orElse(null));
    }

    public static BetResponse toResponse(Bet bet) {
        return toResponse(new BetDetails(bet, Optional.empty(), Optional.empty()));
    }

    public static BetResponse toResponse(BetDetails details) {
        Bet bet = details.bet();
        return new BetResponse(
            bet.betId(), bet.userId(), bet.jackpotId(), bet.amount(), bet.status(), bet.createdAt(),
            details.contribution()
                .map(c -> new BetResponse.ContributionView(c.contributionAmount(), c.currentJackpotAmount(), c.createdAt()))
                .orElse(null),
            details.reward()
                .map(r -> new BetResponse.RewardView(r.rewardAmount(), r.createdAt()))
                .orElse(null));
    }

    public static RewardEvaluationResponse toResponse(RewardEvaluation evaluation) {
        return new RewardEvaluationResponse(evaluation.betId(), evaluation.jackpotId(), evaluation.won(),
            evaluation.rewardAmount().orElse(null), evaluation.evaluatedAt());
    }

    private static JackpotResponse.ConfigurationView toView(JackpotConfiguration configuration) {
        return new JackpotResponse.ConfigurationView(configuration.initialPool(),
            toDto(configuration.contributionPolicy()), toDto(configuration.rewardPolicy()));
    }
}
