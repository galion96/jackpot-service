package io.galion.jackpot.infrastructure.messaging.kafka;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "jackpot.kafka")
public record KafkaTopics(@NotBlank String bets, @Positive int partitions) {

    public String betsDeadLetter() {
        return bets + ".DLT";
    }
}
