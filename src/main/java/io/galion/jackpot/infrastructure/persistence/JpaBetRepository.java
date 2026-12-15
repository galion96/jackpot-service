package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.application.port.BetRepository;
import io.galion.jackpot.domain.model.Bet;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class JpaBetRepository implements BetRepository {

    private final BetJpaRepository jpa;

    JpaBetRepository(BetJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Bet> findById(String betId) {
        return jpa.findById(betId).map(JpaBetRepository::toDomain);
    }

    @Override
    public Optional<Bet> findByIdForUpdate(String betId) {
        return jpa.findByIdForUpdate(betId).map(JpaBetRepository::toDomain);
    }

    @Override
    public Bet save(Bet bet) {
        BetEntity entity = jpa.findById(bet.betId())
            .map(existing -> {
                existing.update(bet.status(), bet.rewardWon(), bet.rewardEvaluatedAt());
                return existing;
            })
            .orElseGet(() -> new BetEntity(bet.betId(), bet.userId(), bet.jackpotId(), bet.amount(),
                bet.createdAt(), bet.status(), bet.rewardWon(), bet.rewardEvaluatedAt()));
        return toDomain(jpa.save(entity));
    }

    private static Bet toDomain(BetEntity e) {
        return new Bet(e.getBetId(), e.getUserId(), e.getJackpotId(), e.getAmount(), e.getCreatedAt(),
            e.getStatus(), e.getRewardWon(), e.getRewardEvaluatedAt());
    }
}
