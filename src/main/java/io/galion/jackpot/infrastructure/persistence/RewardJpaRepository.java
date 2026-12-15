package io.galion.jackpot.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface RewardJpaRepository extends JpaRepository<RewardEntity, Long> {

    Optional<RewardEntity> findByBetId(String betId);
}
