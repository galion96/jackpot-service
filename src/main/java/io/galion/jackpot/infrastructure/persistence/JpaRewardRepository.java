package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.application.port.RewardRepository;
import io.galion.jackpot.domain.model.JackpotReward;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class JpaRewardRepository implements RewardRepository {

    private final RewardJpaRepository jpa;

    JpaRewardRepository(RewardJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<JackpotReward> findByBetId(String betId) {
        return jpa.findByBetId(betId).map(JpaRewardRepository::toDomain);
    }

    @Override
    public JackpotReward save(JackpotReward r) {
        jpa.save(new RewardEntity(r.betId(), r.userId(), r.jackpotId(), r.rewardAmount(), r.createdAt()));
        return r;
    }

    private static JackpotReward toDomain(RewardEntity e) {
        return new JackpotReward(e.getBetId(), e.getUserId(), e.getJackpotId(), e.getRewardAmount(), e.getCreatedAt());
    }
}
