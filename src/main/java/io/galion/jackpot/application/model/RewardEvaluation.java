package io.galion.jackpot.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public record RewardEvaluation(String betId, String jackpotId, Optional<BigDecimal> rewardAmount, Instant evaluatedAt) {

    public static RewardEvaluation won(String betId, String jackpotId, BigDecimal amount, Instant at) {
        return new RewardEvaluation(betId, jackpotId, Optional.of(amount), at);
    }

    public static RewardEvaluation lost(String betId, String jackpotId, Instant at) {
        return new RewardEvaluation(betId, jackpotId, Optional.empty(), at);
    }

    public boolean won() {
        return rewardAmount.isPresent();
    }
}
