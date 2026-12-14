# Как настроить Bruno и потыкать ручки

В репозитории уже лежит готовая Bruno-коллекция в папке `bruno/`. Настраивать
запросы с нуля не нужно — достаточно открыть её в Bruno, выбрать окружение и
запустить приложение.

## 1. Что установить и открыть

1. Установите [Bruno](https://www.usebruno.com/downloads) (macOS: `brew install --cask bruno`).
2. Запустите приложение Cinema IT любым способом из [`deploy.md`](deploy.md):
   - IDEA: запустить `com.cinema.CinemaApplication.main()`;
   - Docker: `make up`;
   - локально: `make run-local TOMCAT_HOME=...`.
3. Проверьте, что сервер отвечает:
   ```bash
   curl -s http://localhost:8080/halls
   # []
   ```
4. В Bruno: `Open Collection` (или `File → Open Collection`) → выбрать **папку
   `bruno`** внутри проекта (не корень репозитория). В ней должен быть
   `bruno.json`, папки `Halls`, `Films`, `Screenings`, `Cleanup` и
   `environments`.

Вверху справа в Bruno выберите окружение **`local`** (или `Cinema IT java` — они
одинаковые, `baseUrl: http://localhost:8080`). Если сервер запущен на другом
порту (например, `PORT=8081` в IDEA), нажмите на название окружения → откройте
редактор окружения и поменяйте `baseUrl` на `http://localhost:8081`, либо
создайте своё окружение с этим значением.

## 2. Как устроена коллекция

Переменные, которые Bruno сохраняет автоматически после успешных `POST`:

| Переменная | Где задаётся | Значение |
|------------|--------------|----------|
| `baseUrl` | окружение | `http://localhost:8080` |
| `hallId` | `Halls/01-create.bru` → `script:post-response` | id созданного зала |
| `filmId` | `Films/01-create-feature.bru` → `script:post-response` | id созданного фильма |
| `screeningId` | `Screenings/01-create.bru` → `script:post-response` | id созданного сеанса |

Скрипты используют Bruno API: `bru.setVar("hallId", res.body.id);` — после
ответа переменная доступна следующим запросам в текущей сессии Bruno. Значения
можно посмотреть/поправить во вкладке окружения (`Environments` → `local`).

Папки идут по порядку `seq`:

1. **Halls** — `01-create` (создаёт и запоминает `hallId`), `02-list`,
   `03-get`, `04-update`.
2. **Films** — `01-create-feature` (создаёт и запоминает `filmId`),
   `02-create-documentary`, `03-create-short`, `04-list`, `05-get`,
   `06-update-feature`.
3. **Screenings** — `01-create` (использует `hallId` и `filmId`, запоминает
   `screeningId`), `02-list`, `03-get`, `04-update`, `05-delete`,
   `06-get-not-found` (демо 404), `07-create-invalid` (демо 400 — дата в прошлом).
4. **Cleanup** — `01-delete-hall`, `02-delete-film`. Запускайте в конце, когда
   сеансы уже удалены (или их не создавали), иначе сервер вернёт 409, потому что
   на зал/фильм ссылается сеанс.

## 3. Как потыкать: рекомендуемый порядок

### Через запуск папок

В боковой панели Bruno у каждой папки есть кнопка `Run` (▶):

1. Запустить **Halls** целиком (создаст `hallId`, прогонит list/get/update).
2. Запустить **Films** целиком (создаст `filmId`, прогонит все три типа,
   list/get/update).
3. Запустить **Screenings** целиком (создаст, посмотрит, обновит и удалит
   сеанс; в конце покажет демо 404 и 400).
4. При желании запустить **Cleanup**, чтобы удалить зал и фильм.

Если после этого снова запустить тот же набор, `hallId`/`filmId` создадутся
заново — можно повторять сколько угодно.

### По одному запросу

Можно открывать запросы по одному:

1. `Halls → 01-create` → Send (запомнит `hallId`).
2. `Films → 01-create-feature` → Send (запомнит `filmId`).
3. `Halls → 02-list`, `Films → 04-list` — посмотреть списки.
4. `Screenings → 01-create` → Send (использует сохранённые `hallId`/`filmId`).
5. `Screenings → 03-get`, `04-update`, `05-delete` — проверить остальные ручки.
6. `Screenings → 06-get-not-found` (404) и `07-create-invalid` (400).
7. `Cleanup → 01-delete-hall`, `02-delete-film` — убрать тестовые данные
   (сначала удалите сеанс, иначе будет 409).

> Если запустить `Screenings → 01-create` без `hallId`/`filmId`, Bruno подставит
> незаполненный `{{hallId}}` и получится невалидный JSON или 404. Сначала
> выполните создающие запросы (или вручную впишите существующие id в окружение).

## 4. Что можно тыкать и что ожидать

| Запрос | Метод и URL | Ожидаемый ответ |
|--------|-------------|-----------------|
| `Halls/01-create` | `POST /halls` `{"name":"Main Hall"}` | `201`, в ответе `id` |
| `Halls/02-list` | `GET /halls` | `200`, массив |
| `Halls/03-get` | `GET /halls/{{hallId}}` | `200` |
| `Halls/04-update` | `PUT /halls/{{hallId}}` `{"name":"Grand Hall"}` | `200` |
| `Films/01-create-feature` | `POST /films` `type=FEATURE` | `201`, `id` → `filmId` |
| `Films/02-create-documentary` | `POST /films` `type=DOCUMENTARY` | `201` |
| `Films/03-create-short` | `POST /films` `type=SHORT` | `201` |
| `Films/04-list` | `GET /films` | `200`, массив |
| `Films/05-get` | `GET /films/{{filmId}}` | `200` |
| `Films/06-update-feature` | `PUT /films/{{filmId}}` | `200` (тип менять нельзя — 400) |
| `Screenings/01-create` | `POST /screenings` | `201`, `id` → `screeningId` |
| `Screenings/02-list` | `GET /screenings` | `200`, массив |
| `Screenings/03-get` | `GET /screenings/{{screeningId}}` | `200` |
| `Screenings/04-update` | `PUT /screenings/{{screeningId}}` | `200` |
| `Screenings/05-delete` | `DELETE /screenings/{{screeningId}}` | `204` |
| `Screenings/06-get-not-found` | `GET /screenings/999999` | `404` `{"error":"..."}` |
| `Screenings/07-create-invalid` | `POST /screenings` с датой в прошлом | `400` |
| `Cleanup/01-delete-hall` | `DELETE /halls/{{hallId}}` | `204` (или `409`, если есть сеанс) |
| `Cleanup/02-delete-film` | `DELETE /films/{{filmId}}` | `204` (или `409`, если есть сеанс) |

Полезные правила валидации, чтобы не удивляться 400:

- `startsAt` у сеанса должен быть **в будущем** (в коллекции стоит 2030 год —
  если наступит 2030, поменяйте дату в теле запроса).
- `ticketPrice` ≥ 0, `durationMinutes` > 0.
- `FEATURE` требует `genre` и `ageRating`; `DOCUMENTARY` — `topic` и
  `releaseYear`; `SHORT` — `rating` ≥ 0.
- У `PUT /films/{id}` поле `type` должно совпадать с исходным типом фильма.
- Удалить зал или фильм с сеансом нельзя: вернётся `409 Conflict`. Сначала
  удалите сеанс (`Screenings/05-delete`).

## 5. Свои запросы в Bruno

- **Новый запрос:** правый клик по папке → `Create Request` → `GET`/`POST` и
  URL `{{baseUrl}}/halls` (или `/films`, `/screenings`).
- **Тело:** вкладка `Body` → `JSON`, например:
  ```json
  {"name": "VIP Hall"}
  ```
- **Переменные:** в `Environments` можно добавить свои, например
  `baseUrl` для другого порта или `filmId` вручную.
- **Автосохранение id:** вкладка `Script → Post Response`:
  ```js
  bru.setVar("hallId", res.body.id);
  ```
- **Запуск из терминала (опционально):** если установлен Bruno CLI:
  ```bash
  bru run bruno --env local
  ```
  Но поскольку папки `Halls` → `Films` → `Screenings` → `Cleanup` зависят по
  порядку, надёжнее запускать папки по очереди в GUI или указать порядок
  запросов вручную.

## 6. Если что-то не работает в Bruno

| Симптом | Решение |
|---------|---------|
| `ECONNREFUSED` / `Could not connect` | Приложение не запущено или другой порт. Проверьте `curl http://localhost:8080/halls` и `baseUrl` в окружении. |
| Папки не видны после `Open Collection` | Открыта не та папка. Нужно выбрать `Cinema_it/bruno`, где лежит `bruno.json`, а не корень проекта. |
| `404` на `/halls` | Неверный `baseUrl` (например, указан контекст `/cinema-it`) или Tomcat задеплоил WAR не как `ROOT.war`. В IDEA/Docker путь всегда `/halls`. |
| `400 Malformed JSON body` / в теле пусто на месте id | Не выполнены создающие запросы, и переменные `hallId`/`filmId` не заданы. Запустите `Halls/01-create` и `Films/01-create-feature` или впишите id в окружение вручную. |
| `bru is not defined` в скрипте | Старая версия Bruno или запрос запущен вне контекста Bruno-коллекции. Обновите Bruno и откройте коллекцию через `Open Collection`. |
| `409` при удалении зала/фильма | Есть сеанс, ссылающийся на них. Сначала выполните `Screenings/05-delete` (или удалите сеанс своим запросом). |
| `400` у `Screenings/01-create` | Скорее всего, дата `startsAt` уже в прошлом или тип фильма неверный. Поставьте дату в будущем. |
| `500` на запросах | Посмотрите логи приложения: в IDEA — консоль Run, в Docker — `make logs`. Часто это права/путь к `cinema.db` (см. `docs/deploy.md`). |
| Не сохраняются переменные между запросами | Проверьте, что выбрано окружение (`local`), и что предыдущий `POST` вернул `201`, а не ошибку. |
| Браузер не может сделать запрос из-за CORS | Bruno — десктопный клиент, CORS не проверяет. Для браузерного фронтенда нужны CORS-заголовки на сервере, их в этом учебном API нет. |
