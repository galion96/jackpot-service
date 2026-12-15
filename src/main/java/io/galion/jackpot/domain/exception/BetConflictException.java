package io.galion.jackpot.domain.exception;

public class BetConflictException extends DomainException {

    public BetConflictException(String betId) {
        super(Kind.CONFLICT, "Bet %s already exists with different data".formatted(betId));
    }
}
