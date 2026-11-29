# How to Run the Stack, the Tests and the Load Tests

This branch holds the DDD microservices (variant B): `identity-service`, `catalog-service` and
`execution-service` behind an Nginx gateway, one PostgreSQL per service, RabbitMQ for events, and Prometheus.
The architecture is described in `README.md`.

## Prerequisites

- Docker with Compose (images build on arm64 and amd64)
- Java 17+ and Maven, for the contract tests and Gatling (they run on the host, not in Docker)
- `curl` and `jq`, for the seed script and the smoke check

Expected folder layout (all under one parent folder):

```
masters/
  duty-desk-microservices/   this repository, branch ddd-microservices
  monolith/                  the monolith and the contract tests (monolith/contract-tests)
  duty-desk-load-tests/      Gatling simulations and the seed script
```

---

## 1. Start the stack

For the contract tests and the load tests, start it with the test overlay. The overlay creates the known
accounts `admin@dutydesk.com` / `Admin1-` and `guest@dutydesk.com` / `Guest1-`:

```bash
cd duty-desk-microservices
docker compose -f docker-compose.yml -f docker-compose.test.yml up -d --build --wait
```

Without the overlay (`docker compose up -d --build --wait`) no guest is created, and an admin is created only
when `ADMIN_EMAIL` and `ADMIN_PASSWORD` are set in `.env` (see `.env.example`).

`--wait` returns when every service is healthy, usually within a minute. On the first start two one-shot jobs
run before the services: `jwt-keys` creates the RS256 key pair and `broker-topology` creates the RabbitMQ
exchanges and queues. Both show as `Exited (0)` in `docker compose ps`; that is expected.

| URL | What |
|---|---|
| http://localhost/api/v1/... | the API (gateway, port 80) |
| http://localhost:9090 | Prometheus |
| http://localhost:3000 | Grafana (`admin` / `admin`), dashboard "DutyDesk Microservices" |
| http://localhost:15672 | RabbitMQ management (`dutydesk` / `dutydesk` unless changed in `.env`) |

The Grafana dashboard has the same panels as the monolith's, split per service; the "Service" selector at
the top filters them.

**Smoke check:**

```bash
curl -s -X POST http://localhost/api/v1/auth/jwt \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@dutydesk.com","password":"Admin1-"}' | jq
```

This should print `{token, expiresAt, participant}`.

**Stop:**

```bash
docker compose -f docker-compose.yml -f docker-compose.test.yml down       # keep the data
docker compose -f docker-compose.yml -f docker-compose.test.yml down -v    # wipe the data AND the JWT keys
```

After `down -v` new keys are generated, so every token saved earlier (for example in the Gatling CSV files) is
invalid. Seed again.

---

## 2. Run the contract tests

The black-box suite in `monolith/contract-tests` is the API specification. Run it against the gateway:

```bash
cd ../monolith/contract-tests
sh ../mvnw -q -B test -DbaseUrl=http://localhost:80                               # whole suite, 116 tests
sh ../mvnw -q -B test -DbaseUrl=http://localhost:80 -Dtest=TemplateContractTest   # one class
```

Reports are in `target/surefire-reports`. Every test creates its own data, so the suite can be re-run without
a reset. `ExecutionFactContractTest` takes a few seconds longer than the other classes on purpose. Two of its
tests use ids that do not exist, and execution-service waits up to 2 s for a replica row before it answers
422 (see the trade-offs in `README.md`).

---

## 3. Load tests: microservices round

> **The scripts in `duty-desk-load-tests` still target the old API and must be updated first.** Reading
> (`GET /api/v1/execution-facts`, `GET /api/v1/templates`) works unchanged. Everything else fails:
>
> | Step | Old (in the scripts) | Current contract |
> |---|---|---|
> | Admin password in `seed-data.sh` | `Admin-1` | `Admin1-` (test overlay) |
> | Login | `POST /api/v1/auth/authenticate` | `POST /api/v1/auth/jwt`, the response has `participant.id` |
> | Register | `POST /api/v1/auth/register` with `firstName`, `lastName` | `POST /api/v1/participants` with `fullName`, `email`, `password`, sent as admin |
> | Own id | `GET /api/v1/participants/me` | not available (400); take `participant.id` from the login response |
> | Record fact | `201`, body is a plain UUID string | `201`, body is `{"id": "..."}`: use `jsonPath("$.id")` |
> | Finish fact | `POST /api/v1/execution-facts/finished`, body is the id, `200` | `POST /api/v1/execution-facts/{id}/finish`, no body, `204` |
>
> The same changes apply to the monolith on branch `contract-tests-and-api-fixes`, so one updated version of
> the scripts serves both rounds.

**1. Start the stack** with the test overlay (section 1).

