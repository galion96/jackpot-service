package io.galion.jackpot.domain.exception;

public class BetNotFoundException extends RuntimeException {

    public BetNotFoundException(String betId) {
        super("Bet %s does not exist".formatted(betId));
    }
}
