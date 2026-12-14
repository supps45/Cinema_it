# Как пользоваться Cinema IT

Краткий справочник по использованию проекта: что умеет приложение, как его
запустить и как дергать HTTP API. Запуск и разбор проблем — в
[`deploy.md`](deploy.md), настройка Bruno — в [`bruno.md`](bruno.md).

## Что это

HTTP-сервис управления кинотеатром на Java 17.0.12:

- **Залы** (`/halls`) — создание, просмотр, переименование, удаление.
- **Фильмы** (`/films`) — три типа: художественный (`FEATURE`), документальный
  (`DOCUMENTARY`), короткометражка (`SHORT`); у каждого типа свои поля.
- **Сеансы** (`/screenings`) — привязка фильма к залу на будущее время с ценой
  билета.
- **SQLite** — встроенная БД, хранится в одном файле; схема и таблицы создаются
  автоматически при старте приложения.
- **Bruno** — готовая коллекция запросов в папке `bruno/` (см. [`bruno.md`](bruno.md)).

## Как запустить

### Вариант 1: IntelliJ IDEA (проще всего)

1. Открыть папку проекта в IDEA, дождаться импорта Maven.
2. Поставить Project SDK **Java 17.0.12**, Language level 17; Maven Runner JRE —
   тоже 17.0.12.
3. Открыть `src/main/java/com/cinema/CinemaApplication.java` и запустить `main`.

Сервер поднимется на `http://localhost:8080`. Файл БД `cinema.db` появится в
корне проекта (при первом старте будет пустая схема без данных).

### Вариант 2: Docker

```bash
make up       # собрать и запустить
make logs     # логи
make down     # остановить и удалить volume с БД
```

БД лежит в Docker-volume `cinema-data` (внутри контейнера — `/data/cinema.db`).

### Вариант 3: без Docker, Java 17.0.12 + Tomcat 10.1

```bash
make test         # 36 тестов локально, Docker не нужен
make build-local  # собрать target/cinema-it.war
make run-local TOMCAT_HOME=/opt/tomcat
```

Локальная БД при этом — `data/cinema.db` в корне проекта.

Во всех вариантах проверка одна и та же:

```bash
curl -s http://localhost:8080/halls
# []
```

## Куда пишется SQLite и как её сбросить

| Запуск | Файл БД |
|--------|---------|
| IDEA (`CinemaApplication`) | `cinema.db` в рабочей директории (обычно корень проекта) |
| `make run-local` | `data/cinema.db` (можно переопределить `DB_FILE=/путь/cinema.db`) |
| Docker | `/data/cinema.db` в volume `cinema-data` |
| Свой запуск | переменная окружения `DB_URL=jdbc:sqlite:/путь/cinema.db` |

Схема применяется при каждом старте (`SchemaInitializer`), миграций нет. Чтобы
начать с чистой БД:

- IDEA: остановить приложение и удалить `cinema.db` в корне проекта;
- `make run-local`: `make clean-db` (остановив приложение);
- Docker: `make down && make up` (`make down` удаляет volume).

## Переменные окружения

| Переменная | По умолчанию | Зачем |
|------------|--------------|-------|
| `DB_URL` | `jdbc:sqlite:cinema.db` | путь к файлу SQLite; в IDEA можно задать в Run Configuration → Environment variables |
| `PORT` | `8080` | порт встроенного Tomcat в `CinemaApplication` (только запуск из IDEA/main) |

Пример для IDEA: `PORT=8081`, `DB_URL=jdbc:sqlite:/tmp/cinema.db`.

## HTTP API

Базовый адрес: `http://localhost:8080`. Тело запросов и ответов — JSON
(`Content-Type: application/json`). Ошибки приходят в виде
`{"error": "текст ошибки"}`.

Коды ответов:

- `200 OK` — чтение/обновление;
- `201 Created` — создание;
- `204 No Content` — удаление;
- `400 Bad Request` — невалидные поля/JSON;
- `404 Not Found` — сущность или ссылка не найдена;
- `409 Conflict` — нельзя удалить зал/фильм, пока на него ссылается сеанс.

### Залы `/halls`

Поля: `id`, `name` (не пустое, до 200 символов).

| Метод | Путь | Тело | Ответ |
|-------|------|------|-------|
| `GET` | `/halls` | — | массив залов |
| `GET` | `/halls/{id}` | — | зал или 404 |
| `POST` | `/halls` | `{"name":"Main Hall"}` | 201 + созданный зал |
| `PUT` | `/halls/{id}` | `{"name":"Grand Hall"}` | 200 + обновлённый зал |
| `DELETE` | `/halls/{id}` | — | 204 или 409, если есть сеансы |

Примеры:

```bash
curl -s -X POST http://localhost:8080/halls \
  -H 'Content-Type: application/json' \
  -d '{"name":"Main Hall"}'

curl -s http://localhost:8080/halls
curl -s http://localhost:8080/halls/1

curl -s -X PUT http://localhost:8080/halls/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Grand Hall"}'

curl -s -X DELETE http://localhost:8080/halls/1
```

