package io.galion.jackpot.domain.exception;

public class JackpotNotFoundException extends DomainException {

    public JackpotNotFoundException(String jackpotId) {
        super(Kind.NOT_FOUND, "Jackpot %s does not exist".formatted(jackpotId));
    }
}
