# How to Run Load Tests and Collect Thesis Data

## Prerequisites

You need **Java 17+**, **Maven**, and **Scala** installed locally (not in Docker). Gatling runs on your machine and hammers the stack running in Docker.

Check with:
```bash
java -version
mvn -version
```

---

## Round 1 — Microservices

**1. Start the stack**
```bash
cd D:/prejects/DutyManager/duty-manager-microservices
docker compose up -d --build
```
Wait ~30s for all containers to be healthy.

**2. Seed test data** (creates participants.csv and templates.csv)
```powershell
cd D:\prejects\DutyManager\duty-manager-load-tests
$env:BASE_URL = "http://localhost:80"
.\seed-data.ps1
```
This registers 20 test users and 10 templates via the live API and writes their UUIDs + JWTs into the CSV files Gatling will use.

**3. Run the simulation** (repeat 3 times, keep the median run)
```bash
TARGET_URL=http://localhost:80 mvn gatling:test -Dgatling.simulationClass=dutydesk.DutyDeskSimulation
```
Runs ~19 minutes. Watch Grafana at `http://localhost:3000` live during the test — take a screenshot around minute 15 when it hits 200 users.

**4. Save the results**
```bash
cp -r target/gatling/* results/microservices/
```

---

## Round 2 — Monolith

**1. Switch stacks**
```bash
cd D:/prejects/DutyManager/duty-manager-microservices
docker compose down

cd D:/prejects/DutyManager/duty-manager-backend
docker compose up -d --build
```

**2. Re-seed** — the monolith has a separate database, UUIDs will be different
```powershell
cd D:\prejects\DutyManager\duty-manager-load-tests
$env:BASE_URL = "http://localhost:8080"; $env:STACK = "monolith"
.\seed-data.ps1
```

**3. Run** (repeat 3 times)
```bash
TARGET_URL=http://localhost:8080 mvn gatling:test -Dgatling.simulationClass=dutydesk.DutyDeskSimulation
```

**4. Save results**
```bash
cp -r target/gatling/* results/monolith/
```

---

## Where to Find the Thesis Data

**Gatling HTML report** — after each run, open:
```
target/gatling/dutydesksimulation-<timestamp>/index.html
```
This gives you a full HTML report with charts. The numbers you need for the **C1 table** are on the first page:
- Mean, p50, p95, p99 response times
- Requests/sec throughput
- Error rate %

**Grafana screenshots** — taken during the run at peak load (200 users, ~minute 15):
- CPU Usage panel → avg CPU %
- JVM Heap Used panel → peak heap MB
- Cross-Service Call Latency panel → for the **C3 "microservice tax"** table (microservices run only)

**C3 overhead formula** — from Grafana during the microservices run at 100 users:
```
overhead % = avg participant_service_call_seconds / avg http_server_requests_seconds (duty-service only) × 100
```

---

## Practical Advice

- Run each scenario **3 times** and use the **middle result** — first run is always slower due to JVM warmup, third is a confirmation.
- Between runs do `docker compose restart` (not `down/up`) so the DB keeps seed data but the JVM restarts cold.
- Save the Gatling `index.html` files separately — they are self-contained and can be included as appendices in your thesis.
