package io.galion.jackpot.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@DynamicUpdate
@Table(name = "jackpots")
class JackpotEntity implements Persistable<String> {

    @Id
    @Column(name = "id", length = 64)
    private String id;

    @Column(name = "current_pool", nullable = false, precision = 19, scale = 2)
    private BigDecimal currentPool;

    @Column(name = "configuration", nullable = false, length = 4000)
    private String configuration;

    @Column(name = "configuration_since", nullable = false)
    private Instant configurationSince;

    @Column(name = "pending_configuration", length = 4000)
    private String pendingConfiguration;

    @Column(name = "pending_scheduled_at")
    private Instant pendingScheduledAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Transient
    private boolean isNew = true;

    protected JackpotEntity() {
    }

    JackpotEntity(String id, BigDecimal currentPool, String configuration, Instant configurationSince,
                  String pendingConfiguration, Instant pendingScheduledAt) {
        this.id = id;
        this.currentPool = currentPool;
        this.configuration = configuration;
        this.configurationSince = configurationSince;
        this.pendingConfiguration = pendingConfiguration;
        this.pendingScheduledAt = pendingScheduledAt;
    }

    void update(BigDecimal currentPool, String configuration, Instant configurationSince,
                String pendingConfiguration, Instant pendingScheduledAt) {
        this.currentPool = currentPool;
        this.configuration = configuration;
        this.configurationSince = configurationSince;
        this.pendingConfiguration = pendingConfiguration;
        this.pendingScheduledAt = pendingScheduledAt;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markPersisted() {
        isNew = false;
    }

    BigDecimal getCurrentPool() {
        return currentPool;
    }

    String getConfiguration() {
        return configuration;
    }

    Instant getConfigurationSince() {
        return configurationSince;
    }

    String getPendingConfiguration() {
        return pendingConfiguration;
    }

    Instant getPendingScheduledAt() {
        return pendingScheduledAt;
    }
}
