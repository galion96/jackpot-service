package io.galion.jackpot.domain.exception;

public class BetConflictException extends RuntimeException {

    public BetConflictException(String betId) {
        super("Bet %s already exists with different data".formatted(betId));
    }
}
