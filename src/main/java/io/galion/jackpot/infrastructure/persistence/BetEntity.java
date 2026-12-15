package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.domain.model.BetStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bets")
class BetEntity {

    @Id
    @Column(name = "bet_id", length = 64)
    private String betId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "jackpot_id", nullable = false, length = 64)
    private String jackpotId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private BetStatus status;

    @Column(name = "reward_won")
    private Boolean rewardWon;

    @Column(name = "reward_evaluated_at")
    private Instant rewardEvaluatedAt;

    protected BetEntity() {
    }

    BetEntity(String betId, String userId, String jackpotId, BigDecimal amount, Instant createdAt,
              BetStatus status, Boolean rewardWon, Instant rewardEvaluatedAt) {
        this.betId = betId;
        this.userId = userId;
        this.jackpotId = jackpotId;
        this.amount = amount;
        this.createdAt = createdAt;
        this.status = status;
        this.rewardWon = rewardWon;
        this.rewardEvaluatedAt = rewardEvaluatedAt;
    }

    void update(BetStatus status, Boolean rewardWon, Instant rewardEvaluatedAt) {
        this.status = status;
        this.rewardWon = rewardWon;
        this.rewardEvaluatedAt = rewardEvaluatedAt;
    }

    String getBetId() {
        return betId;
    }

    String getUserId() {
        return userId;
    }

    String getJackpotId() {
        return jackpotId;
    }

    BigDecimal getAmount() {
        return amount;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    BetStatus getStatus() {
        return status;
    }

    Boolean getRewardWon() {
        return rewardWon;
    }

    Instant getRewardEvaluatedAt() {
        return rewardEvaluatedAt;
    }
}
