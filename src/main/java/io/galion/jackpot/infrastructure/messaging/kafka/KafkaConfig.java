package io.galion.jackpot.infrastructure.messaging.kafka;

import io.galion.jackpot.domain.exception.DomainException;
import io.galion.jackpot.infrastructure.config.JackpotProperties;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import tools.jackson.core.JacksonException;

@Configuration
class KafkaConfig {

    private static final int RETRY_ATTEMPTS = 8;
    private static final long RETRY_INITIAL_MS = 500;
    private static final long RETRY_MAX_MS = 30_000;

    @Bean
    NewTopic betsTopic(JackpotProperties properties) {
        return TopicBuilder.name(properties.kafka().bets()).partitions(properties.kafka().partitions()).replicas(1).build();
    }

    /** Same partition count as the source topic, so a dead-lettered record keeps its partition. */
    @Bean
    NewTopic betsDeadLetterTopic(JackpotProperties properties) {
        return TopicBuilder.name(properties.kafka().betsDeadLetter()).partitions(properties.kafka().partitions()).replicas(1).build();
    }

    /**
     * Transient failures (lock timeouts, broker hiccups) are retried with exponential backoff
     * for a few minutes before the record is dead-lettered; a record that can never be processed
     * (malformed JSON, invalid data, unknown jackpot) goes straight to {@code jackpot-bets-dlt}
     * unchanged, with the failure in its headers.
     */
    @Bean
    CommonErrorHandler betErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        var backOff = new ExponentialBackOffWithMaxRetries(RETRY_ATTEMPTS);
        backOff.setInitialInterval(RETRY_INITIAL_MS);
        backOff.setMaxInterval(RETRY_MAX_MS);
        var handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafkaTemplate), backOff);
        handler.addNotRetryableExceptions(DomainException.class, JacksonException.class);
        return handler;
    }
}
