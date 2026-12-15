package io.galion.jackpot.infrastructure.messaging.outbox;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

interface OutboxJpaRepository extends JpaRepository<OutboxMessageEntity, Long> {

    List<OutboxMessageEntity> findByPublishedAtIsNullOrderByIdAsc(Limit limit);

    @Transactional
    @Modifying
    @Query("update OutboxMessageEntity m set m.publishedAt = :at where m.id in :ids")
    int markPublished(@Param("ids") Collection<Long> ids, @Param("at") Instant at);

    @Transactional
    @Modifying
    @Query("delete from OutboxMessageEntity m where m.publishedAt < :cutoff")
    int deletePublishedBefore(@Param("cutoff") Instant cutoff);
}
