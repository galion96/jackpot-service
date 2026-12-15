package io.galion.jackpot.domain.exception;

public class JackpotAlreadyExistsException extends RuntimeException {

    public JackpotAlreadyExistsException(String jackpotId) {
        super("Jackpot %s already exists".formatted(jackpotId));
    }
}
