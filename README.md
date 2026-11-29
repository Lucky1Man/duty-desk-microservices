# DutyDesk - microservices by bounded context (DDD)

The microservices version of DutyDesk for the master's thesis comparison with the monolith. The services follow
the bounded contexts of the domain, own their data, and never call each other. Data another context needs is
replicated through events.

Frontend: https://github.com/Lucky1Man/duty-manager-frontend

## Architecture

```
                         +-----------------------------+
   client  ---- :80 ---> |  gateway (Nginx)            |  routes by path prefix, nothing else
                         +--+-----------+-----------+--+
                            |           |           |
             /api/v1/auth   |           |           |  /api/v1/execution-facts
         /api/v1/participants   /api/v1/templates   |
                            v           v           v
                 +-----------+   +-----------+   +---------------------------+
                 | identity  |   | catalog   |   | execution                 |
                 | service   |   | service   |   | service                   |
                 +-----+-----+   +-----+-----+   | facts, testimonies        |
                       |               |         | participant_view (replica)|
                  identity-db     catalog-db     | template_view (replica)   |
                       |               |         +-------------+-------------+
                    outbox          outbox                     |
                       |               |                  execution-db
                       +---> RabbitMQ <+---------> (consumes events)
```

| Service | Bounded context | Owns | Routes |
|---|---|---|---|
| identity-service | Identity & Access | `accounts` (email, password hash, full name, role, version) | `/api/v1/auth/**`, `/api/v1/participants/**` |
| catalog-service | Duty Catalog | `templates` (name, description, version; pg_trgm fuzzy search) | `/api/v1/templates/**` |
| execution-service | Duty Execution (core) | `execution_facts`, `testimonies`, read-only replicas `participant_view`, `template_view` | `/api/v1/execution-facts/**` |

Infrastructure: Nginx gateway, one PostgreSQL 15 per service, RabbitMQ, Prometheus.

### Rules the design follows

- **No synchronous calls between services.** Every request reaches one service and one database.
- **Events with a transactional outbox.** identity and catalog write the event row in the same transaction as
  the data. A relay sends it to RabbitMQ right after the commit, and a scheduled sweep (every second) picks up
  leftovers, for example after a broker outage. The relay locks rows with `FOR UPDATE SKIP LOCKED`, so several
  replicas can relay at once, and deletes an event only after the broker confirmed it (at-least-once delivery).
- **Event-carried state transfer.** Events carry the full current state and the aggregate version.
  execution-service upserts idempotently and ignores events whose version is not newer than its row.
  A deleted template stays as a tombstone so that a late, older event can not bring it back.

  | Publisher | Events | Routing keys |
  |---|---|---|
  | identity-service (exchange `identity.events`) | ParticipantRegistered | `participant.registered` |
  | catalog-service (exchange `catalog.events`) | TemplateCreated, TemplateChanged, TemplateDeleted | `template.created`, `template.changed`, `template.deleted` |

  Events that keep failing in the consumer are retried 5 times, then moved to the queue `execution.dead-letters`.
- **JWT RS256.** Only identity-service has the private key. The other services verify tokens with the public key
  (a mounted file, never fetched at request time) using Spring Security's OAuth2 resource server.
  Claims: `sub` = participant id, `email`, `name`, `role`. The key pair is created on the first start by the
  one-shot `jwt-keys` job into two volumes: the private-key volume is mounted only into identity-service.
- **Authorization from claims only.** Ownership checks compare the fact's executor with `sub`; nobody asks
  identity-service.
- **No shared code.** Each service is an independent Spring Boot 3.2 / Java 17 project. Small infrastructure
  classes (problem responses, time zone filter, paging, masking, outbox) are duplicated on purpose.

### Behavior that crosses contexts

- Recording a fact with a template and no description copies the template's description (a snapshot that never
  changes). The fact shows the template's current name, joined from `template_view`.
- Deleting a template keeps its facts; execution-service sets their `templateId` to null when it receives
  TemplateDeleted, so `templateName` is null too.
- Executor and witness names come from `participant_view`.
- A participant acting for themselves needs no replica: the signed token proves they exist, and their
  `participant_view` row is created from the claims if the registration event has not arrived yet.

### Deliberate trade-offs

