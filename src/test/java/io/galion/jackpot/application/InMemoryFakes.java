package io.galion.jackpot.application;

import io.galion.jackpot.application.port.BetEventPublisher;
import io.galion.jackpot.application.port.BetRepository;
import io.galion.jackpot.application.port.ContributionRepository;
import io.galion.jackpot.application.port.JackpotRepository;
import io.galion.jackpot.application.port.RandomSource;
import io.galion.jackpot.application.port.RewardRepository;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotContribution;
import io.galion.jackpot.domain.model.JackpotReward;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Plain in-memory ports so application services can be tested without Spring or a database. */
final class InMemoryFakes {

    private InMemoryFakes() {
    }

    static final class Bets implements BetRepository {
        final Map<String, Bet> store = new LinkedHashMap<>();

        @Override
        public Optional<Bet> findById(String betId) {
            return Optional.ofNullable(store.get(betId));
        }

        @Override
        public Optional<Bet> findByIdForUpdate(String betId) {
            return findById(betId);
        }

        @Override
        public Bet save(Bet bet) {
            store.put(bet.betId(), bet);
            return bet;
        }
    }

    static final class Jackpots implements JackpotRepository {
        final Map<String, Jackpot> store = new LinkedHashMap<>();

        @Override
        public Optional<Jackpot> findById(String jackpotId) {
            return Optional.ofNullable(store.get(jackpotId));
        }

        @Override
        public Optional<Jackpot> findByIdForUpdate(String jackpotId) {
            return findById(jackpotId);
        }

        @Override
        public List<Jackpot> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public boolean existsById(String jackpotId) {
            return store.containsKey(jackpotId);
        }

        @Override
        public Jackpot save(Jackpot jackpot) {
            store.put(jackpot.id(), jackpot);
            return jackpot;
        }
    }

    static final class Contributions implements ContributionRepository {
        final List<JackpotContribution> store = new ArrayList<>();

        @Override
        public Optional<JackpotContribution> findByBetId(String betId) {
            return store.stream().filter(c -> c.betId().equals(betId)).findFirst();
        }

        @Override
        public JackpotContribution save(JackpotContribution contribution) {
            store.add(contribution);
            return contribution;
        }
    }

    static final class Rewards implements RewardRepository {
        final List<JackpotReward> store = new ArrayList<>();

        @Override
        public Optional<JackpotReward> findByBetId(String betId) {
            return store.stream().filter(r -> r.betId().equals(betId)).findFirst();
        }

        @Override
        public JackpotReward save(JackpotReward reward) {
            store.add(reward);
            return reward;
        }
    }

    static final class Published implements BetEventPublisher {
        final List<Bet> bets = new ArrayList<>();

        @Override
        public void publishBetPlaced(Bet bet) {
            bets.add(bet);
        }
    }

    static RandomSource rolling(double roll) {
        return () -> roll;
    }

    /** Runs callbacks directly; the fakes need no transaction. */
    static TransactionTemplate noTransaction() {
        return new TransactionTemplate(new AbstractPlatformTransactionManager() {
            @Override
            protected Object doGetTransaction() {
                return new Object();
            }

            @Override
            protected void doBegin(Object transaction, TransactionDefinition definition) {
            }

            @Override
            protected void doCommit(DefaultTransactionStatus status) {
            }

            @Override
            protected void doRollback(DefaultTransactionStatus status) {
            }
        });
    }
}
