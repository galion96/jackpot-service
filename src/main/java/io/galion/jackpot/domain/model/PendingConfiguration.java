package io.galion.jackpot.domain.model;

import java.time.Instant;
import java.util.Objects;

/** A configuration change waiting for the current jackpot cycle to end. */
public record PendingConfiguration(JackpotConfiguration configuration, Instant scheduledAt) {

    public PendingConfiguration {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(scheduledAt, "scheduledAt");
    }
}
