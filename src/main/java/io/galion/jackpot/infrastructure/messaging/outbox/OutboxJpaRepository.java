package io.galion.jackpot.infrastructure.messaging.outbox;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface OutboxJpaRepository extends JpaRepository<OutboxMessageEntity, Long> {

    List<OutboxMessageEntity> findByPublishedAtIsNullOrderByIdAsc(Limit limit);
}
