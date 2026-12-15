package io.galion.jackpot.domain.exception;

public class BetNotContributedException extends RuntimeException {

    public BetNotContributedException(String betId) {
        super("Bet %s has not contributed to a jackpot yet".formatted(betId));
    }
}
