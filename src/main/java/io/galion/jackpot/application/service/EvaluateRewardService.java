package io.galion.jackpot.application.service;

import io.galion.jackpot.application.command.RewardEvaluation;
import io.galion.jackpot.application.port.BetRepository;
import io.galion.jackpot.application.port.JackpotRepository;
import io.galion.jackpot.application.port.RandomSource;
import io.galion.jackpot.application.port.RewardRepository;
import io.galion.jackpot.domain.exception.BetNotContributedException;
import io.galion.jackpot.domain.exception.BetNotFoundException;
import io.galion.jackpot.domain.exception.JackpotNotFoundException;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.JackpotReward;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

@Service
public class EvaluateRewardService {

    private static final Logger log = LoggerFactory.getLogger(EvaluateRewardService.class);

    private final BetRepository bets;
    private final JackpotRepository jackpots;
    private final RewardRepository rewards;
    private final RandomSource random;
    private final Clock clock;

    public EvaluateRewardService(BetRepository bets, JackpotRepository jackpots, RewardRepository rewards,
                                 RandomSource random, Clock clock) {
        this.bets = bets;
        this.jackpots = jackpots;
        this.rewards = rewards;
        this.random = random;
        this.clock = clock;
    }

    /**
     * Draws the jackpot for a contributing bet. Each bet is drawn once: repeated calls
     * return the recorded outcome instead of a new draw.
     */
    @Transactional
    public RewardEvaluation evaluate(String betId) {
        Bet bet = bets.findByIdForUpdate(betId).orElseThrow(() -> new BetNotFoundException(betId));
        return switch (bet.status()) {
            case RECEIVED -> throw new BetNotContributedException(betId);
            case REWARD_EVALUATED -> recordedOutcome(bet);
            case CONTRIBUTED -> draw(bet);
        };
    }

    private RewardEvaluation draw(Bet bet) {
        Jackpot jackpot = jackpots.findByIdForUpdate(bet.jackpotId())
            .orElseThrow(() -> new JackpotNotFoundException(bet.jackpotId()));
        Instant now = clock.instant();
        boolean won = jackpot.wins(random.nextRoll());
        bet.markRewardEvaluated(won, now);
        bets.save(bet);
        if (!won) {
            log.info("Bet {} did not win jackpot {}", bet.betId(), jackpot.id());
            return RewardEvaluation.lost(bet.betId(), jackpot.id(), now);
        }

        BigDecimal rewardAmount = jackpot.payout(now);
        jackpots.save(jackpot);
        rewards.save(new JackpotReward(bet.betId(), bet.userId(), jackpot.id(), rewardAmount, now));
        log.info("Bet {} won jackpot {}: {} paid out, pool reset to {}", bet.betId(), jackpot.id(), rewardAmount, jackpot.currentPool());
        return RewardEvaluation.won(bet.betId(), jackpot.id(), rewardAmount, now);
    }

    private RewardEvaluation recordedOutcome(Bet bet) {
        return rewards.findByBetId(bet.betId())
            .map(reward -> RewardEvaluation.won(bet.betId(), bet.jackpotId(), reward.rewardAmount(), reward.createdAt()))
            .orElseGet(() -> RewardEvaluation.lost(bet.betId(), bet.jackpotId(), bet.rewardEvaluatedAt()));
    }
}
