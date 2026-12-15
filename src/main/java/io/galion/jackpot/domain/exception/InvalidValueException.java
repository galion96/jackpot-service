package io.galion.jackpot.domain.exception;

public class InvalidValueException extends DomainException {

    public InvalidValueException(String message) {
        super(Kind.INVALID, message);
    }
}
