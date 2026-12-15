package io.galion.jackpot.infrastructure.messaging.outbox;

import io.galion.jackpot.application.port.BetEventPublisher;
import io.galion.jackpot.domain.model.Bet;
import io.galion.jackpot.infrastructure.config.JackpotProperties;
import io.galion.jackpot.infrastructure.messaging.kafka.BetPlacedMessage;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;

/**
 * Transactional outbox: the event is written to the database in the same transaction as
 * the bet, and {@link OutboxRelay} forwards it to Kafka after the commit. The bet is
 * therefore never stored without its event, nor the event without the bet.
 */
@Component
class OutboxBetEventPublisher implements BetEventPublisher {

    private final OutboxJpaRepository outbox;
    private final ObjectMapper mapper;
    private final ApplicationEventPublisher events;
    private final String topic;
    private final Clock clock;

    OutboxBetEventPublisher(OutboxJpaRepository outbox, ObjectMapper mapper, ApplicationEventPublisher events,
                            JackpotProperties properties, Clock clock) {
        this.outbox = outbox;
        this.mapper = mapper;
        this.events = events;
        this.topic = properties.kafka().bets();
        this.clock = clock;
    }

    @Override
    public void publishBetPlaced(Bet bet) {
        var message = new BetPlacedMessage(bet.betId(), bet.userId(), bet.jackpotId(), bet.amount());
        outbox.save(new OutboxMessageEntity(topic, bet.jackpotId(), mapper.writeValueAsString(message), clock.instant()));
        events.publishEvent(new OutboxMessageStored());
    }
}
