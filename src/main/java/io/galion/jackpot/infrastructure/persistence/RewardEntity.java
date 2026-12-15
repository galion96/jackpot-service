package io.galion.jackpot.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "jackpot_rewards")
class RewardEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "bet_id", nullable = false, unique = true, length = 64)
    private String betId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "jackpot_id", nullable = false, length = 64)
    private String jackpotId;

    @Column(name = "reward_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal rewardAmount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RewardEntity() {
    }

    RewardEntity(String betId, String userId, String jackpotId, BigDecimal rewardAmount, Instant createdAt) {
        this.betId = betId;
        this.userId = userId;
        this.jackpotId = jackpotId;
        this.rewardAmount = rewardAmount;
        this.createdAt = createdAt;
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

    BigDecimal getRewardAmount() {
        return rewardAmount;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
