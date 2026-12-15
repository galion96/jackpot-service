package io.galion.jackpot.domain.exception;

/**
 * A deterministic rejection by the domain. The kind tells adapters how to report it
 * (HTTP status, not retryable on a message consumer) without listing every subclass.
 */
public abstract class DomainException extends RuntimeException {

    public enum Kind { NOT_FOUND, CONFLICT, INVALID }

    private final Kind kind;

    protected DomainException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
