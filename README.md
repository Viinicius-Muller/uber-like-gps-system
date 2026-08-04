# Uber-like GPS System

Read in [Português](README-pt.md)

A Spring Boot study project: devices send GPS pings over HTTP, the pings go through Kafka, and a
consumer saves them into MongoDB. You can then query a device's history or find who is near a point.

## Features

- `POST` endpoint that publishes a location ping to Kafka
- `@KafkaListener` (batch mode) that buffers pings and bulk-inserts them into MongoDB every 5s
- Paginated history per device
- `/nearby` search using a MongoDB geospatial index
- Topic auto-creation on startup via a `NewTopic` bean

## Why It's Built This Way

**At-least-once delivery.** Auto-commit is off and the listener runs with `ack-mode=manual`. The
`Acknowledgment` is held until the pings actually land in MongoDB. Committing on arrival would be
at-most-once: a crash between poll and write loses pings silently. A duplicate ping is harmless, a
missing one isn't.

**Coalescing instead of writing every ping.** Pings go into a `ConcurrentHashMap` keyed by
`deviceId`, keeping only the newest per device, and a scheduled flush bulk-inserts them every 5s. A
fleet reporting once per second only needs its last position for "where is everyone now" — this cuts
write volume and turns N round trips into one.

**Three indexes, each with a job.** A compound `{deviceId: 1, timestamp: -1}` serves the history
query already sorted; a `2dsphere` on `coordinates` serves `/nearby`; a TTL on `timestamp` expires
pings after 7 days so there's no cleanup job. The `/nearby` aggregation runs the geo match *first* —
it's the most selective filter, so every later stage works on a small set.

**Failure handling.** A failed flush merges back into the buffer and pushes the acks back, so offsets
are retried instead of dropped. The buffer is capped at 50k devices so a long Mongo outage can't fill
the heap. `ErrorHandlingDeserializer` plus re-validation in the consumer means malformed pings are
skipped, not stuck on the partition. `@PreDestroy` does a final flush on shutdown.

## Tech Stack

- Java 17
- Spring Boot 4.1.0
- Spring for Apache Kafka
- Spring Data MongoDB
- Spring Web (MVC) + Validation
- Lombok
- Maven

## Prerequisites

- JDK 17
- Docker (runs Kafka, ZooKeeper and MongoDB via `docker-compose`)

## Getting Started

1. Create your `.env` file:

   ```bash
   cp .env.example .env
   ```

   Set at least `MONGO_PASSWORD`, and use the same password inside `MONGODB_URI`.

2. Start the infrastructure:

   ```bash
   docker compose up -d
   ```

3. Run the application:

   ```bash
   ./mvnw spring-boot:run
   ```

   On Windows: `mvnw.cmd spring-boot:run`

   The app starts on `http://localhost:8020`.

## Usage

Send a ping:

```bash
curl -X POST http://localhost:8020/api/location/ping \
  -H 'Content-Type: application/json' \
  -d '{"deviceId":"driver-1","latitude":-23.5505,"longitude":-46.6333}'
```

Wait ~5 seconds (the consumer flushes in batches), then read it back:

```bash
# history of one device
curl 'http://localhost:8020/api/location/device/driver-1'

# devices within 5 km, seen in the last 10 minutes
curl 'http://localhost:8020/api/location/nearby?lat=-23.5505&lon=-46.6333&radiusKm=5&withinMinutes=10'
```

## Project Structure

```
src/main/java/com/muller/uber_like_gps_system/
├── UberGpsSystemApplication.java     # main class
├── config/KafkaTopicConfig.java      # declares the "device-locations" topic
├── controller/LocationController.java  # REST endpoints
├── dto/SendLocationDTO.java          # request body
├── exception/GlobalExceptionHandler.java  # error responses
├── model/DeviceLocation.java         # Mongo document + indexes
├── repository/                       # queries, including the /nearby aggregation
└── service/
    ├── LocationProducerService.java  # sends pings to Kafka
    ├── LocationConsumerService.java  # consumes and saves to MongoDB
    └── LocationQueryService.java     # read side
```

## Configuration

Defined in `.env` (see `.env.example`):

| Variable | Default |
|---|---|
| `SPRING_PORT` | `8020` |
| `MONGODB_URI` | `mongodb://gps:gps@localhost:27017/gps?authSource=admin` |
| `KAFKA_SERVER_URL` | `localhost:9092` |
| `KAFKA_CONSUMER_GROUP_ID` | `gps-group` |
| `KAFKA_TOPIC` | `device-locations` |
| `KAFKA_PARTITIONS` | `3` |

Kafka tuning lives in `src/main/resources/application.properties` (batch listener, manual ack,
max 500 records per poll).

## Tests

```bash
./mvnw test      # Windows: mvnw.cmd test
```

Coverage is still small — a context-load test and a DTO test. The MongoDB container must be running.

## Status

Personal learning project, not production-ready: no authentication, no rate limiting, no CI, and the
consumer buffer lives in memory.

Repository: [Viinicius-Muller/uber-like-gps-system](https://github.com/Viinicius-Muller/uber-like-gps-system)