### Фильмы `/films`

Общие поля: `id`, `type`, `title` (не пустое, до 200 символов),
`durationMinutes` (целое > 0). Дополнительные поля зависят от `type`:

| `type` | Обязательные доп. поля |
|--------|------------------------|
| `FEATURE` | `genre` (строка), `ageRating` (целое) |
| `DOCUMENTARY` | `topic` (строка), `releaseYear` (целое) |
| `SHORT` | `rating` (число ≥ 0, до 999.99) |

`PUT /films/{id}` не позволяет менять `type` (вернёт 400). Удалить фильм,
на который есть сеанс, нельзя (409).

| Метод | Путь | Ответ |
|-------|------|-------|
| `GET` | `/films` | массив всех фильмов |
| `GET` | `/films/{id}` | фильм или 404 |
| `POST` | `/films` | 201 + фильм |
| `PUT` | `/films/{id}` | 200 + фильм |
| `DELETE` | `/films/{id}` | 204 или 409 |

Примеры:

```bash
curl -s -X POST http://localhost:8080/films \
  -H 'Content-Type: application/json' \
  -d '{"type":"FEATURE","title":"Dune","durationMinutes":155,"genre":"Sci-Fi","ageRating":16}'

curl -s -X POST http://localhost:8080/films \
  -H 'Content-Type: application/json' \
  -d '{"type":"DOCUMENTARY","title":"Deep Sea","durationMinutes":90,"topic":"Ocean","releaseYear":2024}'

curl -s -X POST http://localhost:8080/films \
  -H 'Content-Type: application/json' \
  -d '{"type":"SHORT","title":"Last Light","durationMinutes":15,"rating":7.50}'

curl -s http://localhost:8080/films/1

curl -s -X PUT http://localhost:8080/films/1 \
  -H 'Content-Type: application/json' \
  -d '{"type":"FEATURE","title":"Dune: Part Two","durationMinutes":166,"genre":"Sci-Fi","ageRating":16}'

curl -s -X DELETE http://localhost:8080/films/1
```

### Сеансы `/screenings`

Обязательные поля для создания/обновления:

- `startsAt` — дата-время в будущем, формат `2030-01-15T19:00:00`;
- `ticketPrice` — число ≥ 0 (`12.50`);
- `hallId` — id существующего зала;
- `filmId` — id существующего фильма.

В ответе к сущности добавлены денормализованные поля зала и фильма:
`hallName`, `filmType`, `filmTitle`, `durationMinutes`, `genre`, `ageRating`,
`topic`, `releaseYear`, `rating`. `LocalDateTime` в ответе Jackson может отдавать
массивом (`[2030,1,15,19,0]`) — это нормально; в запросах всегда указывайте
строку ISO.

| Метод | Путь | Ответ |
|-------|------|-------|
| `GET` | `/screenings` | массив сеансов |
| `GET` | `/screenings/{id}` | сеанс или 404 |
| `POST` | `/screenings` | 201 + сеанс (400 если дата в прошлом, 404 если нет зала/фильма) |
| `PUT` | `/screenings/{id}` | 200 + сеанс |
| `DELETE` | `/screenings/{id}` | 204 или 404 |

Пример:

```bash
# сначала нужны зал id=1 и фильм id=1
curl -s -X POST http://localhost:8080/screenings \
  -H 'Content-Type: application/json' \
  -d '{"startsAt":"2030-01-15T19:00:00","ticketPrice":12.50,"hallId":1,"filmId":1}'

curl -s http://localhost:8080/screenings
curl -s http://localhost:8080/screenings/1

curl -s -X DELETE http://localhost:8080/screenings/1
```

## Тесты и сборка

```bash
make test        # все 36 тестов, локально, SQLite, Docker не нужен
make test-unit   # только юнит-тесты (19)
make build-local # target/cinema-it.war
make clean-db    # удалить data/cinema.db (локальный запуск через Make)
```

В IDEA всё то же доступно из окна Maven: `Lifecycle → test`, `Lifecycle → package`.

## Структура проекта

- `src/main/java/com/cinema/model` — доменные модели (`Hall`, `Film` и его
  `sealed`-подтипы, `Screening`);
- `dto`, `mapper` — преобразование JSON ↔ DTO ↔ модель;
- `repository` + `repository/jdbc` — интерфейсы и JDBC-реализации на SQLite,
  `DataSourceFactory` (HikariCP), `SchemaInitializer`, `SqlErrors`;
- `service` — валидация и бизнес-правила;
- `web` — сервлеты `/halls`, `/films`, `/screenings`, `JsonMapper`,
  `AppInitializer`;
- `CinemaApplication` — запуск встроенного Tomcat из IDEA;
- `bruno/` — Bruno-коллекция;
- `docs/` — архитектура, деплой, эта инструкция и гайд по Bruno.
