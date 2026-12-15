package io.galion.jackpot.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

interface JackpotJpaRepository extends JpaRepository<JackpotEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from JackpotEntity j where j.id = :id")
    Optional<JackpotEntity> findByIdForUpdate(@Param("id") String id);
}
