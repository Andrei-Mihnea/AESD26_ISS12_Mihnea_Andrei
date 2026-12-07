# OptimizationWorker

Separate Java 21 / Spring Boot project for the VROS optimization pipeline. It consumes VRP scenario requests from RabbitMQ, builds capacity-constrained tours with a greedy nearest-neighbor heuristic, and publishes correlated `SOLVED` or `UNROUTABLE` results.

## DDD and CQRS structure

```text
com.example.optimizationworker/
  domain/entities/               OptimizationJob
  application/commands/          AcceptOptimizationRequestCommand
                                 AcceptOptimizationRequestCommandHandler
                                 GreedyVrpSolver
  application/interfaces/        AcknowledgmentPublisher
  infrastructure/messaging/      Request/result publishers, request listener, DLQ handler
  infrastructure/configuration/  RabbitMQ topology and JSON converter
```

The Rabbit listener returns a future and dispatches optimization with `@Async` to a fixed-size `ThreadPoolTaskExecutor`. Listener concurrency matches the pool size, and QoS prefetch bounds unacknowledged work; additional jobs remain queued at RabbitMQ while those slots are busy. The solver assigns each vehicle the nearest unassigned delivery that fits its remaining capacity. It asks DistanceService for candidate distances and the total distance of each completed tour. Integration JSON records remain under `com.example.vros.messaging` in both projects so they share the same broker contract.

## Run

Start PostgreSQL and RabbitMQ from the existing API project:

```bash
cd ../lab4
docker compose up -d --wait db rabbitmq
```

Run VROS in one terminal from `lab4`:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

Run the worker in another terminal from `OptimizationWorker`:

```bash
./mvnw spring-boot:run
```

