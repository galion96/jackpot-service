# Jackpot Service

Backend service that receives bets, publishes them to Kafka, contributes each bet to its
jackpot pool and evaluates bets for a jackpot reward.

- Java 21, Spring Boot 4.1, Spring Kafka, Spring Data JPA, H2 (in-memory), Flyway
- Real Kafka (Apache Kafka 4, KRaft) via Docker Compose; the consumer and producer are not mocked
- OpenAPI documentation generated at runtime (Swagger UI)

## Run

### Everything in Docker

```bash
docker compose up --build
```

Starts Kafka and the service. The API is on <http://localhost:8080>; if that port is taken,
`APP_PORT=18080 docker compose up --build` maps it elsewhere.

### Kafka in Docker, service from the IDE / command line

```bash
docker compose up -d kafka
./mvnw spring-boot:run
```

The service connects to `localhost:9092` by default; override with `KAFKA_BOOTSTRAP_SERVERS`.

### Tests

```bash
./mvnw verify
```

Unit and web-slice tests need nothing installed. `JackpotFlowIntegrationTest` starts a Kafka
broker with Testcontainers and is skipped automatically when Docker is not available. The build
also runs Checkstyle (`checkstyle.xml`) and fails on any violation.

## Use

| Where | URL |
|---|---|
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| Health / metrics | <http://localhost:8080/actuator/health>, `/actuator/metrics` |
| H2 console | <http://localhost:8080/h2-console> with the `local` profile only (`./mvnw spring-boot:run -Dspring-boot.run.profiles=local`; JDBC URL `jdbc:h2:mem:jackpot`, user `sa`, empty password) |

Two jackpots are seeded on start-up from [`src/main/resources/jackpots.json`](src/main/resources/jackpots.json):
`jackpot-fixed` (5 % fixed contribution, 1 % fixed chance) and `jackpot-variable`
(variable contribution and variable chance). The file has the same shape as `POST /api/v1/jackpots`.

### Walk-through with curl

```bash
# 1. publish a bet to Kafka (topic jackpot-bets) -> 202 Accepted
curl -s -X POST localhost:8080/api/v1/bets -H 'Content-Type: application/json' \
  -d '{"betId":"bet-1","userId":"user-42","jackpotId":"jackpot-fixed","betAmount":100.00}'

# 2. the consumer has contributed the bet to the pool (status CONTRIBUTED)
curl -s localhost:8080/api/v1/bets/bet-1

# 3. evaluate the bet for the jackpot reward (409 until the consumer has contributed it: poll step 2 first)
curl -s -X POST localhost:8080/api/v1/bets/bet-1/reward-evaluation
# {"betId":"bet-1","jackpotId":"jackpot-fixed","won":false,"rewardAmount":null,"evaluatedAt":"..."}

# 4. jackpot state: pool, win chance, active and pending configuration
curl -s localhost:8080/api/v1/jackpots/jackpot-fixed
```

To see a win, create a jackpot with a 100 % chance and repeat steps 1-3 with it:

```bash
curl -s -X POST localhost:8080/api/v1/jackpots -H 'Content-Type: application/json' -d '{
  "jackpotId":"always-wins","initialPool":1000,
  "contribution":{"type":"FIXED","percentage":10},
  "reward":{"type":"FIXED","chancePercentage":100}}'
```

### API

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/v1/bets` | Publish a bet to Kafka (`202`, idempotent per `betId`) |
| `GET` | `/api/v1/bets/{betId}` | Bet with its contribution and reward |
| `POST` | `/api/v1/maintenance/dead-letters/redrive?from=` | Re-publish dead-lettered bets recorded since `from` | 202 / 409 |
| `POST` | `/api/v1/bets/{betId}/reward-evaluation` | Evaluate a contributing bet for the jackpot reward |
| `GET` | `/api/v1/jackpots` | List jackpots |
| `GET` | `/api/v1/jackpots/{jackpotId}` | Pool, current win chance, active and pending configuration |
| `POST` | `/api/v1/jackpots` | Create a jackpot (`201`) |
| `PUT` | `/api/v1/jackpots/{jackpotId}/configuration` | Schedule a configuration for the next cycle |

Errors use RFC 9457 problem details (`400` validation with per-field `errors`, `404`, `409`).

### Contribution and reward configuration

Each jackpot has an initial pool and one policy of each kind; the `type` discriminator selects the
policy and new types can be added without touching the existing ones.

| Kind | `type` | Fields | Behaviour |
|---|---|---|---|
| Contribution | `FIXED` | `percentage` | `percentage` % of the stake goes into the pool |
| Contribution | `VARIABLE` | `initialPercentage`, `minimumPercentage`, `decreasePerPoolUnit` | Starts at `initialPercentage` and drops by `decreasePerPoolUnit` percentage points for every currency unit the pool has grown above its initial value, never below `minimumPercentage` |
| Reward | `FIXED` | `chancePercentage` | Constant win chance |
| Reward | `VARIABLE` | `initialChancePercentage`, `increasePerPoolUnit`, `poolLimit` | Starts at `initialChancePercentage` and grows by `increasePerPoolUnit` percentage points per currency unit of pool growth; 100 % once the pool reaches `poolLimit` |

Example: `initialPercentage 10`, `minimumPercentage 2`, `decreasePerPoolUnit 0.002` on a pool that started at
5 000 and now holds 6 000 gives `10 - 0.002 * 1000 = 8 %`.

A win pays out the whole pool and resets it to the initial value.

#### Configuration changes apply to the next cycle

A running jackpot is never reconfigured mid-cycle. `PUT /api/v1/jackpots/{id}/configuration` stores the
new configuration as *pending* with a timestamp; it becomes active, together with its initial pool, the
moment the current jackpot is won. A later `PUT` replaces an earlier pending change (one pending slot,
no history: the last decision before the draw wins). `GET` shows both the
active configuration (with `configurationSince`) and the pending one (with `scheduledAt`).

## Design

```
io.galion.jackpot
├── domain            pure Java: Bet, Jackpot, JackpotConfiguration, policies, DomainException hierarchy
├── application       use cases (PlaceBet, ContributeBet, EvaluateReward, JackpotConfiguration) + ports
└── infrastructure    adapters: web (REST, problem details), json (the one configuration JSON contract),
                      persistence (JPA + Flyway), messaging (outbox, Kafka), config (properties, seeding)
