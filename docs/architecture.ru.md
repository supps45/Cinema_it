# Cinema IT — обзор архитектуры

Учебный проект в три стадии, каждая закоммичена отдельно (см. `git log`):

| Стадия | Задание | Результат |
|--------|---------|-----------|
| 1 | Модель, репозитории, сервисы, консоль, хранение в памяти | хранение в памяти |
| 2 | Те же интерфейсы репозиториев, но реализация в SQLite через чистый JDBC (без JPA/ORM) | JDBC + HikariCP |
| 3 | Консоль заменена сервлетами, деплой в Tomcat (проверка через Bruno/curl) | HTTP API |

Проект написан на Java 17 (сборка с `--release 17`, запуск на 17.0.12).
Каждый юнит сделан по TDD: коммит `test:` (красный) → коммит `feat:`.

## 1. Слои

Каждый слой зависит только от нижележащего. Репозитории — интерфейсы, поэтому замена in-memory на JDBC не затронула сервисы.

```mermaid
flowchart TD
    C[web: сервлеты + JsonMapper] --> S[service: Hall / Film / Screening]
    S --> R[repository: интерфейсы]
    R --> J[repository.jdbc: JDBC + HikariCP]
    J --> DB[(SQLite)]
    S -.использует.-> M[mapper + dto]
    S -.использует.-> D[model]
```

## 2. Модель предметной области

`Film` — `sealed`-иерархия: три разрешённых подтипа, у каждого свои поля.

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

## 3. Схема БД

Фильмы хранятся по схеме **table-per-subclass**: общая таблица `films` и по одной таблице на подтип, связанные через `film_id` (PK = FK, `ON DELETE CASCADE`). Колонка `type` подсказывает репозиторию, из какой таблицы подтипа читать.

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

В SQLite используются `INTEGER PRIMARY KEY AUTOINCREMENT`, `CHECK`-ограничения (длина, NUL-символы, диапазоны чисел) и `PRAGMA foreign_keys = ON`. Файл схемы: `src/main/resources/db/schema.sql` (фреймворка миграций нет; `SchemaInitializer` идемпотентно применяет её при старте приложения).

## 4. Поток запроса (POST /screenings)

```mermaid
sequenceDiagram
    participant P as Bruno
    participant S as ScreeningServlet
    participant Svc as ScreeningService
    participant Repo as JdbcScreeningRepository
    participant DB as SQLite

    P->>S: POST /screenings (JSON)
    S->>Svc: create(ScreeningDto)
    Svc->>Svc: валидация (startsAt, ticketPrice)
    Svc->>Repo: найти зал и фильм по id
    Svc->>Repo: save(Screening)
    Repo->>DB: INSERT ... RETURNING id
    Svc-->>S: ScreeningDto
    S-->>P: 201 Created (JSON)
```

## 5. Обработка ошибок

Сервисы бросают доменные исключения, сервлеты переводят их в HTTP-коды.

```mermaid
flowchart LR
    V[ValidationException] --> 400[400 Bad Request]
    N[EntityNotFoundException] --> 404[404 Not Found]
    CF[ConflictException] --> 409[409 Conflict]
    OK[успех] --> 2xx[200 / 201 / 204]
```

Тело ошибки: `{"error": "<сообщение>"}`.

## 6. Запуск и сборка зависимостей

DI-фреймворка нет. Tomcat находит `AppInitializer` через `META-INF/services/jakarta.servlet.ServletContainerInitializer`, и тот вручную собирает всё приложение. Для локального запуска из IntelliJ IDEA `com.cinema.CinemaApplication` поднимает встроенный Tomcat 10.1 и регистрирует тот же `AppInitializer`; jar-файлы встроенного Tomcat исключены из WAR.

```mermaid
flowchart LR
    T[Старт Tomcat] --> A[AppInitializer.onStartup]
    A --> DS[DataSourceFactory: пул Hikari из DB_URL, SQLite JDBC]
    DS --> SI[SchemaInitializer: применяет /db/schema.sql]
    SI --> Repos[Jdbc-репозитории]
    Repos --> Svcs[Сервисы]
    Svcs --> Srv["Сервлеты: /halls/*, /films/*, /screenings/*"]
```

