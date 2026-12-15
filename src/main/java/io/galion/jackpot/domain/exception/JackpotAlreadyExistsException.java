package io.galion.jackpot.domain.exception;

public class JackpotAlreadyExistsException extends DomainException {

    public JackpotAlreadyExistsException(String jackpotId) {
        super(Kind.CONFLICT, "Jackpot %s already exists".formatted(jackpotId));
    }
}
