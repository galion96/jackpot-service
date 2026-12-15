package io.galion.jackpot.domain.exception;

public class BetNotContributedException extends DomainException {

    public BetNotContributedException(String betId) {
        super(Kind.CONFLICT, "Bet %s has not contributed to a jackpot yet".formatted(betId));
    }
}
