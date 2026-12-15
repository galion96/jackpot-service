package io.galion.jackpot.infrastructure.messaging.outbox;

/** Raised inside the transaction that stores an outbox row; the relay reacts once it commits. */
record OutboxMessageStored() {
}
