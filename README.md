# Cinema IT

Учебный проект: система управления кинотеатром (залы, фильмы, сеансы),
реализованная в три стадии (in-memory → JDBC → сервлеты). Подробности
архитектуры — в [`docs/architecture.md`](docs/architecture.md)
([RU](docs/architecture.ru.md)), запуск сервера и разбор проблем —
в [`docs/deploy.md`](docs/deploy.md), как пользоваться API —
в [`docs/usage.md`](docs/usage.md), настройка Bruno —
в [`docs/bruno.md`](docs/bruno.md).

Java 17 (сборка и запуск на 17.0.12), БД — встроенная SQLite (внешний сервер
БД не нужен).

## Быстрый запуск

Только IntelliJ IDEA (без Docker, PostgreSQL и отдельного Tomcat): откройте
`src/main/java/com/cinema/CinemaApplication.java` и запустите `main` — встроенный
Tomcat поднимется на `http://localhost:8080`, SQLite-файл `cinema.db` и таблицы
создадутся сами. Нужен только JDK 17.0.12 и синхронизированный Maven-проект.
Подробная инструкция по IDEA — в [`docs/deploy.md`](docs/deploy.md#вариант-0-только-intellij-idea-без-docker-и-без-установки-tomcat).

Docker (SQLite-файл лежит в volume, схема создаётся при старте приложения):

```
make up       # http://localhost:8080/halls
make logs
make down
```

Без Docker и без IDEA (Java 17.0.12 + Maven + Tomcat 10.1) — пошаговый гайд с
командами, systemd и таблицей частых ошибок: [`docs/deploy.md`](docs/deploy.md).

Основные команды Make:

```
make help          # список всех целей
make check-java    # проверить Java 17
make test          # все тесты локально (SQLite, Docker не нужен)
make test-docker   # все тесты внутри Docker
make build-local   # собрать target/cinema-it.war
make run-local TOMCAT_HOME=/opt/tomcat
make clean-db      # удалить локальную БД data/cinema.db
```

Схема БД: `src/main/resources/db/schema.sql`, применяется автоматически при
старте приложения (`SchemaInitializer`); фреймворка миграций нет. Локальный файл
БД по умолчанию — `cinema.db` (Make запускает с `data/cinema.db`).

## HTTP API (стадия 3)

Консоль удалена — вся работа через HTTP API (Bruno/curl), фронтенда нет.

```
curl -X POST localhost:8080/halls -d '{"name":"Main Hall"}'
curl localhost:8080/halls
curl -X POST localhost:8080/films -d '{"type":"FEATURE","title":"Dune","durationMinutes":155,"genre":"Sci-Fi","ageRating":16}'
curl -X POST localhost:8080/screenings -d '{"startsAt":"2030-01-15T19:00:00","ticketPrice":12.50,"hallId":1,"filmId":1}'
curl localhost:8080/screenings/1
curl -X DELETE localhost:8080/screenings/1
```
