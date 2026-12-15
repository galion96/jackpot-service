package io.galion.jackpot;

import io.galion.jackpot.infrastructure.messaging.kafka.BetPlacedMessage;
import io.galion.jackpot.infrastructure.messaging.kafka.KafkaTopics;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * End-to-end flow against a real Kafka broker: REST -> outbox -> Kafka -> consumer -> jackpot -> reward.
 * Needs Docker; skipped automatically when Docker is not available.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class JackpotFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.1.1");

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @LocalServerPort
    private int port;

    @Autowired
    private KafkaTemplate<String, String> kafka;

    @Autowired
    private KafkaTopics topics;

    @Autowired
    private JsonMapper json;

    private RestClient api() {
        return RestClient.builder().baseUrl("http://localhost:" + port).build();
    }

    private String createJackpot(String initialPool, String contributionPct, String chancePct) {
        String id = "it-" + UUID.randomUUID();
        api().post().uri("/api/v1/jackpots").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .body("""
                {"jackpotId":"%s","initialPool":%s,
                 "contribution":{"type":"FIXED","percentage":%s},
                 "reward":{"type":"FIXED","chancePercentage":%s}}
                """.formatted(id, initialPool, contributionPct, chancePct))
            .retrieve().toBodilessEntity();
        return id;
    }

    private JsonNode placeBet(String betId, String jackpotId, String amount) {
        return api().post().uri("/api/v1/bets").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .body("""
                {"betId":"%s","userId":"user-1","jackpotId":"%s","betAmount":%s}
                """.formatted(betId, jackpotId, amount))
            .retrieve().body(JsonNode.class);
    }

    private JsonNode bet(String betId) {
        return api().get().uri("/api/v1/bets/{id}", betId).retrieve().body(JsonNode.class);
    }

    private JsonNode jackpot(String jackpotId) {
        return api().get().uri("/api/v1/jackpots/{id}", jackpotId).retrieve().body(JsonNode.class);
    }

    private JsonNode evaluate(String betId) {
        return api().post().uri("/api/v1/bets/{id}/reward-evaluation", betId).retrieve().body(JsonNode.class);
    }

    private void awaitContributed(String betId) {
        await().atMost(TIMEOUT).ignoreException(HttpClientErrorException.NotFound.class).untilAsserted(() ->
            assertThat(bet(betId).get("status").asString()).isEqualTo("CONTRIBUTED"));
    }

    @Test
    void healthReportsKafkaAndDatabase() {
        JsonNode health = api().get().uri("/actuator/health").retrieve().body(JsonNode.class);

        assertThat(health.get("status").asString()).isEqualTo("UP");
        assertThat(health.get("components").get("kafka").get("status").asString()).isEqualTo("UP");
        assertThat(health.get("components").get("kafka").get("details").get("nodes").asInt()).isEqualTo(1);
        assertThat(health.get("components").get("db").get("status").asString()).isEqualTo("UP");
    }

    @Test
    void betIsPublishedConsumedContributedAndWinsTheJackpot() {
        String jackpotId = createJackpot("1000", "10", "100");
        String betId = "bet-" + UUID.randomUUID();

        JsonNode accepted = placeBet(betId, jackpotId, "250");
        assertThat(accepted.get("status").asString()).isEqualTo("RECEIVED");

        awaitContributed(betId);
        JsonNode contributed = bet(betId);
        assertThat(contributed.get("contribution").get("contributionAmount").decimalValue()).isEqualByComparingTo("25.00");
        assertThat(contributed.get("contribution").get("jackpotAmountAfter").decimalValue()).isEqualByComparingTo("1025.00");
        assertThat(jackpot(jackpotId).get("currentPool").decimalValue()).isEqualByComparingTo("1025.00");

        JsonNode evaluation = evaluate(betId);
        assertThat(evaluation.get("won").asBoolean()).isTrue();
        assertThat(evaluation.get("rewardAmount").decimalValue()).isEqualByComparingTo("1025.00");
        assertThat(jackpot(jackpotId).get("currentPool").decimalValue()).isEqualByComparingTo("1000.00");

        JsonNode again = evaluate(betId);
        assertThat(again.get("won").asBoolean()).isTrue();
        assertThat(again.get("evaluatedAt")).isEqualTo(evaluation.get("evaluatedAt"));
        assertThat(bet(betId).get("reward").get("rewardAmount").decimalValue()).isEqualByComparingTo("1025.00");
    }

    @Test
    void redeliveredMessageContributesOnlyOnce() throws Exception {
        String jackpotId = createJackpot("1000", "10", "0");
        String betId = "bet-" + UUID.randomUUID();
        String payload = json.writeValueAsString(new BetPlacedMessage(betId, "user-7", jackpotId, new BigDecimal("100")));

        kafka.send(topics.bets(), jackpotId, payload).get();
        kafka.send(topics.bets(), jackpotId, payload).get();
        awaitContributed(betId);

        String marker = "bet-" + UUID.randomUUID();
        placeBet(marker, jackpotId, "10");
        awaitContributed(marker);

        assertThat(jackpot(jackpotId).get("currentPool").decimalValue()).isEqualByComparingTo("1011.00");
    }

    @Test
    void betForUnknownJackpotGoesToDeadLetterTopic() {
        String betId = "bet-" + UUID.randomUUID();
        placeBet(betId, "no-such-jackpot", "10");

        try (var consumer = deadLetterConsumer()) {
            consumer.subscribe(List.of(topics.betsDeadLetter()));
            await().atMost(TIMEOUT).untilAsserted(() -> {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records).anySatisfy(r -> assertThat(r.value()).contains(betId));
            });
        }

        assertThatThrownBy(() -> evaluate(betId))
            .isInstanceOfSatisfying(HttpClientErrorException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void pendingConfigurationIsAppliedOnlyAfterTheJackpotIsWon() {
        String jackpotId = createJackpot("1000", "10", "100");
        api().put().uri("/api/v1/jackpots/{id}/configuration", jackpotId)
            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .body("""
                {"initialPool":5000,"contribution":{"type":"FIXED","percentage":50},"reward":{"type":"FIXED","chancePercentage":100}}
                """)
            .retrieve().toBodilessEntity();

        String first = "bet-" + UUID.randomUUID();
        placeBet(first, jackpotId, "100");
        awaitContributed(first);
        JsonNode beforeWin = jackpot(jackpotId);
        assertThat(beforeWin.get("currentPool").decimalValue()).isEqualByComparingTo("1010.00");
        assertThat(beforeWin.get("pendingConfiguration").get("configuration").get("initialPool").decimalValue())
            .isEqualByComparingTo("5000");

        assertThat(evaluate(first).get("rewardAmount").decimalValue()).isEqualByComparingTo("1010.00");

        JsonNode afterWin = jackpot(jackpotId);
        assertThat(afterWin.get("currentPool").decimalValue()).isEqualByComparingTo("5000.00");
        assertThat(afterWin.get("configuration").get("contribution").get("percentage").decimalValue()).isEqualByComparingTo("50");
        assertThat(afterWin.get("pendingConfiguration").isNull()).isTrue();

        String second = "bet-" + UUID.randomUUID();
        placeBet(second, jackpotId, "100");
        awaitContributed(second);
        assertThat(jackpot(jackpotId).get("currentPool").decimalValue()).isEqualByComparingTo("5050.00");
    }

    private KafkaConsumer<String, String> deadLetterConsumer() {
        return new KafkaConsumer<>(Map.of(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
            ConsumerConfig.GROUP_ID_CONFIG, "dlt-probe-" + UUID.randomUUID(),
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
    }
}
