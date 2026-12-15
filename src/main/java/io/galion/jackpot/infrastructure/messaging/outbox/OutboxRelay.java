package io.galion.jackpot.infrastructure.messaging.outbox;

import io.galion.jackpot.infrastructure.config.JackpotProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Forwards unpublished outbox rows to Kafka in id order. It runs right after a bet commits
 * and, as a safety net, on a fixed schedule. A row is marked published only after the
 * broker has confirmed the send, so a crash in between causes a redelivery, never a lost
 * event; consumers are idempotent. The batch is sent in one go (the producer is idempotent,
 * so per-partition order holds) and marked published up to the first failed send.
 */
@Component
class OutboxRelay implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final long PURGE_INTERVAL_MS = 60_000;

    private final OutboxJpaRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final JackpotProperties.Outbox settings;
    private final Clock clock;
    private final Counter publishedCounter;
    private final Counter failedCounter;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> new Thread(r, "outbox-relay"));
    private final AtomicBoolean drainQueued = new AtomicBoolean();
    private final ReentrantLock draining = new ReentrantLock();

    OutboxRelay(OutboxJpaRepository outbox, KafkaTemplate<String, String> kafka, JackpotProperties properties,
                Clock clock, MeterRegistry meters) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.settings = properties.outbox();
        this.clock = clock;
        this.publishedCounter = meters.counter("jackpot.outbox.published");
        this.failedCounter = meters.counter("jackpot.outbox.failed");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMessageStored(OutboxMessageStored event) {
        if (drainQueued.compareAndSet(false, true)) {
            worker.execute(() -> {
                drainQueued.set(false);
                drain();
            });
        }
    }

    @Scheduled(fixedDelayString = "${jackpot.outbox.poll-interval}")
    public void poll() {
        drain();
    }

    @Scheduled(fixedDelay = PURGE_INTERVAL_MS)
    public void purgePublished() {
        int purged = outbox.deletePublishedBefore(clock.instant().minus(settings.retention()));
        if (purged > 0) {
            log.debug("Purged {} published outbox rows", purged);
        }
    }

    void drain() {
        if (!draining.tryLock()) {
            return;
        }
        try {
            List<OutboxMessageEntity> batch;
            do {
                batch = outbox.findByPublishedAtIsNullOrderByIdAsc(Limit.of(settings.batchSize()));
            } while (!batch.isEmpty() && publish(batch));
        } finally {
            draining.unlock();
        }
    }

    /** Returns true when every message of the batch was confirmed by the broker. */
    private boolean publish(List<OutboxMessageEntity> batch) {
        List<CompletableFuture<SendResult<String, String>>> sends = batch.stream()
            .map(m -> kafka.send(m.getTopic(), m.getMessageKey(), m.getPayload()))
            .toList();
        List<Long> confirmed = new ArrayList<>(batch.size());
        boolean allConfirmed = true;
        for (int i = 0; i < batch.size(); i++) {
            if (!await(sends.get(i), batch.get(i))) {
                allConfirmed = false;
                break;
            }
            confirmed.add(batch.get(i).getId());
        }
        if (!confirmed.isEmpty()) {
            outbox.markPublished(confirmed, clock.instant());
            publishedCounter.increment(confirmed.size());
        }
        return allConfirmed;
    }

    private boolean await(CompletableFuture<SendResult<String, String>> send, OutboxMessageEntity message) {
        try {
            send.get(settings.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            failedCounter.increment();
            log.warn("Outbox message {} could not be published, will retry: {}", message.getId(), e.getMessage());
            return false;
        }
    }

    @Override
    public void close() {
        worker.shutdownNow();
    }
}
