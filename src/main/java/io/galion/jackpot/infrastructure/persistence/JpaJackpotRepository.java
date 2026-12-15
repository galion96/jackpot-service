package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.application.port.JackpotRepository;
import io.galion.jackpot.domain.model.Jackpot;
import io.galion.jackpot.domain.model.PendingConfiguration;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaJackpotRepository implements JackpotRepository {

    private final JackpotJpaRepository jpa;
    private final JackpotConfigurationCodec codec;

    JpaJackpotRepository(JackpotJpaRepository jpa, JackpotConfigurationCodec codec) {
        this.jpa = jpa;
        this.codec = codec;
    }

    @Override
    public Optional<Jackpot> findById(String jackpotId) {
        return jpa.findById(jackpotId).map(this::toDomain);
    }

    @Override
    public Optional<Jackpot> findByIdForUpdate(String jackpotId) {
        return jpa.findByIdForUpdate(jackpotId).map(this::toDomain);
    }

    @Override
    public List<Jackpot> findAll() {
        return jpa.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public boolean existsById(String jackpotId) {
        return jpa.existsById(jackpotId);
    }

    @Override
    public Jackpot save(Jackpot jackpot) {
        String configuration = codec.write(jackpot.configuration());
        String pending = jackpot.pendingConfiguration().map(p -> codec.write(p.configuration())).orElse(null);
        var scheduledAt = jackpot.pendingConfiguration().map(PendingConfiguration::scheduledAt).orElse(null);

        JackpotEntity entity = jpa.findById(jackpot.id())
            .map(existing -> {
                existing.update(jackpot.currentPool(), configuration, jackpot.configurationSince(), pending, scheduledAt);
                return existing;
            })
            .orElseGet(() -> new JackpotEntity(
                jackpot.id(), jackpot.currentPool(), configuration, jackpot.configurationSince(), pending, scheduledAt));
        jpa.save(entity);
        return jackpot;
    }

    private Jackpot toDomain(JackpotEntity entity) {
        PendingConfiguration pending = entity.getPendingConfiguration() == null ? null
            : new PendingConfiguration(codec.read(entity.getPendingConfiguration()), entity.getPendingScheduledAt());
        return new Jackpot(entity.getId(), codec.read(entity.getConfiguration()), entity.getConfigurationSince(),
            entity.getCurrentPool(), pending);
    }
}
