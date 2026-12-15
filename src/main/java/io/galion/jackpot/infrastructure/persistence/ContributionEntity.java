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
@Table(name = "jackpot_contributions")
class ContributionEntity {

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

    @Column(name = "stake_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal stakeAmount;

    @Column(name = "contribution_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal contributionAmount;

    @Column(name = "current_jackpot_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal currentJackpotAmount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ContributionEntity() {
    }

    ContributionEntity(String betId, String userId, String jackpotId, BigDecimal stakeAmount,
                       BigDecimal contributionAmount, BigDecimal currentJackpotAmount, Instant createdAt) {
        this.betId = betId;
        this.userId = userId;
        this.jackpotId = jackpotId;
        this.stakeAmount = stakeAmount;
        this.contributionAmount = contributionAmount;
        this.currentJackpotAmount = currentJackpotAmount;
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

    BigDecimal getStakeAmount() {
        return stakeAmount;
    }

    BigDecimal getContributionAmount() {
        return contributionAmount;
    }

    BigDecimal getCurrentJackpotAmount() {
        return currentJackpotAmount;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
