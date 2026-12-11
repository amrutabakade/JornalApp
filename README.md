# Journal App

Spring Boot REST API for personal journaling, with an event-driven backbone built on **Apache Kafka** and a **Redis** cache / counter store.

**Stack:** Java 17, Spring Boot 3.5, Spring Security (HTTP Basic, BCrypt, role-based access), Spring Data MongoDB, Spring Kafka, Spring Data Redis + Spring Cache, Spring Scheduling, Spring Mail, JUnit 5, Mockito, Embedded Kafka, Docker Compose.

## Architecture

```mermaid
flowchart LR
    Client -->|REST + Basic Auth| API[Journal API]
    API -->|journal entries| Mongo[(MongoDB)]
    API <-->|read-through cache, TTL 10 min| Redis[(Redis)]
    API -->|JournalEntryEvent| K1[[journal-events]]
    K1 --> C1[JournalEventConsumer]
    C1 -->|atomic Lua: dedupe + HINCRBY| Redis

    Cron[Weekly scheduler] -->|SentimentData| K2[[weekly-sentiment]]
    K2 --> C2[SentimentNotificationConsumer] --> Mail[SMTP email]
    K1 -. retries exhausted .-> D1[[journal-events.DLT]]
    K2 -. retries exhausted .-> D2[[weekly-sentiment.DLT]]
```

### Where Kafka is used
| Flow | Producer | Topic | Consumer |
|---|---|---|---|
| Journal entry created / updated / deleted | `JournalEntryService` | `journal-events` (3 partitions, keyed by username so one user's events stay ordered) | `JournalEventConsumer` updates Redis activity counters |
| Weekly sentiment report | `UserSchedular` (`@Scheduled`, Sundays 09:00) | `weekly-sentiment` | `SentimentNotificationConsumer` sends the email |

- Producer: `acks=all`, idempotent producer, JSON serialization.
- Consumers: `ErrorHandlingDeserializer`, 3 retries (1 s back-off), then **dead-letter topic** (`<topic>.DLT`).
- Resilience: a Kafka outage never breaks the REST API (events are best-effort, short `max.block.ms`). If the broker is down when the weekly job runs, the job falls back to emailing directly.

### Where Redis is used
- **Cache** (`@Cacheable` / `@CacheEvict`, `RedisCacheManager`): `GET /jrnl/{id}` is served from Redis after the first read; update and delete evict the entry. JSON values with a type allow-list, 10 min TTL.
- **Per-user counters**: Redis hash `journal:stats:{username}` (created / updated / deleted / lastActivity), exposed at `GET /jrnl/stats`.
- **Idempotent consumer**: Kafka is at-least-once, so each event id is recorded with `SET NX EX` and the counter update runs in one **Lua script** - a redelivered event is never counted twice.

## Run it

```bash
docker compose up -d          # Kafka, Redis, Kafka UI (:8090), RedisInsight (:5540)
./mvnw spring-boot:run
```

Configuration lives in `src/main/resources/application.yml` (localhost defaults, no secrets). Override with environment variables, e.g.:

```bash
SPRING_DATA_MONGODB_URI=mongodb+srv://...   SPRING_MAIL_USERNAME=...   SPRING_MAIL_PASSWORD=...
SPRING_DATA_REDIS_HOST=...   SPRING_DATA_REDIS_PASSWORD=...   SPRING_KAFKA_BOOTSTRAP_SERVERS=...
```

A git-ignored `application.properties` in the project root also works and takes precedence over `application.yml`.
MongoDB is not part of the compose file; use Atlas or a local replica set (the app uses Mongo transactions).

## Demo script

```bash
# 1. register (opted in to the weekly sentiment email)
curl -X POST localhost:8080/public/createUser -H "Content-Type: application/json" \
  -d '{"username":"demo","password":"demo123","email":"demo@example.com","sentimentAnalysis":true}'

# 2. create an entry  -> publishes a CREATED event to Kafka
curl -u demo:demo123 -X POST localhost:8080/jrnl -H "Content-Type: application/json" \
  -d '{"title":"Day 1","content":"Feeling happy and grateful today","date":"2026-12-08T09:00:00"}'

# 3. list entries to get an id, then read that entry twice
#    -> the first call hits MongoDB, the second is served from Redis
curl -u demo:demo123 localhost:8080/jrnl
curl -u demo:demo123 localhost:8080/jrnl/<id>
curl -u demo:demo123 localhost:8080/jrnl/<id>

# 4. Redis counters filled by the Kafka consumer
curl -u demo:demo123 localhost:8080/jrnl/stats
# {"created":1,"updated":0,"deleted":0,"lastActivity":"2026-12-08T..."}
```

What to show in the UIs (Kafka UI at http://localhost:8090, RedisInsight at http://localhost:5540): Kafka UI -> topic `journal-events` (the JSON events), Redis Insight -> keys `journalEntries::<id>` (cache) and `journal:stats:demo` (hash).
To trigger the weekly report on demand, call `POST /admin/trigger-weekly-report` as a user with the `ADMIN` role, then check `weekly-sentiment` in Kafka UI and your inbox.

## Tests

```bash
./mvnw test -Dtest="EntryStatsServiceTest,RedisCacheConfigTest,SentimentAnalysisServiceTest,UserSchedularTest,KafkaMessagingIntegrationTest"
```

- `KafkaMessagingIntegrationTest` starts an **embedded Kafka broker** (no Docker needed) and verifies producer -> consumer delivery for both topics, plus retry -> dead-letter routing when email sending keeps failing.
- Unit tests cover the Redis stats / idempotency logic, the JSON cache serializer, the scheduler (including the Kafka-down fallback) and the sentiment scorer.

## Known limitations / next steps
- Events are published directly after the Mongo write. A transactional outbox would guarantee no event is lost if the app crashes between the two.
- Sentiment analysis is a small lexicon-based scorer, deliberately isolated behind `SentimentAnalysisService` so it can be replaced by an ML model or external API.
- Authentication is HTTP Basic; JWT would be the natural next step before splitting into separate services.
