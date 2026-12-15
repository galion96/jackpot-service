package io.galion.jackpot.application.service;

import io.galion.jackpot.application.command.BetDetails;
import io.galion.jackpot.application.command.PlaceBetCommand;
import io.galion.jackpot.application.port.BetEventPublisher;
import io.galion.jackpot.application.port.BetRepository;
import io.galion.jackpot.application.port.ContributionRepository;
import io.galion.jackpot.application.port.RewardRepository;
import io.galion.jackpot.domain.exception.BetConflictException;
import io.galion.jackpot.domain.exception.BetNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class PlaceBetService {

    private final BetRepository bets;
    private final ContributionRepository contributions;
    private final RewardRepository rewards;
    private final BetEventPublisher publisher;
    private final Clock clock;

    public PlaceBetService(BetRepository bets, ContributionRepository contributions, RewardRepository rewards,
                           BetEventPublisher publisher, Clock clock) {
        this.bets = bets;
        this.contributions = contributions;
        this.rewards = rewards;
        this.publisher = publisher;
        this.clock = clock;
    }

    /**
     * Stores the bet and publishes it. Re-sending an identical bet is a no-op that returns
     * the stored bet; a bet with the same id but different data is rejected.
     */
    @Transactional
    public Bet place(PlaceBetCommand command) {
        return bets.findByIdForUpdate(command.betId())
            .map(existing -> requireSame(existing, command))
            .orElseGet(() -> placeNew(command));
    }

    @Transactional(readOnly = true)
    public BetDetails details(String betId) {
        Bet bet = bets.findById(betId).orElseThrow(() -> new BetNotFoundException(betId));
        return new BetDetails(bet, contributions.findByBetId(betId), rewards.findByBetId(betId));
    }

    private Bet placeNew(PlaceBetCommand command) {
        Bet bet = Bet.received(command.betId(), command.userId(), command.jackpotId(), command.amount(), clock.instant());
        Bet saved = bets.save(bet);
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
