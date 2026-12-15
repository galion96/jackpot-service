package io.galion.jackpot;

import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public final class TestFixtures {

    public static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private TestFixtures() {
    }

    public static JackpotConfiguration fixedConfig(String initialPool, String contributionPct, String chancePct) {
        return new JackpotConfiguration(new BigDecimal(initialPool),
            new FixedContribution(new BigDecimal(contributionPct)), new FixedChanceReward(new BigDecimal(chancePct)));
    }
}
