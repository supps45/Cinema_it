# Cinema IT — Architecture Overview

A learning project built in three stages, each committed separately (see `git log`):

| Stage | Task | Result |
|-------|------|--------|
| 1 | Model, repositories, services, console, in-memory storage | in-memory storage |
| 2 | Same repository interfaces, now backed by SQLite via plain JDBC (no JPA/ORM) | JDBC + HikariCP |
| 3 | Console replaced by servlets, deployed to Tomcat (tested via Bruno/curl) | HTTP API |

The project is written in Java 17 (built with `--release 17` and run on 17.0.12).
Every unit follows TDD: a `test:` commit (failing) followed by a `feat:` commit.

## 1. Layers

Each layer depends only on the one below it. Repositories are interfaces, which is why swapping in-memory for JDBC did not touch services.

```mermaid
flowchart TD
    C[web: Servlets + JsonMapper] --> S[service: Hall / Film / Screening]
    S --> R[repository: interfaces]
    R --> J[repository.jdbc: JDBC + HikariCP]
    J --> DB[(SQLite)]
    S -.uses.-> M[mapper + dto]
    S -.uses.-> D[model]
```

## 2. Domain model

`Film` is a `sealed` hierarchy: three allowed subtypes, each with its own extra fields.

```mermaid
classDiagram
    class Hall { Long id; String name }
    class Screening { Long id; LocalDateTime startsAt; BigDecimal ticketPrice }
    class Film { <<sealed abstract>> Long id; String title; int durationMinutes; getType() }
    class FeatureFilm { String genre; int ageRating }
    class DocumentaryFilm { String topic; int releaseYear }
    class ShortFilm { BigDecimal rating }

    Film <|-- FeatureFilm
    Film <|-- DocumentaryFilm
    Film <|-- ShortFilm
    Screening "*" --> "1" Hall
    Screening "*" --> "1" Film
```

## 3. Database schema

Films use **table-per-subclass**: a common `films` table plus one table per subtype, linked by `film_id` (PK = FK, `ON DELETE CASCADE`). The `type` column tells the repository which subtype table to read.

```mermaid
erDiagram
    halls ||--o{ screenings : hosts
    films ||--o{ screenings : "shown in"
    films ||--o| feature_films : "type=FEATURE"
    films ||--o| documentary_films : "type=DOCUMENTARY"
    films ||--o| short_films : "type=SHORT"

    halls { INTEGER id PK }
    films { INTEGER id PK "type, title, duration_minutes" }
    screenings { INTEGER id PK "starts_at, ticket_price, hall_id FK, film_id FK" }
    feature_films { INTEGER film_id PK "genre, age_rating" }
    documentary_films { INTEGER film_id PK "topic, release_year" }
    short_films { INTEGER film_id PK "rating" }
```

SQLite uses `INTEGER PRIMARY KEY AUTOINCREMENT`, `CHECK` constraints (length, NUL characters, numeric ranges) and `PRAGMA foreign_keys = ON`. Schema file: `src/main/resources/db/schema.sql` (no migration framework; `SchemaInitializer` applies it idempotently on application startup).

## 4. Request flow (POST /screenings)

```mermaid
sequenceDiagram
    participant P as Bruno
    participant S as ScreeningServlet
    participant Svc as ScreeningService
    participant Repo as JdbcScreeningRepository
    participant DB as SQLite

    P->>S: POST /screenings (JSON)
    S->>Svc: create(ScreeningDto)
    Svc->>Svc: validate (startsAt, ticketPrice)
    Svc->>Repo: find hall and film by id
    Svc->>Repo: save(Screening)
    Repo->>DB: INSERT ... RETURNING id
    Svc-->>S: ScreeningDto
    S-->>P: 201 Created (JSON)
```

## 5. Error handling

Services throw domain exceptions; servlets translate them to HTTP codes.

```mermaid
flowchart LR
    V[ValidationException] --> 400[400 Bad Request]
    N[EntityNotFoundException] --> 404[404 Not Found]
    CF[ConflictException] --> 409[409 Conflict]
    OK[success] --> 2xx[200 / 201 / 204]
```

Body of an error: `{"error": "<message>"}`.

## 6. Startup and wiring

