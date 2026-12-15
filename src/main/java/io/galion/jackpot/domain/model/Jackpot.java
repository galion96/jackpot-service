package io.galion.jackpot.domain.model;

import io.galion.jackpot.domain.policy.PoolState;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A jackpot runs in cycles: the pool grows from the configured initial value until a bet
 * wins it, then resets. Configuration changes never touch the running cycle; they are
 * kept as pending and applied when the next cycle starts.
 */
public final class Jackpot {

    private final String id;
    private JackpotConfiguration configuration;
    private Instant configurationSince;
    private BigDecimal currentPool;
    private PendingConfiguration pendingConfiguration;

    public Jackpot(String id, JackpotConfiguration configuration, Instant configurationSince,
                   BigDecimal currentPool, PendingConfiguration pendingConfiguration) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        this.id = id;
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.configurationSince = Objects.requireNonNull(configurationSince, "configurationSince");
        this.currentPool = Amounts.money(Objects.requireNonNull(currentPool, "currentPool"));
        this.pendingConfiguration = pendingConfiguration;
    }

    public static Jackpot create(String id, JackpotConfiguration configuration, Instant now) {
        return new Jackpot(id, configuration, now, configuration.initialPool(), null);
    }

    /** Adds the policy-defined share of the stake to the pool and returns that share. */
    public BigDecimal contribute(BigDecimal stake) {
        BigDecimal contribution = configuration.contributionPolicy().contributionFor(stake, poolState());
        currentPool = currentPool.add(contribution);
        return contribution;
    }

    public BigDecimal winChancePercentage() {
        return configuration.rewardPolicy().winChancePercentage(poolState());
    }

    /** {@code roll} is uniform in [0, 1). */
    public boolean wins(double roll) {
        if (roll < 0 || roll >= 1) {
            throw new IllegalArgumentException("roll must be in [0, 1)");
        }
        return BigDecimal.valueOf(roll).multiply(Amounts.HUNDRED).compareTo(winChancePercentage()) < 0;
    }

    /** Pays out the whole pool and starts a new cycle, applying any pending configuration. */
    public BigDecimal payout(Instant now) {
        BigDecimal reward = currentPool;
        if (pendingConfiguration != null) {
            configuration = pendingConfiguration.configuration();
            configurationSince = now;
            pendingConfiguration = null;
        }
        currentPool = configuration.initialPool();
        return reward;
    }

    /** Replaces any earlier pending change; the running cycle keeps its configuration. */
    public void scheduleConfiguration(JackpotConfiguration next, Instant now) {
        pendingConfiguration = new PendingConfiguration(next, now);
    }

    public PoolState poolState() {
        return new PoolState(configuration.initialPool(), currentPool);
    }

    public String id() {
        return id;
    }

    public JackpotConfiguration configuration() {
        return configuration;
    }

    public Instant configurationSince() {
        return configurationSince;
    }

    public BigDecimal currentPool() {
        return currentPool;
    }

    public Optional<PendingConfiguration> pendingConfiguration() {
        return Optional.ofNullable(pendingConfiguration);
    }
}
