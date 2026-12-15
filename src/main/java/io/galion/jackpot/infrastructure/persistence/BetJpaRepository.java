package io.galion.jackpot.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

interface BetJpaRepository extends JpaRepository<BetEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BetEntity b where b.betId = :betId")
    Optional<BetEntity> findByIdForUpdate(@Param("betId") String betId);
}
