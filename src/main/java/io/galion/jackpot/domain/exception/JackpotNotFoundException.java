package io.galion.jackpot.domain.exception;

public class JackpotNotFoundException extends RuntimeException {

    public JackpotNotFoundException(String jackpotId) {
        super("Jackpot %s does not exist".formatted(jackpotId));
    }
}