## 7. Деплой

```mermaid
flowchart LR
    subgraph docker compose
        APP[app: Tomcat 10.1 + ROOT.war :8080, Java 17.0.12] -->|JDBC| DB[(SQLite-файл /data/cinema.db в volume)]
    end
    U[Bruno / curl] -->|HTTP| APP
```

- `make up` — собрать и поднять контейнер приложения с постоянным volume для SQLite
- `make test` — прогнать все тесты локально (интеграционные используют временный SQLite-файл, Docker не нужен)
- `make test-docker` — те же тесты внутри Docker test-стадии
- `make down` — остановить контейнер и удалить volume с БД
- `make clean-db` — удалить локальный SQLite-файл (`data/cinema.db`)

## 8. HTTP API

| Ресурс | Эндпоинты |
|--------|-----------|
| `/halls` | `GET` список, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`; тело `PUT`: `name` |
| `/films` | `GET` список, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`; `type` в теле: `FEATURE` / `DOCUMENTARY` / `SHORT`; `PUT` не может менять `type` |
| `/screenings` | `GET` список, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`; в теле `startsAt`, `ticketPrice`, `hallId`, `filmId` |

Сервис сеансов также умеет `getByHall` / `getByFilmType`, но ни один маршрут сервлета их пока не использует.

## 9. Тесты

| Вид | Что проверяет | Инструменты |
|-----|---------------|-------------|
| Unit | модель, мапперы, сервисы | JUnit 5, Mockito |
| Интеграционные | JDBC-репозитории на временном SQLite-файле | JUnit 5, sqlite-jdbc (без Docker) |

## 10. Общий flow и роль мапперов

`X` — любая сущность (Hall, Film, Screening). На каждой границе данные меняют форму: строка JSON → DTO → модель → строки БД, и обратно.

```mermaid
sequenceDiagram
    participant C as Клиент
    participant Srv as XServlet
    participant J as JsonMapper
    participant Svc as XService
    participant M as XMapper
    participant R as XRepository (Jdbc)
    participant DB as SQLite

    C->>Srv: HTTP, тело JSON (строка)
    Srv->>J: fromJson(строка)
    J-->>Srv: XDto
    Srv->>Svc: create(XDto)
    Svc->>M: toEntity(XDto)
    M-->>Svc: X (model)
    Svc->>R: save(X)
    R->>DB: INSERT
    R-->>Svc: X с id
    Svc->>M: toDto(X)
    M-->>Svc: XDto
    Svc-->>Srv: XDto
    Srv->>J: toJson(XDto)
    Srv-->>C: 201 + JSON
```

| Шаг | Где | Что происходит | Формат |
|-----|-----|----------------|--------|
| 1-2 | `XServlet` + `JsonMapper.fromJson` | Читает тело, разбирает JSON | строка → **DTO** |
| 3 | `XService` | Валидация, бизнес-правила | DTO |
| 4 | `XMapper.toEntity` | Собирает объект модели | **DTO → model** |
| 5 | `JdbcXRepository.save` | SQL `INSERT`, проставляет `id` | model → строки БД |
| 6 | `XMapper.toDto` | Собирает объект для ответа | **model → DTO** |
| 7-8 | `JsonMapper.toJson` + `XServlet.writeJson` | Сериализация, статус | DTO → строка |

Чтение (`GET /xs/{id}`) — то же самое без шагов 1-4: `findById` → `XMapper.toDto` → JSON.

**Два разных маппера:**
- `JsonMapper` (`web/`) переводит строку JSON ↔ DTO (граница HTTP).
- `XMapper` (`mapper/`) переводит DTO ↔ модель (граница сервис ↔ домен).

**Screening — особый случай.** У `ScreeningMapper` есть только `toDto`: в `ScreeningDto` лежат `hallId` / `filmId`, а модели нужны реальные `Hall` / `Film`. Поэтому `ScreeningService.create` сам достаёт их из репозиториев и вызывает `new Screening(...)`; маппер нужен только на выходе.
