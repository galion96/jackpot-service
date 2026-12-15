package io.galion.jackpot.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface ContributionJpaRepository extends JpaRepository<ContributionEntity, Long> {

    Optional<ContributionEntity> findByBetId(String betId);
}
