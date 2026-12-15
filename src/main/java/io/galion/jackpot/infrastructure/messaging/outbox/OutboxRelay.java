package io.galion.jackpot.infrastructure.messaging.outbox;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Polls unpublished outbox rows in id order and sends them to Kafka one by one. A send is
 * confirmed by the broker before the row is marked published, so a crash in between
 * results in a redelivery, never in a lost event. Consumers must be idempotent.
 */
@Component
class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxJpaRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate transaction;
    private final OutboxProperties properties;
    private final Clock clock;
    private final Counter publishedCounter;
    private final Counter failedCounter;

    OutboxRelay(OutboxJpaRepository outbox, KafkaTemplate<String, String> kafka, TransactionTemplate transaction,
                OutboxProperties properties, Clock clock, MeterRegistry meters) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.transaction = transaction;
        this.properties = properties;
        this.clock = clock;
        this.publishedCounter = meters.counter("jackpot.outbox.published");
        this.failedCounter = meters.counter("jackpot.outbox.failed");
    }

    @Scheduled(fixedDelayString = "${jackpot.outbox.poll-interval}")
    public void relay() {
        List<OutboxMessageEntity> pending = outbox.findByPublishedAtIsNullOrderByIdAsc(Limit.of(properties.batchSize()));
        for (OutboxMessageEntity message : pending) {
            if (!publish(message)) {
                return;
            }
        }
    }

    private boolean publish(OutboxMessageEntity message) {
        try {
            kafka.send(message.getTopic(), message.getMessageKey(), message.getPayload())
                .get(properties.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            failedCounter.increment();
            log.warn("Outbox message {} could not be published, will retry: {}", message.getId(), e.getMessage());
            return false;
        }
        transaction.executeWithoutResult(status -> outbox.findById(message.getId())
            .ifPresent(stored -> stored.markPublished(clock.instant())));
        publishedCounter.increment();
        return true;
    }

    Duration pollInterval() {
        return properties.pollInterval();
    }
}