- **Bounded wait on a replica miss.** A client may create a template or participant and use its id in the very
  next request, before the event reached execution-service. Answering 422 "unknown" would be wrong, and calling
  the owning service would bring back synchronous coupling. On a miss, execution-service polls its local replica
  (every 20 ms, up to 2 s; `REPLICA_WAIT_POLL_INTERVAL_MS`, `REPLICA_WAIT_TIMEOUT_MS`) before it answers 422.
  Misses are rare, so the normal path costs nothing; an id that really does not exist costs the full timeout.
  Every wait is measured as `replica_wait_seconds{replica, outcome}`.
- **Eventual consistency of names.** A renamed template shows its old name on facts for the few milliseconds
  until TemplateChanged is applied.
- **Broker topology as infrastructure.** The one-shot `broker-topology` job declares exchanges, queues and
  bindings (`rabbitmq/topology.json`) before any service starts, so events published before the consumer's
  first start are queued, not dropped. The services also declare the same objects themselves (idempotent).

## Run

Requirements: Docker with Compose. Images build on arm64 and amd64.

```bash
cp .env.example .env              # optional: admin account, passwords, ports
docker compose up -d --build --wait
```

| URL | What |
|---|---|
| http://localhost/api/v1/... | the API (gateway) |
| http://localhost:9090 | Prometheus |
| http://localhost:3000 | Grafana (admin/admin) |
| http://localhost:15672 | RabbitMQ management (user/password from `.env`, default dutydesk/dutydesk) |

Stop with `docker compose down` (add `-v` to delete all data and the JWT key pair).

## Contract tests

The black-box suite in `monolith/contract-tests` is the API specification. The test overlay adds the test
accounts `admin@dutydesk.com` / `Admin1-` and `guest@dutydesk.com` / `Guest1-` (GUEST, read-only, masked).

```bash
docker compose -f docker-compose.yml -f docker-compose.test.yml up -d --build --wait
cd ../monolith/contract-tests
sh ../mvnw -q -B test -DbaseUrl=http://localhost:80                               # whole suite
sh ../mvnw -q -B test -DbaseUrl=http://localhost:80 -Dtest=TemplateContractTest   # one class
```

Every test creates its own data, so the suite can be re-run on the same databases.

## Configuration

Only environment variables (see `docker-compose.yml` and each service's `application.yml`).

| Variable | Service | Meaning |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | all | the service's own database |
| `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD` | all | the broker |
| `JWT_PUBLIC_KEY_LOCATION` | all | public key (PEM), e.g. `file:/run/keys/public/jwt-public.pem` |
| `JWT_PRIVATE_KEY_LOCATION` | identity | private key (PKCS#8 PEM) |
| `JWT_TIME_TO_LIVE`, `JWT_ISSUER` | identity | token lifetime (default `PT18H`) and issuer |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_FULL_NAME` | identity | admin seeded on start (skipped when empty) |
| `GUEST_EMAIL`, `GUEST_PASSWORD`, `GUEST_FULL_NAME` | identity | guest seeded on start, set only by the test overlay |
| `OUTBOX_SWEEP_INTERVAL_MS`, `OUTBOX_BATCH_SIZE` | identity, catalog | outbox relay sweep |
| `REPLICA_WAIT_TIMEOUT_MS`, `REPLICA_WAIT_POLL_INTERVAL_MS` | execution | bounded wait on a replica miss |

## Observability

Every service exposes `/actuator/health` and `/actuator/prometheus`; Prometheus scrapes them every 5 s, plus the
RabbitMQ metrics endpoint. Metrics specific to this design (execution-service):

| Metric | Meaning |
|---|---|
| `event_replication_lag_seconds{event}` | time from the event's `occurredAt` in the publisher to its application in execution-service |
| `replica_wait_seconds{replica, outcome}` | requests that had to wait for a replica row (`found` or `missing` after the timeout) |

`http_server_requests_seconds` (with histogram buckets) gives the request latency of every service.

## Layout

```
docker-compose.yml        the stack
docker-compose.test.yml   test accounts for the contract tests
gateway/nginx.conf        routing by path prefix
prometheus/               scrape configuration
rabbitmq/topology.json    exchanges, queues and bindings
identity-service/         Identity & Access
catalog-service/          Duty Catalog
execution-service/        Duty Execution
```
