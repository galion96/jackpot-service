package io.galion.jackpot.infrastructure.messaging.outbox;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "jackpot.outbox")
record OutboxProperties(@NotNull Duration pollInterval, @Positive int batchSize, @NotNull Duration sendTimeout) {
}
