package io.galion.jackpot.infrastructure.messaging.kafka;

import io.galion.jackpot.application.service.ContributeBetService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class JackpotBetsListener {

    private static final Logger log = LoggerFactory.getLogger(JackpotBetsListener.class);

    private final ContributeBetService contributions;
    private final Counter consumedCounter;

    JackpotBetsListener(ContributeBetService contributions, MeterRegistry meters) {
        this.contributions = contributions;
        this.consumedCounter = meters.counter("jackpot.bets.consumed");
    }

    @KafkaListener(topics = "${jackpot.kafka.bets}", containerFactory = "betListenerContainerFactory")
    public void onBetPlaced(BetPlacedMessage message) {
        consumedCounter.increment();
        log.debug("Consumed bet {} for jackpot {}", message.betId(), message.jackpotId());
        contributions.contribute(message.betId(), message.userId(), message.jackpotId(), message.betAmount());
    }
}
