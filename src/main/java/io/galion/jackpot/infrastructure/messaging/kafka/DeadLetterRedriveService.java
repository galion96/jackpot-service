package io.galion.jackpot.infrastructure.messaging.kafka;

import io.galion.jackpot.infrastructure.config.JackpotProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndTimestamp;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Operator tool: re-publishes dead-lettered bets, from a point in time, back to the source topic
 * so they get processed again (for example after the missing jackpot has been created). Records
 * that still fail are dead-lettered again. One run at a time; the run is asynchronous.
 */
@Service
@ConditionalOnProperty("jackpot.maintenance.enabled")
public class DeadLetterRedriveService implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterRedriveService.class);
    private static final Duration POLL = Duration.ofSeconds(1);

    private final ConsumerFactory<String, String> consumers;
    private final KafkaTemplate<String, String> kafka;
    private final JackpotProperties.Kafka topics;
    private final Counter redrivenCounter;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> new Thread(r, "dead-letter-redrive"));
    private final AtomicBoolean running = new AtomicBoolean();

    DeadLetterRedriveService(ConsumerFactory<String, String> consumers, KafkaTemplate<String, String> kafka,
                             JackpotProperties properties, MeterRegistry meters) {
        this.consumers = consumers;
        this.kafka = kafka;
        this.topics = properties.kafka();
        this.redrivenCounter = meters.counter("jackpot.deadletter.redriven");
    }

    /** Returns false when a run is already in progress. */
    public boolean start(Instant from) {
        if (!running.compareAndSet(false, true)) {
            return false;
        }
        worker.execute(() -> {
            try {
                int count = redrive(from);
                log.info("Re-drove {} dead-lettered bets recorded since {}", count, from);
            } catch (RuntimeException e) {
                log.error("Dead-letter re-drive from {} failed", from, e);
            } finally {
                running.set(false);
            }
        });
        return true;
    }

    int redrive(Instant from) {
        try (Consumer<String, String> consumer = consumers.createConsumer("jackpot-service-redrive-" + UUID.randomUUID(), null)) {
            List<TopicPartition> partitions = consumer.partitionsFor(topics.betsDeadLetter()).stream()
                .map(p -> new TopicPartition(p.topic(), p.partition()))
                .toList();
            consumer.assign(partitions);
            Map<TopicPartition, Long> end = consumer.endOffsets(partitions);
            Map<TopicPartition, OffsetAndTimestamp> start = consumer.offsetsForTimes(
                partitions.stream().collect(Collectors.toMap(Function.identity(), p -> from.toEpochMilli())));
            for (TopicPartition partition : partitions) {
                OffsetAndTimestamp offset = start.get(partition);
                consumer.seek(partition, offset == null ? end.get(partition) : offset.offset());
            }
            int count = 0;
            while (partitions.stream().anyMatch(p -> consumer.position(p) < end.get(p))) {
                for (ConsumerRecord<String, String> record : consumer.poll(POLL)) {
                    if (record.offset() < end.get(new TopicPartition(record.topic(), record.partition()))) {
                        kafka.send(topics.bets(), record.key(), record.value());
                        count++;
                    }
                }
            }
            kafka.flush();
            redrivenCounter.increment(count);
            return count;
        }
    }

    @Override
    public void close() {
        worker.shutdownNow();
    }
}
