package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.application.port.ContributionRepository;
import io.galion.jackpot.domain.model.JackpotContribution;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class JpaContributionRepository implements ContributionRepository {

    private final ContributionJpaRepository jpa;

    JpaContributionRepository(ContributionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<JackpotContribution> findByBetId(String betId) {
        return jpa.findByBetId(betId).map(JpaContributionRepository::toDomain);
    }

    @Override
    public JackpotContribution save(JackpotContribution c) {
        jpa.save(new ContributionEntity(c.betId(), c.userId(), c.jackpotId(), c.stakeAmount(),
            c.contributionAmount(), c.currentJackpotAmount(), c.createdAt()));
        return c;
    }

    private static JackpotContribution toDomain(ContributionEntity e) {
        return new JackpotContribution(e.getBetId(), e.getUserId(), e.getJackpotId(), e.getStakeAmount(),
            e.getContributionAmount(), e.getCurrentJackpotAmount(), e.getCreatedAt());
    }
}
