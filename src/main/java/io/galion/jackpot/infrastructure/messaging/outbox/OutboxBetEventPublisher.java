package io.galion.jackpot.infrastructure.messaging.outbox;

import io.galion.jackpot.application.port.BetEventPublisher;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.infrastructure.messaging.kafka.BetPlacedMessage;
import io.galion.jackpot.infrastructure.messaging.kafka.KafkaTopics;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;

/**
 * Transactional outbox: the event is written to the database in the same transaction as
 * the bet, and {@link OutboxRelay} forwards it to Kafka afterwards. The bet is therefore
 * never stored without its event, nor the event without the bet.
 */
@Component
class OutboxBetEventPublisher implements BetEventPublisher {

    private final OutboxJpaRepository outbox;
    private final ObjectMapper mapper;
    private final KafkaTopics topics;
    private final Clock clock;

    OutboxBetEventPublisher(OutboxJpaRepository outbox, ObjectMapper mapper, KafkaTopics topics, Clock clock) {
        this.outbox = outbox;
        this.mapper = mapper;
        this.topics = topics;
        this.clock = clock;
    }

    @Override
    public void publishBetPlaced(Bet bet) {
        var message = new BetPlacedMessage(bet.betId(), bet.userId(), bet.jackpotId(), bet.amount());
        outbox.save(new OutboxMessageEntity(topics.bets(), bet.jackpotId(), mapper.writeValueAsString(message), clock.instant()));
    }
}
