package io.galion.jackpot.application.port;

import io.galion.jackpot.domain.model.Bet;

/**
 * Publishes a placed bet to the message broker. Implementations must take part in the
 * caller's transaction so the bet and its event are stored or dropped together.
 */
public interface BetEventPublisher {

    void publishBetPlaced(Bet bet);
}