**2. Seed test data.** This creates 20 participants and 10 templates and writes `participants.csv`
(`executorId,jwt`) and `templates.csv` (`templateId`):

```bash
cd ../duty-desk-load-tests
BASE_URL=http://localhost:80 bash seed-data.sh
```

Tokens live 18 hours (`JWT_TIME_TO_LIVE`). Seed again on another day or after `down -v`.

**3. Run the simulation.** Repeat it 3 times and keep the median run:

```bash
TARGET_URL=http://localhost:80 mvn gatling:test -Dgatling.simulationClass=dutydesk.DutyDeskSimulation
```

It takes about 17 minutes: 50, 100 and 200 concurrent users for 5 minutes each, with 30 s ramps. Keep the
Prometheus UI open during the run (section 5).

**4. Save the results:**

```bash
cp -r target/gatling/* results/microservices/
```

---

## 4. Load tests: monolith round

**1. Switch stacks.** The two stacks use different ports (80 and 8080), but they compete for CPU, so never
run both during a measurement:

```bash
cd ../duty-desk-microservices
docker compose -f docker-compose.yml -f docker-compose.test.yml down

cd ../monolith
docker compose up -d --build
```

The monolith listens on port 8080 and brings its own Prometheus and Grafana (http://localhost:3000,
`admin` / `admin`). It needs an admin account with the password used by the seed script. The disposable
contract-test stack (`monolith/contract-tests/env/docker-compose.monolith.yml`) has the test accounts already,
but it builds an amd64 image that runs emulated on Apple Silicon. Do not use that stack for performance numbers.

For a fair comparison both stacks must run on the same machine with the same CPU architecture.

**2. Re-seed.** The monolith has its own database, so the ids are different:

```bash
cd ../duty-desk-load-tests
BASE_URL=http://localhost:8080 bash seed-data.sh
```

**3. Run** (3 times, keep the median):

```bash
TARGET_URL=http://localhost:8080 mvn gatling:test -Dgatling.simulationClass=dutydesk.DutyDeskSimulation
```

**4. Save the results:**

```bash
cp -r target/gatling/* results/monolith/
```

---

## 5. Where to find the thesis data

**Gatling HTML report.** After each run open `target/gatling/dutydesksimulation-<timestamp>/index.html`. The
first page has the numbers for the **C1 table**: mean, p50, p95 and p99 response time, requests per second, and
error rate.

**Prometheus (http://localhost:9090, tab "Graph").** Every service is a separate scrape job
(`job="identity-service"`, `job="catalog-service"`, `job="execution-service"`). Read the values at peak load
(200 users, around minute 15):

| What | Query |
|---|---|
| CPU per service | `process_cpu_usage` |
| Heap used per service, MB | `sum by (job) (jvm_memory_used_bytes{area="heap"}) / 1024 / 1024` |
| Requests per second per service | `sum by (job) (rate(http_server_requests_seconds_count[1m]))` |
| p95 request latency per service | `histogram_quantile(0.95, sum by (job, le) (rate(http_server_requests_seconds_bucket[1m])))` |
| Average replication lag, s | `rate(event_replication_lag_seconds_sum[5m]) / rate(event_replication_lag_seconds_count[5m])` |
| Worst replication lag, s | `max_over_time(event_replication_lag_seconds_max[5m])` |
| Requests that waited for a replica row | `sum by (replica, outcome) (increase(replica_wait_seconds_count[5m]))` |
| Messages waiting in RabbitMQ | `rabbitmq_queue_messages_ready` |

Use the "Graph" view and take a screenshot for the thesis.

**C3 "microservice tax".** In the old version (master) this was the share of `participant_service_call_seconds`
in the duty-service request time. That metric no longer exists, because no service calls another one on a
request path. For variant B the comparable numbers are:

- **Request path:** the p95 latency of `execution-service` against the monolith's p95 for the same endpoints.
  The difference is the cost of the extra hop through the gateway, with no cross-service calls.
- **Consistency cost:** the replication lag (average and worst) and the number of replica waits. Expect this to
  be close to zero under load, because the load test creates participants and templates only during seeding.

Compare the three variants to separate the cost of splitting into services (B against the monolith) from the
cost of badly chosen boundaries (A on master against B). See `monolith/MICROSERVICES_DDD_COMPARISON.md`,
section 6.

---

## Practical advice

- Run each scenario **3 times** and use the **middle result**. The first run is slower because of JVM warm-up;
  the third confirms the second.
- Between runs use `docker compose restart` (not `down`/`up`). The databases and the JWT keys survive, so the
  seeded CSV files stay valid, and the JVMs start cold.
- Save the Gatling `index.html` files separately. They are self-contained and can go into the thesis
  appendices.
