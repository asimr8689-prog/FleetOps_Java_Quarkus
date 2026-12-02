# PROJECT_REPORT — FleetOps

## What this is

A fleet operations management REST API (Java 21, Quarkus, PostgreSQL, Kafka, Redis) built
entirely by hand in a sandboxed environment with **no access to Maven Central, no Docker
daemon, and no Kafka broker**. This report states plainly what was and wasn't actually
executed, per the project's own instructions ("do not claim integration works if only
mocks were used").

## Environment constraints (confirmed, not assumed)

- `java -version` → OpenJDK 21.0.13 and `mvn -version` → Maven 3.9.11 are both present.
- `curl` to `repo.maven.apache.org` returned **HTTP 403** from the sandbox's egress proxy,
  and `~/.m2/repository` contains **zero** Quarkus artifacts. Maven Central is not
  reachable, so `mvn package`, `mvn test`, `mvn quarkus:dev` and any form of real
  compilation against the Quarkus/Jakarta classpath **have never been run**.
- `docker --version` succeeds but `docker ps` fails: **no Docker daemon** is running, so
  `docker compose up` has never been executed.
- No Kafka broker is available in this sandbox (no `kafka-server-start.sh`, no cached
  distribution).
- **PostgreSQL 16** and **Redis 7** server binaries *are* installed and were actually
  started and used for real (see below) — this is the one part of the stack that could be
  genuinely exercised.

## What was actually verified (real execution, not mocked)

1. **Database schema** — `V1__init_schema.sql` was applied with `psql` against a real,
   running PostgreSQL 16 instance: **0 errors**, all 12 tables and their indexes created.
2. **Seed data** — `V2__seed_data.sql` loaded with 0 errors; row counts confirmed by
   direct query (2 organizations, 5 users, 4 vehicles, 4 drivers, 2 trips, 2 maintenance
   records, 2 fuel entries, 2 expense entries).
3. **Constraints** — confirmed for real against live data:
   - the `(organization_id, vin)` unique constraint rejects a duplicate VIN
     (`duplicate key value violates unique constraint`);
   - `ON DELETE CASCADE` from `organizations` correctly removes dependent `users` and
     `vehicles` rows (verified inside a rolled-back transaction).
4. **Redis** — a real `redis-server` instance was started and round-tripped `SET`/`GET`
   and `INCR`/`EXPIRE`/`TTL` (the exact command sequence `RateLimitFilter` and
   `CacheService` use) successfully.
5. **JWT keypair** — `privateKey.pem`/`publicKey.pem` are a real RSA-2048 keypair
   generated with `openssl`; a sign/verify round-trip with `openssl dgst` was performed
   and succeeded, confirming the keys are valid and paired correctly.
6. **`docker-compose.yml`** — validated with `docker compose config` (resolves cleanly,
   0 errors) even though the stack itself was never started (no daemon).
7. **Source structure** — all 98 Java files (88 main + 10 test) were checked with a
   custom script: braces/parens balanced in every file, every file has a `package`
   declaration, and every internal (`com.fleetops.*`) import resolves to a type that
   actually exists in this source tree (102 internal types discovered, 0 missing). This
   is **not** the same guarantee as a successful `javac`/Maven compile — it cannot catch
   type errors, missing external-library symbols, or annotation-processor issues — but it
   does rule out the most common hand-written-code mistakes (unbalanced braces, typoed
   internal class names, missing package statements).

## What was NOT verified (explicitly)

- **The application has never been compiled or started.** No `BUILD SUCCESS`, no running
  Quarkus process, no HTTP request has ever actually hit any `@Path` resource.
- **The 34 JUnit 5 / REST Assured tests have never been executed.** They are written
  against the real Quarkus Test framework (`@QuarkusTest`), the `%test` profile (H2 +
  SmallRye in-memory messaging connector, both configured in `application.properties`),
  and are designed to run with zero external services — but `mvn test` was never run, so
  "34 tests, all passing" is a design intent, not a result. A bug in any service class,
  DTO mapping, or JPQL query string would only surface on a real run.
- **Kafka itself was never touched.** The event producers/consumers are written against
  the real SmallRye Reactive Messaging / Kafka client APIs, and the test suite's
  `EventProcessingTest` targets the in-memory connector (a supported SmallRye testing
  mode, not Kafka itself) — so idempotent-consumer logic is exercised, but the real
  Kafka wire protocol, partitioning, consumer-group rebalancing and the configured
  dead-letter-queue behavior are unverified.
- **Docker image build was never attempted** (no daemon), so the multi-stage `Dockerfile`
  is unverified beyond manual review.
- **Hibernate/JPA mappings, Flyway's actual migration run via Quarkus, and SmallRye JWT's
  actual token issuance/verification** are all unverified — the SQL files were applied
  directly with `psql`, which proves the SQL is valid but does not prove Hibernate's
  entity mappings line up with it (e.g., column name mismatches would only surface at
  runtime).

## Feature coverage (what was built, regardless of verification status)

All items from the original spec are implemented in source:
- JWT auth with BCrypt hashing, 4 roles, role-based endpoint authorization, org-level
  isolation on every query.
- Vehicle registry (status lifecycle, odometer, document/insurance expiry tracking,
  search/filter/pagination).
- Driver profiles (license tracking, availability, trip history, performance summary).
- Trip scheduling with vehicle/driver double-booking conflict prevention and full
  lifecycle (scheduled → active → completed/cancelled), odometer update on completion.
- Maintenance scheduling/completion with automatic vehicle hold/release and upcoming-due
  alerts.
- Fuel entries with duplicate-submission flagging (30-minute window, ±1% quantity/cost)
  and fill-to-fill efficiency calculation; toll/parking/fine/wash expense tracking;
  vehicle-level cost reports.
- Kafka-based event publishing for vehicle-status/trip/maintenance changes, idempotent
  consumers (unique-constraint-backed dedup), configured dead-letter queues, `@Retry` on
  publish.
- Redis-backed caching (fleet summary, explicit invalidation) and rate limiting
  (fixed-window via `INCR`/`EXPIRE`).
- Centralized exception handling with a consistent JSON error envelope, Bean Validation,
  structured request logging with a per-request id.
- Immutable audit log for every state-changing operation.
- OpenAPI/Swagger UI, `.env.example`, multi-stage `Dockerfile`, `docker-compose.yml`
  (API + Postgres + Redis + Kafka + Zookeeper).

## Recommended next steps for the user

1. On a machine with internet access: `mvn clean package` to get a real compile and
   catch anything this review couldn't (type errors, Hibernate mapping mismatches).
2. `mvn test` to actually run the 34 tests against H2 + in-memory messaging.
3. `docker compose up --build` with a running Docker daemon to validate the full stack
   including real Kafka.
