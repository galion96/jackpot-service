package io.galion.jackpot;

import io.galion.jackpot.infrastructure.messaging.kafka.BetPlacedMessage;
import io.galion.jackpot.infrastructure.config.JackpotProperties;
import io.galion.jackpot.infrastructure.json.ContributionPolicyDto;
import io.galion.jackpot.infrastructure.json.JackpotConfigurationDto;
import io.galion.jackpot.infrastructure.json.RewardPolicyDto;
import io.galion.jackpot.infrastructure.web.dto.CreateJackpotRequest;
import io.galion.jackpot.infrastructure.web.dto.PlaceBetRequest;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * End-to-end flow against a real Kafka broker: REST -> outbox -> Kafka -> consumer -> jackpot -> reward.
 * Needs Docker; skipped automatically when Docker is not available.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "jackpot.maintenance.enabled=true")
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
    private JackpotProperties properties;

    @Autowired
    private JsonMapper json;

    private RestClient api;

    @BeforeEach
    void createClient() {
        api = RestClient.builder().baseUrl("http://localhost:" + port).build();
    }

    private RestClient api() {
        return api;
    }

    private static JackpotConfigurationDto fixedConfig(String initialPool, String contributionPct, String chancePct) {
        return new JackpotConfigurationDto(new BigDecimal(initialPool),
            new ContributionPolicyDto.Fixed(new BigDecimal(contributionPct)),
            new RewardPolicyDto.Fixed(new BigDecimal(chancePct)));
    }

    private String createJackpot(String initialPool, String contributionPct, String chancePct) {
        String id = "it-" + UUID.randomUUID();
        JackpotConfigurationDto config = fixedConfig(initialPool, contributionPct, chancePct);
        api().post().uri("/api/v1/jackpots")
            .body(new CreateJackpotRequest(id, config.initialPool(), config.contribution(), config.reward()))
            .retrieve().toBodilessEntity();
        return id;
    }

    private JsonNode placeBet(String betId, String jackpotId, String amount) {
        return api().post().uri("/api/v1/bets")
            .body(new PlaceBetRequest(betId, "user-1", jackpotId, new BigDecimal(amount)))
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

        kafka.send(properties.kafka().bets(), jackpotId, payload).get();
        kafka.send(properties.kafka().bets(), jackpotId, payload).get();
        awaitContributed(betId);

        String marker = "bet-" + UUID.randomUUID();
        placeBet(marker, jackpotId, "10");
        awaitContributed(marker);

        assertThat(jackpot(jackpotId).get("currentPool").decimalValue()).isEqualByComparingTo("1011.00");
    }

    @Test
    void betForUnknownJackpotIsRejectedByTheApiAndDeadLetteredWhenItArrivesViaKafka() throws Exception {
        String betId = "bet-" + UUID.randomUUID();
        assertThatThrownBy(() -> placeBet(betId, "no-such-jackpot", "10"))
            .isInstanceOfSatisfying(HttpClientErrorException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));

        kafka.send(properties.kafka().bets(), "no-such-jackpot",
            json.writeValueAsString(new BetPlacedMessage(betId, "user-1", "no-such-jackpot", BigDecimal.TEN))).get();

        try (var consumer = deadLetterConsumer()) {
            consumer.subscribe(List.of(properties.kafka().betsDeadLetter()));
            await().atMost(TIMEOUT).untilAsserted(() -> {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records).anySatisfy(r -> assertThat(r.value()).contains(betId));
            });
        }

        assertThatThrownBy(() -> evaluate(betId))
            .isInstanceOfSatisfying(HttpClientErrorException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void pendingConfigurationIsAppliedOnlyAfterTheJackpotIsWon() {
        String jackpotId = createJackpot("1000", "10", "100");
        api().put().uri("/api/v1/jackpots/{id}/configuration", jackpotId)
            .body(fixedConfig("5000", "50", "100"))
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

    @Test
    void concurrentEvaluationsOfOneBetPayOutOnce() throws Exception {
        String jackpotId = createJackpot("1000", "10", "100");
        String betId = "bet-" + UUID.randomUUID();
        placeBet(betId, jackpotId, "100");
        awaitContributed(betId);

        int callers = 8;
        List<JsonNode> results;
        try (ExecutorService pool = Executors.newFixedThreadPool(callers)) {
            List<Future<JsonNode>> futures = new ArrayList<>();
            for (int i = 0; i < callers; i++) {
                futures.add(pool.submit(() -> evaluate(betId)));
            }
            results = new ArrayList<>();
            for (Future<JsonNode> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
        }

        assertThat(results).allSatisfy(r -> {
            assertThat(r.get("won").asBoolean()).isTrue();
            assertThat(r.get("rewardAmount").decimalValue()).isEqualByComparingTo("1010.00");
            assertThat(r.get("evaluatedAt")).isEqualTo(results.get(0).get("evaluatedAt"));
        });
        assertThat(jackpot(jackpotId).get("currentPool").decimalValue()).isEqualByComparingTo("1000.00");
        assertThat(bet(betId).get("reward").get("rewardAmount").decimalValue()).isEqualByComparingTo("1010.00");
    }

    @Test
    void malformedRecordGoesToDeadLetterTopicUnchangedWithTheFailureInHeaders() throws Exception {
        String payload = "not-json-" + UUID.randomUUID();
        kafka.send(properties.kafka().bets(), "k", payload).get();

        try (var consumer = deadLetterConsumer()) {
            consumer.subscribe(List.of(properties.kafka().betsDeadLetter()));
            await().atMost(TIMEOUT).untilAsserted(() -> {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records).anySatisfy(r -> {
                    assertThat(r.value()).isEqualTo(payload);
                    assertThat(r.headers().lastHeader("kafka_dlt-exception-fqcn")).isNotNull();
                });
            });
        }
    }

    @Test
    void deadLetteredBetsCanBeRedrivenOnceTheJackpotExists() throws Exception {
        String jackpotId = "late-" + UUID.randomUUID();
        String betId = "bet-" + UUID.randomUUID();
        Instant before = Instant.now().minusSeconds(60);
        kafka.send(properties.kafka().bets(), jackpotId,
            json.writeValueAsString(new BetPlacedMessage(betId, "user-1", jackpotId, new BigDecimal("40")))).get();
        awaitDeadLettered(betId);

        api().post().uri("/api/v1/jackpots")
            .body(new CreateJackpotRequest(jackpotId, new BigDecimal("1000"),
                new ContributionPolicyDto.Fixed(new BigDecimal("10")), new RewardPolicyDto.Fixed(BigDecimal.ONE)))
            .retrieve().toBodilessEntity();
        ResponseEntity<Void> started = api().post().uri("/api/v1/maintenance/dead-letters/redrive?from={from}", before)
            .retrieve().toBodilessEntity();
        assertThat(started.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        awaitContributed(betId);
        assertThat(bet(betId).get("contribution").get("contributionAmount").decimalValue()).isEqualByComparingTo("4.00");
    }

    @Test
    void seededJackpotsExistBeforeTheConsumerStarts() {
        assertThat(jackpot("jackpot-fixed").get("currentPool").decimalValue()).isGreaterThanOrEqualTo(new BigDecimal("1000"));
        assertThat(jackpot("jackpot-variable").get("configuration").get("contribution").get("type").asText()).isEqualTo("VARIABLE");
    }

    private void awaitDeadLettered(String betId) {
        try (var consumer = deadLetterConsumer()) {
            consumer.subscribe(List.of(properties.kafka().betsDeadLetter()));
            await().atMost(TIMEOUT).untilAsserted(() -> {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                assertThat(records).anySatisfy(r -> assertThat(r.value()).contains(betId));
            });
        }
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
