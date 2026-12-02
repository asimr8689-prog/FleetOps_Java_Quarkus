# FleetOps

A fleet operations management REST API for managing vehicles, drivers, trips, maintenance,
fuel usage and operational analytics — built with **Java 21 + Quarkus**.

> **Build note:** this project was written in an offline sandbox with no access to Maven
> Central, so the Quarkus/Maven build has never actually been compiled or run here. See
> [`PROJECT_REPORT.md`](PROJECT_REPORT.md) for exactly what was and wasn't verified, and how.

## Tech stack

| Concern | Technology |
|---|---|
| Language / runtime | Java 21, Quarkus 3.17 |
| Persistence | PostgreSQL 16, Hibernate ORM with Panache |
| Migrations | Flyway |
| Messaging | Apache Kafka (SmallRye Reactive Messaging) |
| Caching | Redis (Quarkus Redis client) |
| Auth | JWT (SmallRye JWT), BCrypt password hashing |
| Testing | JUnit 5, REST Assured, H2 (test profile), SmallRye in-memory connector |
| Docs | OpenAPI / Swagger UI |
| Packaging | Docker, Docker Compose |

## Architecture

The codebase is organized by **feature package**, each following the same layering:
`*Resource` (JAX-RS endpoint) → `*Service` (business logic, `@Transactional`) →
`*Repository` (Panache data access) → `*Entity` (JPA model).

```
com.fleetops
├── config          OpenAPI info/security scheme
├── security        JWT issuance, role enforcement (@RequireRole), password hashing,
│                   Redis-backed rate limiting, CurrentUser (org/role extracted from JWT)
├── common          ApiException, centralized exception mapping, pagination, request logging
├── organization    Organization entity (the tenant boundary)
├── auth            User, RefreshToken, registration/login/refresh, user provisioning
├── vehicle         Vehicle, VehicleDocument, status lifecycle, document expiry tracking
├── driver          Driver, availability, license tracking, performance summary
├── trip            Trip lifecycle + the vehicle/driver double-booking conflict checks
├── maintenance     MaintenanceRecord scheduling/completion, vehicle hold/release
├── fuel            FuelEntry, ExpenseEntry, duplicate-entry detection, efficiency calc
├── event           Kafka producers/consumers, idempotent processing (ProcessedEventGuard)
├── cache           Redis-backed fleet-summary caching
├── notification    Alert dispatch (structured logs) + daily AlertScheduler (Quarkus Scheduler)
├── reporting       Fleet utilization, operating cost, efficiency and driver reports (+ CSV)
└── audit           Immutable audit log for every state-changing operation
```

### Multi-tenancy / organization isolation

Every table that holds business data carries an `organization_id`. The authenticated
user's organization is read **only** from the verified JWT claim (`CurrentUser.organizationId()`),
never from a client-supplied parameter, and every repository lookup filters by it
(`findByIdForOrg(id, organizationId)`), so one tenant can never read or modify another
tenant's data — covered by `VehicleResourceTest#organizationDataIsIsolatedBetweenTenants`.

### Roles

`ADMINISTRATOR`, `FLEET_MANAGER`, `DISPATCHER`, `VIEWER`. The first user to register for
an organization becomes its `ADMINISTRATOR`; only an administrator can provision further
users (`POST /api/v1/auth/users`). Endpoints declare their allowed roles with
`@RequireRole(...)`, enforced globally by `RoleAuthorizationFilter`.

### Trip conflict prevention

Scheduling a trip (`TripService.create`) checks, inside one transaction:
1. the vehicle isn't `IN_MAINTENANCE`/`INACTIVE`,
2. the driver isn't `SUSPENDED`/`OFF_DUTY`,
3. no other active trip for that **vehicle** overlaps the requested window,
4. no other active trip for that **driver** overlaps the requested window.

### Event-driven processing

Vehicle-status, trip and maintenance changes are published to Kafka topics. Consumers
claim each event's id via `ProcessedEventGuard` (a unique DB constraint) before applying
any side effect, so Kafka's at-least-once redelivery can never double-apply an effect.
Incoming channels are configured with a dead-letter-queue failure strategy for genuine
processing failures.

### Caching

Fleet-summary reads are cached in Redis with a 5-minute TTL and explicitly invalidated
on every write that could change them (vehicle status changes, trip/maintenance events).

## Running locally

```bash
cp .env.example .env
docker compose up --build
```

The API listens on `http://localhost:8080`. Swagger UI: `http://localhost:8080/q/swagger-ui`.
OpenAPI document: `http://localhost:8080/q/openapi`. Health: `http://localhost:8080/q/health`.

Seed data (see `V2__seed_data.sql`) provisions two organizations with users in every role;
every seeded user's password is `Password123!`.

### Running without Docker

You need a local PostgreSQL 16, Redis 7 and Kafka broker, then:

```bash
export $(cat .env.example | xargs)
mvn quarkus:dev
```

### Tests

```bash
mvn test
```

Tests run against H2 (in PostgreSQL compatibility mode) and the SmallRye in-memory
messaging connector, so they need no external services — see `%test` properties in
`application.properties`.

## API overview

All endpoints are under `/api/v1`, require `Authorization: Bearer <token>` except
`/auth/register`, `/auth/login` and `/auth/refresh`, and return JSON.

| Area | Endpoints |
|---|---|
| Auth | `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `POST /auth/users` |
| Vehicles | `POST /vehicles`, `GET /vehicles`, `GET /vehicles/{id}`, `PATCH /vehicles/{id}/status`, `POST /vehicles/{id}/documents` |
| Drivers | `POST /drivers`, `GET /drivers`, `GET /drivers/{id}`, `PATCH /drivers/{id}/availability`, `GET /drivers/{id}/trips`, `GET /drivers/{id}/performance` |
| Trips | `POST /trips`, `GET /trips`, `GET /trips/{id}`, `POST /trips/{id}/start`, `POST /trips/{id}/complete`, `POST /trips/{id}/cancel` |
| Maintenance | `POST /maintenance`, `GET /maintenance`, `GET /maintenance/{id}`, `POST /maintenance/{id}/complete` |
| Fuel & expenses | `POST /fuel/entries`, `GET /fuel/entries`, `POST /fuel/expenses`, `GET /fuel/vehicles/{id}/report` |
| Reporting | `GET /reports/fleet-utilization`, `GET /reports/vehicle-operating-costs[/csv]`, `GET /reports/fuel-efficiency`, `GET /reports/driver-activity`, `GET /reports/vehicles/csv` |

Full request/response schemas are in Swagger UI once the app is running.

## Security notes for production use

* `privateKey.pem` / `publicKey.pem` committed under `src/main/resources` are **demo keys**
  generated for this portfolio build. Replace them (and point `mp.jwt.verify.publickey.location`
  / `smallrye.jwt.sign.key.location` at a securely-provisioned keypair) before any real deployment.
* `CORS_ORIGINS` defaults to `*` for local development; restrict it in production.
