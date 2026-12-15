package io.galion.jackpot.infrastructure.web.dto;

import io.galion.jackpot.application.model.BetDetails;
import io.galion.jackpot.application.model.CreateJackpotCommand;
import io.galion.jackpot.application.model.RewardEvaluation;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.infrastructure.json.JackpotConfigurationJson;

import java.util.Optional;

public final class ApiMapper {

    private ApiMapper() {
    }

    public static CreateJackpotCommand toCommand(CreateJackpotRequest request) {
        return new CreateJackpotCommand(request.jackpotId(), JackpotConfigurationJson.toDomain(request.configuration()));
    }

    public static JackpotResponse toResponse(Jackpot jackpot) {
        return new JackpotResponse(
            jackpot.id(),
            jackpot.currentPool(),
            jackpot.winChancePercentage(),
            JackpotConfigurationJson.toDto(jackpot.configuration()),
            jackpot.configurationSince(),
            jackpot.pendingConfiguration()
                .map(p -> new JackpotResponse.PendingConfigurationView(JackpotConfigurationJson.toDto(p.configuration()), p.scheduledAt()))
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
}