The worker listens on port `8082` and uses RabbitMQ for optimization requests and results. The API and worker use `localhost:5672`, username `vros`, password `vros-password` for the local broker. Override with `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, and `RABBITMQ_PASSWORD`.

RabbitMQ management: http://localhost:15672 (same broker credentials).

## DistanceService REST API

Run `./mvnw spring-boot:run` from `DistanceService` in a separate terminal. It listens on port `8083` and builds its own executable JAR with `./mvnw package`. It owns the validation and Haversine calculations for distance estimation. Both estimates use only the supplied coordinates, so the service needs no database, broker, or VROS credentials. Set `DISTANCE_SERVICE_URL` on the worker if the service runs at a different address.

| Method and path | Input | Result |
|---|---|---|
| `GET /api/distance` | `fromLat`, `fromLon`, `toLat`, `toLon` query parameters | `{"distanceKm":111.19508}` for one degree of longitude on the equator |
| `POST /api/distance/round-trip` | JSON with a `depot` coordinate and an ordered `stops` list | Total estimated kilometers from the depot through each stop and back to the depot |

Coordinates use decimal degrees. Each JSON coordinate has `latitude` and `longitude` fields. Missing or out-of-range coordinates and empty stop lists return HTTP 400. The round-trip POST computes a value without changing state, so both calls are safe to retry.

```json
{
  "depot": {"latitude": 0, "longitude": 0},
  "stops": [{"latitude": 0, "longitude": 1}, {"latitude": 0, "longitude": 2}]
}
```

## Worker resilience

The worker applies retry around the entire attempt. Each attempt acquires a semaphore slot, checks the circuit breaker, acquires a rate permit, and makes the HTTP call. The HTTP client has separate connect and read timeouts. One failed transient attempt releases its slot before the retry delay. Transport errors and HTTP 408, 500, 502, 503, and 504 can be retried. Permanent response errors and invalid response payloads surface as HTTP 503 on the demo endpoint.

After transient retries are exhausted, or when the circuit, bulkhead, or rate limiter rejects a call, the worker estimates the distance locally using a spherical approximation and records the fallback reason. Local rejections skip retries and are excluded from the breaker failure rate. The worker can still produce routes during short outages.

Worker settings live under `optimization.worker.distance-resilience` in `application.properties`. Override any value using Spring Boot command-line properties.

| Setting | Default | Reason |
|---|---|---|
| `connect-timeout`, `read-timeout` | 250 ms, 500 ms | The distance calculation is fast, so a stalled local service should release the worker quickly. |
| `retry-attempts`, `retry-delay` | 2 total, 100 ms apart | One extra attempt can recover a transient error with a small delay and bounded extra traffic. |
| `circuit-window-size`, `circuit-failure-rate` | 6 actual attempts, 50% | A few observations let the breaker react quickly without opening on one failure. |
| `circuit-open-duration`, `circuit-half-open-calls` | 5 s, 2 probes | Pause traffic briefly and verify recovery with two calls. The first request after the pause starts probing. |
| `bulkhead-max-concurrent-calls` | 4 | Matches the default worker job pool. Excess callers immediately use the fallback. |
| `rate-limit`, `rate-limit-period` | 200 attempts per second | Bounds bursts from candidate comparisons and counts retries against the same budget. |
| `enabled` | `true` | Set `false` for direct-call baseline comparisons. The baseline keeps the same transport timeouts. |

### Demonstration and measurements

1. With both apps running, open [the worker distance endpoint](http://localhost:8082/api/distance?fromLat=0&fromLon=0&toLat=0&toLon=1). It returns about 111.195 km.
2. Stop only DistanceService and repeat the request three times. The worker still returns 200, and the fallback count rises. Six failed attempts open the circuit. Send another request within the open period and verify that the HTTP error count stays at six using `vros.distance.remote.calls?tag=outcome:error`.
3. Restart DistanceService. After the five-second open period, send one worker request and check for `half_open`. Send a second successful request and check for `closed`.
4. Run `./mvnw -Dtest=RestDistanceEstimatorTest test` from the worker to reproduce a temporary 503, a blocked HTTP response, a stopped service, the circuit transitions, a concurrent burst, and rate-limit overflow using a controllable local HTTP server.

Actuator exposes [the metric list](http://localhost:8082/actuator/metrics). Read individual metrics at `/actuator/metrics/{metric}`. The Resilience4j instance is named `distanceService`.

- `resilience4j.retry.calls` and `resilience4j.circuitbreaker.state` show retry outcomes and circuit state. For example, append `?tag=state:open` to the state metric.
- `resilience4j.bulkhead.available.concurrent.calls` and `resilience4j.ratelimiter.available.permissions` show remaining capacity.
- `vros.distance.remote.calls` counts and times actual HTTP attempts by `outcome`. `vros.distance.fallbacks` counts local estimates by `reason`.

| Experiment | Direct baseline | Resilience enabled |
|---|---|---|
| Service stopped | One failed attempt and HTTP 503 | Two failed attempts and a local estimate while the circuit permits requests |
| Two simultaneous requests with one bulkhead slot | Both requests reach the slow server | One remote call and one immediate fallback. Actuator health still responds while the first call is blocked. |
| Five requests with a one-slot bulkhead and two permits per 30 s | Five remote calls and two concurrent at peak | Two remote calls and one concurrent at peak. Actuator counted one bulkhead fallback and two rate-limit fallbacks. |

To run the HTTP baseline, start the worker with `./mvnw spring-boot:run -Dspring-boot.run.arguments=--optimization.worker.distance-resilience.enabled=false`.

## Test through Swagger

1. Open http://localhost:8080/swagger-ui/index.html and keep v2 selected.
2. Call public POST /login and paste accessToken into Authorize → bearerAuth.
3. Create/select a scenario containing vehicles and deliveries.
4. Execute POST /api/v2/scenarios/{id}/solve. It needs no request body and returns 202 with requestId, scenarioId, status SUBMITTED, and submittedAt.
5. The worker logs the received request and its published result. VROS stores the result under the same request ID. Poll GET /api/optimization-jobs/{requestId}/status and fetch GET /api/optimization-jobs/{requestId}/solution after it completes.

The endpoint also exists under `/api/scenarios/{id}/solve` and `/api/v1/scenarios/{id}/solve`. Existing POST permissions apply. Missing scenarios return 404; broker publication failures return 503.

## Messaging contract

- Durable direct exchange: `vros.optimization`
- Request routing key: `optimization.requested`; queue: `vros.optimization.requests.v2`
- Acknowledgment routing key: `optimization.acknowledged`; queue: `vros.optimization.acknowledgments`
- Progress routing key: `optimization.progress`; queue: `vros.optimization.progress`
- Failed requests route through `vros.optimization.dlx` to `vros.optimization.requests.dlq` after configured retries.

Worker retries transient request-processing failures up to `OPTIMIZATION_RETRY_MAX_ATTEMPTS` (default 3), with a linear delay of `OPTIMIZATION_RETRY_DELAY_MS` per attempt (default 200 ms). Invalid requests are rejected immediately. Exhausted failures are dead-lettered; the DLQ listener logs message ID, correlation ID, reason, and RabbitMQ `x-death` details, and publishes a correlated `FAILED` result when the request payload can be decoded.

Set `OPTIMIZATION_WORKER_POOL_SIZE` to cap parallel optimizations (default 4) and `OPTIMIZATION_WORKER_PREFETCH` to set RabbitMQ QoS prefetch (default 1). The executor queue is bounded to available prefetch slots. Every `OPTIMIZATION_METRICS_INTERVAL_MS` (default 10 seconds), logs report completed/failed jobs per second, average duration, active threads, and queue depth. RabbitMQ Management also exposes ready/unacknowledged queue counts for broker-side throughput observation.

Request JSON contains a request UUID, scenario ID/name, timestamp, selected vehicle IDs/capacities/depot coordinates, and delivery IDs/demands/customer coordinates. The request is a snapshot, so the worker does not query the API database. Result JSON contains requestId, scenarioId, status, acknowledgedAt, and routes. Each route contains vehicleId, deliveryIds in visit order, totalDemand, and estimated distanceKm. If no feasible assignment exists, status is `UNROUTABLE` and routes is empty.

Both projects declare the same topology, so either can start first. API request publication and worker result publication wait for RabbitMQ publisher confirmation. The listener container acknowledges incoming deliveries after successful handling. Delivery is at least once; requestId correlates repeated deliveries.

The small JSON contract records under `com.example.vros.messaging` are present in both independent projects; keep their fields and queue names aligned when changing the contract.

## Verification

Run `./mvnw test` in either project. Worker tests cover the correlated routing result, transient retry attempts, immediate rejection of invalid input, and DLQ failure reporting. API tests cover job state/result retrieval and scenario snapshot publication. Broker routing itself should be exercised with RabbitMQ running.
