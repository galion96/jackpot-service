package io.galion.jackpot.application.service;

import io.galion.jackpot.application.model.PlaceBetCommand;
import io.galion.jackpot.application.port.BetRepository;
import io.galion.jackpot.application.port.ContributionRepository;
import io.galion.jackpot.application.port.JackpotRepository;
import io.galion.jackpot.domain.exception.JackpotNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.BetStatus;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotContribution;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

@Service
public class ContributeBetService {

    private static final Logger log = LoggerFactory.getLogger(ContributeBetService.class);

    private final BetRepository bets;
    private final JackpotRepository jackpots;
    private final ContributionRepository contributions;
    private final Clock clock;

    public ContributeBetService(BetRepository bets, JackpotRepository jackpots,
                                ContributionRepository contributions, Clock clock) {
        this.bets = bets;
        this.jackpots = jackpots;
        this.contributions = contributions;
        this.clock = clock;
    }

    /**
     * Applies a consumed bet to its jackpot pool exactly once. A bet that was already
     * contributed (redelivery) is skipped; a bet for an unknown jackpot is rejected.
     */
    @Transactional
    public Optional<JackpotContribution> contribute(PlaceBetCommand command) {
        Bet bet = bets.findByIdForUpdate(command.betId())
            .orElseGet(() -> bets.save(command.toBet(clock.instant())));
        if (bet.status() != BetStatus.RECEIVED) {
            log.info("Bet {} already contributed, skipping redelivery", bet.betId());
            return Optional.empty();
        }

        Jackpot jackpot = jackpots.findByIdForUpdate(bet.jackpotId())
            .orElseThrow(() -> new JackpotNotFoundException(bet.jackpotId()));
        BigDecimal contributed = jackpot.contribute(bet.amount());
        jackpots.save(jackpot);

        JackpotContribution contribution = contributions.save(new JackpotContribution(
            bet.betId(), bet.userId(), jackpot.id(), bet.amount(), contributed, jackpot.currentPool(), clock.instant()));
        bet.markContributed();
        bets.save(bet);
        log.info("Bet {} contributed {} to jackpot {} (pool now {})", bet.betId(), contributed, jackpot.id(), jackpot.currentPool());
        return Optional.of(contribution);
    }
}