```

Hexagonal layout: the domain and application layers have no Spring Data, Kafka or web types. Ports
(`BetRepository`, `JackpotRepository`, `BetEventPublisher`, `RandomSource`, ...) are implemented in
`infrastructure`, which keeps the use cases testable with plain in-memory fakes.

**Errors.** Every deterministic rejection is a `DomainException` with a kind (`NOT_FOUND`, `CONFLICT`,
`INVALID`); the REST adapter maps the kind to a status and the Kafka error handler treats the whole
family as not retryable, so a new rule needs no adapter changes.

**One JSON contract.** `infrastructure/json` holds the jackpot configuration shape (polymorphic policy
DTOs with a `type` discriminator) used by the REST API, the seed file and the database column alike.

**Bet lifecycle.** `RECEIVED` (stored and queued for Kafka) → `CONTRIBUTED` (consumer applied it to the
pool) → `REWARD_EVALUATED` (drawn once; outcome and timestamp recorded). Each bet is drawn exactly once:
a repeated evaluation returns the recorded outcome instead of a new draw.

**Publishing: transactional outbox.** `POST /api/v1/bets` validates the jackpot and writes the bet and an
`outbox_messages` row in one transaction. After the commit `OutboxRelay` drains unpublished rows in id
order on its own thread (a 2 s poll is the safety net), sends a batch to `jackpot-bets` (key = `jackpotId`,
idempotent producer, `acks=all`) and marks rows published only after the broker confirms, up to the first
failed send. A crash between the two steps causes a redelivery, never a lost event. Published rows are
purged after `jackpot.outbox.retention`.

**Consuming: idempotent, with a dead-letter topic.** Three consumer threads (one per partition) record
each contribution exactly once; a redelivered bet is skipped. Transient failures are retried with
exponential backoff (8 attempts, 0.5 s → 30 s); records that can never be processed (malformed JSON,
invalid data, unknown jackpot) go unchanged to `jackpot-bets-dlt` with the failure in headers. Bets that
arrive from other producers (not through this API) get a bet record on consumption.

**Dead-letter re-drive.** `POST /api/v1/maintenance/dead-letters/redrive?from=<ISO instant>` re-publishes
every dead-lettered record from that instant on back to `jackpot-bets` (for example after the missing
jackpot has been created). It runs asynchronously, one run at a time (409 while one is in progress), and
records that fail again land in the dead-letter topic again. The endpoint exists only when
`jackpot.maintenance.enabled=true` (on in `docker compose` and the `local` profile).

**Consistency.** Contribution and evaluation lock the bet row and then the jackpot row
(`SELECT ... FOR UPDATE`), so concurrent evaluations of the same bet or concurrent contributions to the
same jackpot serialise correctly. Unique constraints on `bet_id` in the contribution and reward tables
back this up. Keying Kafka messages by `jackpotId` keeps all bets of one jackpot on one partition.

**Money.** `BigDecimal`, scale 2, `HALF_UP`. Percentages are `BigDecimal` in `[0, 100]`.

**Randomness.** `RandomSource` port backed by `SecureRandom`; tests inject fixed rolls.

**Schema.** Flyway migration `V1__init.sql`, Hibernate validates against it (`ddl-auto: validate`).

## Trade-offs and what I would do next

- In-memory H2 is required by the brief, so a restart drops bets, contributions, rewards and any
  outbox rows not yet sent, while Kafka keeps the consumer offsets (nothing is re-consumed). The outbox
  and locking work unchanged on PostgreSQL/MySQL.
  With a real database the outbox would be read with `FOR UPDATE SKIP LOCKED` to allow several relay
  instances, or replaced by Debezium CDC.
- The API carries no authentication (none was asked for). The dead-letter re-drive endpoint is
  therefore off by default (`jackpot.maintenance.enabled=false`); `docker compose` and the `local`
  profile turn it on. Put it behind operator auth before exposing the service.
- No authentication: the jackpot configuration endpoints would be admin-only in production.
- Swagger UI is on for convenience; disable it in production (`springdoc.swagger-ui.enabled=false`).
  The H2 console is only enabled with the `local` profile.
- Metrics exposed via Micrometer (`jackpot.outbox.published`, `jackpot.outbox.failed`, `jackpot.bets.consumed`,
  plus Spring Kafka's own); no tracing yet.
