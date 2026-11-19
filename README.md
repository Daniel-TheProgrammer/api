# liveapi

[![CI](https://github.com/Daniel-TheProgrammer/api/actions/workflows/ci.yml/badge.svg)](https://github.com/Daniel-TheProgrammer/api/actions/workflows/ci.yml)

A small Spring Boot REST API that manages users in PostgreSQL. It ships as a
Docker image containing a pre-built jar and its own Java runtime, so the only
thing needed to run it is Docker.

| Component | Version |
|-----------|---------|
| Java      | 25 (compiled in the image, JDK 25+ needed only for host builds) |
| Spring Boot | 4.1.x |
| PostgreSQL | 17 |
| Build     | Maven (wrapper included) |

## Quick start

```bash
git clone <repo-url> && cd api
cp .env.example .env          # optional: change the DB password / ports
docker compose up -d --build
curl http://localhost:8080/actuator/health
curl -u admin:change-me-too http://localhost:8080/api/v1/users
```

Compose starts PostgreSQL, waits for it to pass its healthcheck, then starts
the API. Flyway applies the schema migrations on startup.

Stop everything with `docker compose down`. Add `-v` to also drop the data
volume.

## Running on the host (development loop)

Use this when you want fast restarts or a debugger attached. The database
still runs in Docker.

```bash
docker compose up -d db
./mvnw spring-boot:run
```

The defaults in `application.properties` point at `localhost:5432` with the
same credentials Compose uses, so no extra configuration is needed. Windows
users without `JAVA_HOME` set to a JDK 25+ can run `mvnw.cmd` after exporting
`JAVA_HOME` for the session.

Build a runnable jar without starting it:

```bash
./mvnw -DskipTests clean package
java -jar target/liveapi-0.0.1-SNAPSHOT.jar
```

## Configuration

Every setting is read from the environment with a sensible local default.
Compose passes these in from `.env` (see `.env.example`).

| Variable | Default | Purpose |
|----------|---------|---------|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/liveapi` | JDBC URL. Inside Compose this becomes `jdbc:postgresql://db:5432/<POSTGRES_DB>` |
| `DATABASE_USERNAME` | `liveapi` | DB user |
| `DATABASE_PASSWORD` | `liveapi` (dev only) | DB password. **Required** under the `prod` profile |
| `DB_POOL_SIZE` | `10` | HikariCP maximum pool size |
| `JPA_DDL_AUTO` | `validate` | Hibernate schema strategy. Flyway owns the schema; `validate` makes drift fail at startup |
| `SERVER_PORT` | `8080` | Port the API listens on inside the container |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` for host development and tests, `prod` in containers (the image sets it) |
| `API_USER` | `admin` (dev only) | HTTP Basic username. **Required** under `prod` |
| `API_PASSWORD` | `admin` (dev only) | HTTP Basic password. **Required** under `prod` |
| `API_DOCS_ENABLED` | `true` in dev, `false` in prod | Serve Swagger UI and the OpenAPI spec |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `liveapi` | Compose-only: initialise the Postgres container and derive the app's DB settings |
| `POSTGRES_PORT` | `5432` | Compose-only: host port mapped to Postgres |
| `APP_PORT` | `8080` | Compose-only: host port mapped to the API |
| `APP_VERSION` | `local` | Compose-only: tag of the built image (`liveapi:<APP_VERSION>`) |

`.env` is git-ignored. Never commit real credentials.

## Profiles

| Profile | When | Behaviour |
|---------|------|-----------|
| `dev` (default) | Host development, tests | Readable logs, DEBUG for application packages, full health details, docs on, `admin`/`admin` credentials |
| `prod` | Containers (set by the image) | Structured ECS JSON logs, **no defaults** for `DATABASE_PASSWORD`, `API_USER`, `API_PASSWORD` (startup fails if missing), docs off unless `API_DOCS_ENABLED=true`, no internals in error bodies |

Profile files live next to `application.properties` as `application-dev.properties`
and `application-prod.properties`.

## Authentication

All `/api/**` routes and the metrics endpoint require HTTP Basic
authentication with the single configured client (`API_USER` / `API_PASSWORD`).
Health probes and the API docs are public. Requests are stateless: no session,
no CSRF token, send the `Authorization` header every time.

```bash
curl -u admin:admin localhost:8080/api/v1/users
```

Missing or wrong credentials return `401` with a `WWW-Authenticate: Basic`
header and a problem-details body; an authenticated client without the role
returns `403`. In Swagger UI, click **Authorize** and enter the credentials.

This is deliberately the simplest secure baseline for a single trusted client.
When there are several clients or per-user permissions, replace the in-memory
user with OAuth2 resource-server (JWT) support; the authorisation rules in
`config/SecurityConfig.java` stay the same.

## API

Base path: `/api/v1/users`. Request and response bodies are JSON.

| Method | Path | Success | Errors |
|--------|------|---------|--------|
| `GET` | `/api/v1/users?page=0&size=20&sort=name,asc` | `200` page of users | |
| `GET` | `/api/v1/users/{id}` | `200` user | `404` unknown id |
| `POST` | `/api/v1/users` | `201` created user with generated `id`, `Location` header | `400` validation failed, `409` email already in use |
| `PUT` | `/api/v1/users/{id}` | `200` updated user | `400` validation failed, `404` unknown id, `409` email already in use |
| `DELETE` | `/api/v1/users/{id}` | `204` | `404` unknown id |

The list endpoint is paginated. `page` is zero-based, `size` defaults to 20
and is capped at 100, and `sort` takes `field,asc|desc` (repeatable). The
response wraps the items:

```json
{
  "content": [ { "id": 1, "name": "Alice", "email": "alice@example.com", "createdAt": "...", "updatedAt": "..." } ],
  "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

User payload. `name` is required (max 100 chars); `email` is required, must be
well-formed, and is unique across users (case-insensitive):

```json
{ "name": "Jane Doe", "email": "jane.doe@example.com" }
```

Examples:

```bash
curl -X POST localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"name":"Jane","email":"jane@example.com"}'

curl "localhost:8080/api/v1/users?size=10&sort=name,asc"
curl -X PUT localhost:8080/api/v1/users/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Jane Doe","email":"jane.doe@example.com"}'
curl -u admin:admin -i -X DELETE localhost:8080/api/v1/users/1
```

### Operational endpoints

| Endpoint | Purpose |
|----------|---------|
| `GET /actuator/health` | Overall status; `/liveness` and `/readiness` for orchestrator probes |
| `GET /actuator/info` | Build metadata (artifact, version, build time) |
| `GET /actuator/prometheus` | Metrics scrape: JVM, HikariCP, `http_server_requests_seconds` per route and status, all tagged `application="liveapi"` |

No other actuator endpoints are exposed.

### Request correlation

Every response carries an `X-Request-Id` header. Send one yourself (letters,
digits, `.`, `_`, `-`, up to 128 chars) to propagate an id from a gateway or
client; otherwise the server generates a UUID. The id is placed in the logging
MDC, so every log line written while handling the request shows `[req:<id>]`,
and an access-log line (`method path -> status (ms)`) is written on completion.
Health probes are excluded from the access log.

### Response fields

Every user carries `createdAt` and `updatedAt` (UTC, ISO-8601), set by the
server and ignored if sent by the client.

### Error format

All errors are returned as RFC 9457 problem details
(`application/problem+json`). Validation failures add an `errors` array with
one entry per invalid field:

```json
{
  "type": "https://liveapi.example.com/problems/validation-error",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid",
  "instance": "/api/v1/users",
  "timestamp": "2026-11-19T17:50:29.889Z",
  "errors": [
    { "field": "email", "message": "must be a well-formed email address", "rejectedValue": "nope" }
  ]
}
```

The mapping lives in `common/GlobalExceptionHandler.java`. Unexpected
exceptions are logged with their stack trace and surfaced as a generic `500`
without internal details.

### Interactive docs

The OpenAPI 3.1 specification is generated from the code at runtime:

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- Raw spec (JSON): <http://localhost:8080/v3/api-docs>
- Raw spec (YAML): <http://localhost:8080/v3/api-docs.yaml>

Endpoint descriptions and response codes come from the `@Operation` and
`@ApiResponse` annotations on the controllers, so they cannot drift from the
implementation. Import the JSON URL into Postman or any OpenAPI client to get
a ready-made collection.

## Docker image

The `Dockerfile` has two stages:

1. **build** – `eclipse-temurin:25-jdk`. Resolves Maven dependencies in a
   cached layer, packages the jar, then explodes it into Spring Boot layers
   (`dependencies`, `spring-boot-loader`, `snapshot-dependencies`,
   `application`). A code-only change therefore rebuilds a layer of a few
   hundred kilobytes rather than the full ~50 MB jar.
2. **runtime** – `eclipse-temurin:25-jre-alpine`. No build tools, no source.
   Runs as the unprivileged `app` user with the `prod` profile active. `JAVA_TOOL_OPTIONS` lets the JVM size its heap
   from the container's cgroup limit and exit on `OutOfMemoryError` so the
   orchestrator can restart it. A `HEALTHCHECK` polls the readiness probe.

Build and tag manually:

```bash
docker build -t liveapi:1.0.0 .
docker run --rm -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/liveapi \
  -e DATABASE_USERNAME=liveapi -e DATABASE_PASSWORD=liveapi \
  liveapi:1.0.0
```

The Java version is an argument: `docker build --build-arg JAVA_VERSION=26 .`
(update `java.version` in `pom.xml` to match).

## Project layout

```
src/main/java/com/example/liveapi/
├── LiveapiApplication.java      # Spring Boot entry point
├── common/GlobalExceptionHandler.java  # RFC 9457 error mapping
├── common/RequestIdFilter.java  # X-Request-Id, MDC, access log
├── config/OpenApiConfig.java    # OpenAPI metadata and auth scheme
├── config/SecurityConfig.java   # HTTP Basic, stateless, public health/docs
├── config/ApiSecurityProperties.java
└── user/
    ├── User.java                # JPA entity mapped to table "users"
    ├── UserService.java         # Business operations, transaction boundaries
    ├── UserMapper.java          # Entity <-> DTO conversion
    ├── UserNotFoundException.java
    ├── dto/                     # UserRequest / UserResponse records
    ├── UserRepository.java      # Spring Data JPA repository
    └── UserController.java      # REST endpoints
src/main/resources/application.properties        # shared defaults
src/main/resources/application-{dev,prod}.properties
src/main/resources/db/migration/   # Flyway SQL migrations
src/test/java/com/example/liveapi/
├── TestcontainersConfiguration.java  # Disposable PostgreSQL for tests
└── user/                        # Unit, slice and integration tests
Dockerfile · docker-compose.yml · .env.example
```

## Database migrations

The schema is versioned with Flyway. Migrations live in
`src/main/resources/db/migration` and follow the `V<version>__<description>.sql`
naming convention. Flyway runs them on startup, and Hibernate then validates
that the JPA entities match the resulting schema, so an entity change without a
migration fails fast instead of silently altering tables.

To change the schema: add a new `V2__...sql` file, never edit an applied one.
The `flyway_schema_history` table records what has run.

## Tests

```bash
./mvnw test
```

The suite is layered so failures point at the right place:

| Test | Kind | What it covers |
|------|------|----------------|
| `UserServiceTest` | Unit (Mockito) | Business rules: uniqueness checks, not-found handling |
| `UserControllerTest` | `@WebMvcTest` slice | HTTP mapping, validation, problem-details rendering |
| `UserRepositoryTest` | `@DataJpaTest` + Testcontainers | Queries and constraints against real PostgreSQL |
| `UserApiIntegrationTest` | `@SpringBootTest` + Testcontainers | End-to-end CRUD through the full stack |
| `LiveapiApplicationTests` | `@SpringBootTest` | Context starts, Flyway migrates, Hibernate validates |

Database-backed tests start a disposable `postgres:17` container through
Testcontainers (`TestcontainersConfiguration`), so Docker must be running but
no local database or configuration is needed. Nothing in the suite touches the
Compose database.

## CI/CD

`.github/workflows/ci.yml` runs on every push and pull request to `main`:

1. **Build and test** on JDK 25 with the Maven cache. The Testcontainers-based
   tests run on the GitHub runner, which has Docker available. Surefire
   reports are uploaded as an artifact.
2. **Build and publish image** (pushes only, after tests pass). The multi-stage
   `Dockerfile` is built with BuildKit layer caching and pushed to GitHub
   Container Registry as `ghcr.io/daniel-theprogrammer/api` with tags:
   - `main` and `sha-<short-sha>` for every push to `main`, plus `latest`
   - `1.2.3` and `1.2` for a tag `v1.2.3`

To cut a release: `git tag v1.0.0 && git push origin v1.0.0`.

Dependabot (`.github/dependabot.yml`) opens weekly PRs for Maven
dependencies (grouped by Spring and test libraries), GitHub Actions and the
Docker base images.

## Troubleshooting

- **`ports are not available ... 8080`** – something on the host already
  listens on 8080. Either stop it or run `APP_PORT=8081 docker compose up -d`.
- **`release version 25 not supported`** when building on the host – your
  `JAVA_HOME` points at an older JDK. Point it at JDK 25 or newer. Docker
  builds are unaffected.
- **Password authentication failed** after changing `POSTGRES_*` values –
  the data volume was initialised with the old credentials. Run
  `docker compose down -v` to recreate it (this deletes local data).
- **Postman folders appearing in the repo** – a Postman workspace was linked to
  this directory. They are git-ignored; unlink the folder in Postman's
  workspace settings to stop them being written.

## Known limitations and next steps

- Single shared API credential. Move to OAuth2/JWT when multiple clients or
  per-user permissions are needed.
- No rate limiting or CORS configuration; add them at the gateway or in
  `SecurityConfig` when a browser client appears.
