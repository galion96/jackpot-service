package io.galion.jackpot.infrastructure.persistence;

import io.galion.jackpot.domain.model.JackpotConfiguration;
import io.galion.jackpot.domain.policy.ContributionPolicy;
import io.galion.jackpot.domain.policy.FixedChanceReward;
import io.galion.jackpot.domain.policy.FixedContribution;
import io.galion.jackpot.domain.policy.RewardPolicy;
import io.galion.jackpot.domain.policy.VariableChanceReward;
import io.galion.jackpot.domain.policy.VariableContribution;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;

/**
 * Stores a jackpot configuration as JSON with an explicit {@code type} discriminator per
 * policy, so the domain stays free of persistence annotations.
 */
@Component
class JackpotConfigurationCodec {

    private static final String TYPE = "type";
    private static final String FIXED = "FIXED";
    private static final String VARIABLE = "VARIABLE";

    private final ObjectMapper mapper;

    JackpotConfigurationCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    String write(JackpotConfiguration configuration) {
        ObjectNode root = mapper.createObjectNode();
        root.put("initialPool", configuration.initialPool());
        root.set("contribution", writeContribution(configuration.contributionPolicy()));
        root.set("reward", writeReward(configuration.rewardPolicy()));
        return mapper.writeValueAsString(root);
    }

    JackpotConfiguration read(String json) {
        JsonNode root = mapper.readTree(json);
        return new JackpotConfiguration(
            decimal(root, "initialPool"),
            readContribution(root.get("contribution")),
            readReward(root.get("reward")));
    }

    private ObjectNode writeContribution(ContributionPolicy policy) {
        ObjectNode node = mapper.createObjectNode();
        switch (policy) {
            case FixedContribution fixed -> node.put(TYPE, FIXED).put("percentage", fixed.percentage());
            case VariableContribution variable -> node.put(TYPE, VARIABLE)
                .put("initialPercentage", variable.initialPercentage())
                .put("minimumPercentage", variable.minimumPercentage())
                .put("decreasePerPoolUnit", variable.decreasePerPoolUnit());
        }
        return node;
    }

    private ObjectNode writeReward(RewardPolicy policy) {
        ObjectNode node = mapper.createObjectNode();
        switch (policy) {
            case FixedChanceReward fixed -> node.put(TYPE, FIXED).put("chancePercentage", fixed.chancePercentage());
            case VariableChanceReward variable -> node.put(TYPE, VARIABLE)
                .put("initialChancePercentage", variable.initialChancePercentage())
                .put("increasePerPoolUnit", variable.increasePerPoolUnit())
                .put("poolLimit", variable.poolLimit());
        }
        return node;
    }

    private static ContributionPolicy readContribution(JsonNode node) {
        String type = node.get(TYPE).asString();
        return switch (type) {
            case FIXED -> new FixedContribution(decimal(node, "percentage"));
            case VARIABLE -> new VariableContribution(
                decimal(node, "initialPercentage"), decimal(node, "minimumPercentage"), decimal(node, "decreasePerPoolUnit"));
            default -> throw new IllegalStateException("Unknown contribution policy type " + type);
        };
    }

    private static RewardPolicy readReward(JsonNode node) {
        String type = node.get(TYPE).asString();
        return switch (type) {
            case FIXED -> new FixedChanceReward(decimal(node, "chancePercentage"));
            case VARIABLE -> new VariableChanceReward(
                decimal(node, "initialChancePercentage"), decimal(node, "increasePerPoolUnit"), decimal(node, "poolLimit"));
            default -> throw new IllegalStateException("Unknown reward policy type " + type);
        };
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        return node.get(field).decimalValue();
    }
}
