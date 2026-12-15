package io.galion.jackpot.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "jackpots")
class JackpotEntity {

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

    String getId() {
        return id;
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
