package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import io.galion.jackpot.domain.policy.VariableChanceReward;
import io.galion.jackpot.domain.policy.VariableContribution;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JackpotConfigurationCodecTest {

    private final JackpotConfigurationCodec codec = new JackpotConfigurationCodec(JsonMapper.builder().build());

    @Test
    void roundTripsFixedPolicies() {
        var configuration = new JackpotConfiguration(new BigDecimal("1000"),
            new FixedContribution(new BigDecimal("5")), new FixedChanceReward(new BigDecimal("1.5")));

        assertThat(codec.read(codec.write(configuration))).isEqualTo(configuration);
    }

    @Test
    void roundTripsVariablePolicies() {
        var configuration = new JackpotConfiguration(new BigDecimal("5000.00"),
            new VariableContribution(new BigDecimal("10"), new BigDecimal("2"), new BigDecimal("0.002")),
            new VariableChanceReward(new BigDecimal("0.5"), new BigDecimal("0.01"), new BigDecimal("15000")));

        assertThat(codec.read(codec.write(configuration))).isEqualTo(configuration);
    }

    @Test
    void rejectsUnknownStoredType() {
        assertThatThrownBy(() -> codec.read("""
                {"initialPool":1,"contribution":{"type":"MYSTERY"},"reward":{"type":"FIXED","chancePercentage":1}}
                """))
            .isInstanceOf(JacksonException.class);
    }
}
