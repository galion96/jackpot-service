package io.galion.jackpot.domain.exception;

public class BetNotFoundException extends DomainException {

    public BetNotFoundException(String betId) {
        super(Kind.NOT_FOUND, "Bet %s does not exist".formatted(betId));
    }
}
