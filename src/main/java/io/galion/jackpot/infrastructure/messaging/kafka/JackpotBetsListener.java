package io.galion.jackpot.infrastructure.messaging.kafka;

import io.galion.jackpot.application.model.PlaceBetCommand;
import io.galion.jackpot.application.service.ContributeBetService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
class JackpotBetsListener {

    private final ContributeBetService contributions;
    private final ObjectMapper mapper;
    private final Counter consumedCounter;

    JackpotBetsListener(ContributeBetService contributions, ObjectMapper mapper, MeterRegistry meters) {
        this.contributions = contributions;
        this.mapper = mapper;
        this.consumedCounter = meters.counter("jackpot.bets.consumed");
    }

    @KafkaListener(topics = "${jackpot.kafka.bets}")
    public void onBetPlaced(String payload) {
        consumedCounter.increment();
        BetPlacedMessage message = mapper.readValue(payload, BetPlacedMessage.class);
        contributions.contribute(new PlaceBetCommand(message.betId(), message.userId(), message.jackpotId(), message.betAmount()));
    }
}