There is no DI framework. Tomcat discovers `AppInitializer` through `META-INF/services/jakarta.servlet.ServletContainerInitializer`, and it wires everything by hand. For local runs from IntelliJ IDEA, `com.cinema.CinemaApplication` starts an embedded Tomcat 10.1 and registers the same `AppInitializer`; the embedded Tomcat jars are excluded from the WAR.

```mermaid
flowchart LR
    T[Tomcat starts] --> A[AppInitializer.onStartup]
    A --> DS[DataSourceFactory: Hikari pool from DB_URL, SQLite JDBC]
    DS --> SI[SchemaInitializer: applies /db/schema.sql]
    SI --> Repos[Jdbc repositories]
    Repos --> Svcs[Services]
    Svcs --> Srv["Servlets: /halls/*, /films/*, /screenings/*"]
```

## 7. Deployment

```mermaid
flowchart LR
    subgraph docker compose
        APP[app: Tomcat 10.1 + ROOT.war :8080, Java 17.0.12] -->|JDBC| DB[(SQLite file /data/cinema.db in volume)]
    end
    U[Bruno / curl] -->|HTTP| APP
```

- `make up` — build and start the app container with a persistent SQLite volume
- `make test` — run all tests locally (integration tests use a temporary SQLite file; no Docker needed)
- `make test-docker` — run the same tests inside the Docker test stage
- `make down` — stop the container and drop the DB volume
- `make clean-db` — remove the local SQLite file (`data/cinema.db`)

## 8. HTTP API

| Resource | Endpoints |
|----------|-----------|
| `/halls` | `GET` list, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`; `PUT` body: `name` |
| `/films` | `GET` list, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`; `type` in body: `FEATURE` / `DOCUMENTARY` / `SHORT`; `PUT` cannot change `type` |
| `/screenings` | `GET` list, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`; body takes `startsAt`, `ticketPrice`, `hallId`, `filmId` |

Services also expose `getByHall` / `getByFilmType` for screenings, but no servlet route uses them yet.

## 9. Tests

| Kind | What | Tools |
|------|------|-------|
| Unit | model, mappers, services | JUnit 5, Mockito |
| Integration | JDBC repositories against a temporary SQLite file | JUnit 5, sqlite-jdbc (no Docker) |

## 10. Generic flow and where mappers fit

`X` stands for any entity (Hall, Film, Screening). Data changes shape at each boundary: JSON string → DTO → model → DB rows, and back.

```mermaid
sequenceDiagram
    participant C as Client
    participant Srv as XServlet
    participant J as JsonMapper
    participant Svc as XService
    participant M as XMapper
    participant R as XRepository (Jdbc)
    participant DB as SQLite

    C->>Srv: HTTP, JSON body (string)
    Srv->>J: fromJson(string)
    J-->>Srv: XDto
    Srv->>Svc: create(XDto)
    Svc->>M: toEntity(XDto)
    M-->>Svc: X (model)
    Svc->>R: save(X)
    R->>DB: INSERT
    R-->>Svc: X with id
    Svc->>M: toDto(X)
    M-->>Svc: XDto
    Svc-->>Srv: XDto
    Srv->>J: toJson(XDto)
    Srv-->>C: 201 + JSON
```

| Step | Where | What | Format |
|------|-------|------|--------|
| 1-2 | `XServlet` + `JsonMapper.fromJson` | Read body, parse JSON | string → **DTO** |
| 3 | `XService` | Validation, business rules | DTO |
| 4 | `XMapper.toEntity` | Build the model object | **DTO → model** |
| 5 | `JdbcXRepository.save` | SQL `INSERT`, sets `id` | model → DB rows |
| 6 | `XMapper.toDto` | Build the response object | **model → DTO** |
| 7-8 | `JsonMapper.toJson` + `XServlet.writeJson` | Serialize, set status | DTO → string |

Read flow (`GET /xs/{id}`) is the same without steps 1-4: `findById` → `XMapper.toDto` → JSON.

**Two different mappers:**
- `JsonMapper` (`web/`) converts JSON string ↔ DTO (HTTP boundary).
- `XMapper` (`mapper/`) converts DTO ↔ model (service ↔ domain boundary).

**Screening is a special case.** `ScreeningMapper` has only `toDto`: a `ScreeningDto` carries `hallId` / `filmId`, but a model needs real `Hall` / `Film` objects. So `ScreeningService.create` loads them from the repositories and calls `new Screening(...)` itself; the mapper is used only on the way out.
