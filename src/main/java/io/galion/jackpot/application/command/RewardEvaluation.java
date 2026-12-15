package io.galion.jackpot.application.command;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public record RewardEvaluation(String betId,
                               String jackpotId,
                               boolean won,
                               Optional<BigDecimal> rewardAmount,
                               Instant evaluatedAt) {

    public static RewardEvaluation won(String betId, String jackpotId, BigDecimal amount, Instant at) {
        return new RewardEvaluation(betId, jackpotId, true, Optional.of(amount), at);
    }

    public static RewardEvaluation lost(String betId, String jackpotId, Instant at) {
        return new RewardEvaluation(betId, jackpotId, false, Optional.empty(), at);
    }
}
