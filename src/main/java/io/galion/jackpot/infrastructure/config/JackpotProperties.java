package io.galion.jackpot.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "jackpot")
public record JackpotProperties(@NotNull @Valid Kafka kafka, @NotNull @Valid Outbox outbox, String seedFile) {

    public record Kafka(@NotBlank String bets, @Positive int partitions) {

        public String betsDeadLetter() {
            return bets + "-dlt";
        }
    }

    public record Outbox(@NotNull Duration pollInterval,
                         @Positive int batchSize,
                         @NotNull Duration sendTimeout,
                         @NotNull Duration retention) {
    }
}
