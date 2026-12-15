package io.galion.jackpot.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public final class Bet {

    private final String betId;
    private final String userId;
    private final String jackpotId;
    private final BigDecimal amount;
    private final Instant createdAt;
    private BetStatus status;
    private Boolean rewardWon;
    private Instant rewardEvaluatedAt;

    public Bet(String betId, String userId, String jackpotId, BigDecimal amount, Instant createdAt,
               BetStatus status, Boolean rewardWon, Instant rewardEvaluatedAt) {
        this.betId = requireText(betId, "betId");
        this.userId = requireText(userId, "userId");
        this.jackpotId = requireText(jackpotId, "jackpotId");
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        this.amount = Amounts.money(amount);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.status = Objects.requireNonNull(status, "status");
        this.rewardWon = rewardWon;
        this.rewardEvaluatedAt = rewardEvaluatedAt;
    }

    public static Bet received(String betId, String userId, String jackpotId, BigDecimal amount, Instant now) {
        return new Bet(betId, userId, jackpotId, amount, now, BetStatus.RECEIVED, null, null);
    }

    public boolean sameAs(String userId, String jackpotId, BigDecimal amount) {
        return this.userId.equals(userId)
            && this.jackpotId.equals(jackpotId)
            && this.amount.compareTo(Amounts.money(amount)) == 0;
    }

    public void markContributed() {
        if (status != BetStatus.RECEIVED) {
            throw new IllegalStateException("Bet %s is already %s".formatted(betId, status));
        }
        status = BetStatus.CONTRIBUTED;
    }

    public void markRewardEvaluated(boolean won, Instant at) {
        if (status != BetStatus.CONTRIBUTED) {
            throw new IllegalStateException("Bet %s cannot be evaluated while %s".formatted(betId, status));
        }
        status = BetStatus.REWARD_EVALUATED;
        rewardWon = won;
        rewardEvaluatedAt = Objects.requireNonNull(at, "at");
    }

    public String betId() {
        return betId;
    }

    public String userId() {
        return userId;
    }

    public String jackpotId() {
        return jackpotId;
    }

    public BigDecimal amount() {
        return amount;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public BetStatus status() {
        return status;
    }

    public Boolean rewardWon() {
        return rewardWon;
    }

    public Instant rewardEvaluatedAt() {
        return rewardEvaluatedAt;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}
