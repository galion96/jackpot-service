package io.galion.jackpot.application.service;

import io.galion.jackpot.application.model.BetDetails;
import io.galion.jackpot.application.model.PlaceBetCommand;
import io.galion.jackpot.application.port.BetEventPublisher;
import io.galion.jackpot.application.port.BetRepository;
import io.galion.jackpot.application.port.ContributionRepository;
import io.galion.jackpot.application.port.JackpotRepository;
import io.galion.jackpot.application.port.RewardRepository;
import io.galion.jackpot.domain.exception.BetConflictException;
import io.galion.jackpot.domain.exception.BetNotFoundException;
import io.galion.jackpot.domain.exception.JackpotNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.Optional;

@Service
public class PlaceBetService {

    private final BetRepository bets;
    private final JackpotRepository jackpots;
    private final ContributionRepository contributions;
    private final RewardRepository rewards;
    private final BetEventPublisher publisher;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public PlaceBetService(BetRepository bets, JackpotRepository jackpots, ContributionRepository contributions,
                           RewardRepository rewards, BetEventPublisher publisher, TransactionTemplate transaction,
                           Clock clock) {
        this.bets = bets;
        this.jackpots = jackpots;
        this.contributions = contributions;
        this.rewards = rewards;
        this.publisher = publisher;
        this.transaction = transaction;
        this.clock = clock;
    }

    /**
     * Stores the bet and publishes it. Re-sending an identical bet is a no-op that returns
     * the stored bet; a bet with the same id but different data is rejected. Two concurrent
     * first submissions race on the primary key: the loser re-reads and gets the same answer.
     */
    public Bet place(PlaceBetCommand command) {
        try {
            return transaction.execute(status -> placeOrReturnExisting(command));
        } catch (DataIntegrityViolationException raceLost) {
            return transaction.execute(status -> bets.findById(command.betId())
                .map(existing -> requireSame(existing, command))
                .orElseThrow(() -> raceLost));
        }
    }

    @Transactional(readOnly = true)
    public BetDetails details(String betId) {
        Bet bet = bets.findById(betId).orElseThrow(() -> new BetNotFoundException(betId));
        return switch (bet.status()) {
            case RECEIVED -> new BetDetails(bet, Optional.empty(), Optional.empty());
            case CONTRIBUTED -> new BetDetails(bet, contributions.findByBetId(betId), Optional.empty());
            case REWARD_EVALUATED -> new BetDetails(bet, contributions.findByBetId(betId), rewards.findByBetId(betId));
        };
    }

    private Bet placeOrReturnExisting(PlaceBetCommand command) {
        return bets.findByIdForUpdate(command.betId())
            .map(existing -> requireSame(existing, command))
            .orElseGet(() -> placeNew(command));
    }

    private Bet placeNew(PlaceBetCommand command) {
        if (!jackpots.existsById(command.jackpotId())) {
            throw new JackpotNotFoundException(command.jackpotId());
        }
        Bet saved = bets.save(command.toBet(clock.instant()));
        publisher.publishBetPlaced(saved);
        return saved;
    }

    private static Bet requireSame(Bet existing, PlaceBetCommand command) {
        if (!existing.sameAs(command.userId(), command.jackpotId(), command.amount())) {
            throw new BetConflictException(command.betId());
        }
        return existing;
    }
}
