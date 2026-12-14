# Как поднять сервер Cinema IT

Три надёжных пути: **IntelliJ IDEA** (ничего кроме IDE и JDK), **Docker** и
**без Docker** (Java 17.0.12 + Maven + Tomcat 10.1). Внешний сервер БД не нужен:
используется встроенная **SQLite**, а схема создаётся автоматически при старте
приложения (`SchemaInitializer`). Как дергать ручки и настраивать Bruno — в
[`usage.md`](usage.md) и [`bruno.md`](bruno.md).

Все пути поднимают приложение на `http://localhost:8080`.

Команды ниже — из корня репозитория, для Linux/macOS. На Windows используйте
IDE, WSL2 или Git Bash (рецептам Make нужен POSIX shell).

## Что понадобится

| Компонент | Версия | Где взять |
|-----------|--------|----------|
| Java | **17.0.12** | Adoptium Temurin / SDKMAN / скачать в IDEA |
| IntelliJ IDEA | Community или Ultimate | для запуска из IDE |
| Maven | 3.9+ | Apache Maven или встроенный Maven IDEA |
| Tomcat | **10.1.x** (не 9 и не 11) | Apache Tomcat или встроенный в приложение для IDEA |
| Make | любая GNU Make | `apt` / Xcode CLT |
| Docker | 20+ с `docker compose` | нужен только для Docker-варианта |

> Tomcat 9 использует `javax.servlet` и не подойдёт: проект на `jakarta.servlet`
> 6.0, ему нужен Tomcat 10.1+. PostgreSQL/MySQL ставить не нужно — драйвер SQLite
> уже внутри WAR (`org.xerial:sqlite-jdbc`).

---

## Вариант 0. Только IntelliJ IDEA (без Docker и без установки Tomcat)

Проект умеет запускаться как обычное Java-приложение: `com.cinema.CinemaApplication`
поднимает встроенный Tomcat 10.1 (`tomcat-embed-core`) и регистрирует те же
сервлеты через `AppInitializer`. Ни Docker, ни отдельный Tomcat, ни PostgreSQL не
нужны. Встроенный Tomcat исключается из WAR при сборке, поэтому на сервер потом
можно деплоить обычный `target/cinema-it.war`.

Что нужно сделать:

1. **Установить JDK 17.0.12**.
   - Можно в самой IDEA: `File → Project Structure → Project → SDK → Add SDK →
     Download JDK` — выберите версию 17, vendor Eclipse Temurin. Если IDEA
     предлагает другой patch, скачайте архив Temurin **17.0.12+7** с
     https://adoptium.net/temurin/releases/?version=17.0.12 и добавьте через
     `Add SDK → JDK → путь к скачанному JDK`.
   - Проверьте: в `Project Structure` должен быть именно `17.0.12` и
     `Language level: 17`.
2. **Открыть проект**: `File → Open` → папка `Cinema_it`.
   IDEA сама подхватит `pom.xml` как Maven-проект. Если нет — правый клик по
   `pom.xml → Add as Maven Project`, затем в окне Maven нажмите
   `Reload All Maven Projects`. Отдельный Maven ставить не нужно — используйте
   `Settings → Build Tools → Maven → Maven home: Bundled`.
3. **Проверить Maven Runner**: `Settings → Build Tools → Maven → Runner → JRE` =
   Project SDK (17.0.12). Это важно, чтобы Maven не запускался на другой Java.
4. **Запустить**: откройте
   `src/main/java/com/cinema/CinemaApplication.java` и нажмите зелёный треугольник
   рядом с `public static void main`. Или правый клик по файлу →
   `Run 'CinemaApplication.main()'`.
   В логе появится:
   `Cinema IT запущен: http://localhost:8080/halls`.
   Рабочую директорию оставьте корнем проекта (`$PROJECT_DIR$`) — там появится
   файл SQLite `cinema.db`, таблицы создадутся автоматически.
5. **Проверить**: откройте в браузере `http://localhost:8080/halls` (должен
   вернуться `[]`) или создайте зал:
   ```bash
   curl -X POST http://localhost:8080/halls \
     -H 'Content-Type: application/json' -d '{"name":"Main Hall"}'
   ```
6. **Остановить**: красная кнопка Stop в IDEA.
7. **Другой порт или файл БД**: `Run → Edit Configurations → Environment
   variables`:
   - `PORT=8081` — сменить порт встроенного Tomcat;
   - `DB_URL=jdbc:sqlite:/полный/путь/cinema.db` — сменить файл БД (каталог должен
     существовать).
8. **Тесты в IDEA**: откройте окно `Maven → Lifecycle → test` или правый клик по
   `src/test/java → Run 'All Tests'`. Все 36 тестов идут локально на временном
   SQLite, Docker не нужен.
9. **Собрать WAR для сервера**: `Maven → Lifecycle → package`, результат —
   `target/cinema-it.war`.

Если что-то не завелось в IDEA:

| Симптом в IDEA | Решение |
|----------------|---------|
| Подчёркнуты `jakarta.servlet`, `org.apache.catalina`, `com.fasterxml...` | Maven-проект не синхронизирован: правый клик по `pom.xml → Add as Maven Project`, затем `Reload All Maven Projects`. Проверьте, что в Maven указан нужный JDK. |
| `invalid target release: 17` / `UnsupportedClassVersionError` | SDK проекта или JRE у Maven Runner не 17. Поставьте `17.0.12` в `Project Structure → SDK` и `Settings → Maven → Runner → JRE`. |
| `Address already in use: 8080` | Порт занят: Stop старый процесс или задайте `PORT=8081` в Environment variables конфигурации запуска. |
| `[SQLITE_CANTOPEN]` | Нет прав/каталога для файла БД: оставьте Working directory = корень проекта или укажите `DB_URL` с существующим каталогом. |
| `ClassNotFoundException` / нет класса при запуске | Запускайте `CinemaApplication` зелёным треугольником прямо из файла; проверьте, что модуль импортирован как Maven-модуль. |
| `Command line is too long` | В `Edit Configurations` включите `Modify options → Shorten command line → JAR manifest`. |
| Старая ошибка `no such table` после правок схемы | Удалите `cinema.db` в корне проекта и запустите заново — миграций нет, таблицы создаются с нуля. |
| Не скачиваются зависимости | Проверьте прокси/сеть в `Settings → Appearance & Behavior → System Settings → HTTP Proxy` и повторите `Reload All Maven Projects`. |

---

## Вариант 1. Docker (через Make)

```bash
make check-docker   # проверит docker, демон и docker compose
make up             # соберёт образ и поднимет Tomcat
make logs           # смотреть логи app (Ctrl+C — выйти)
```

Приложение само создаёт таблицы в SQLite-файле `/data/cinema.db` внутри volume
`cinema-data`. Схема лежит в `src/main/resources/db/schema.sql`.

Проверка:

```bash
curl -s http://localhost:8080/halls
curl -s -X POST http://localhost:8080/halls \
  -H 'Content-Type: application/json' \
  -d '{"name":"Main Hall"}'
```

Остановка:

```bash
make down           # удалит контейнер и volume вместе с SQLite-БД
```

Без Make те же команды:

```bash
docker compose build
docker compose up -d
docker compose logs -f app
docker compose down -v
```

Чтобы сбросить БД в Docker, достаточно `make down && make up`. Забрать/заменить
файл БД можно через volume `cinema-data` (точка монтирования `/data`).

---

## Вариант 2. Без Docker

### 1. Java 17.0.12

Через SDKMAN:

```bash
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install java 17.0.12-tem
sdk use java 17.0.12-tem
```

Или скачать Temurin 17.0.12+7 напрямую.

Linux x64 (для arm64 замените `x64` на `aarch64`):

```bash
sudo mkdir -p /opt/java
curl -L "https://api.adoptium.net/v3/binary/version/jdk-17.0.12+7/linux/x64/jdk/hotspot/normal/eclipse" \
  -o /tmp/temurin17.tar.gz
sudo tar -xzf /tmp/temurin17.tar.gz -C /opt/java
export JAVA_HOME=/opt/java/jdk-17.0.12+7
export PATH="$JAVA_HOME/bin:$PATH"
```

macOS Apple Silicon (для Intel замените `aarch64` на `x64`):

```bash
curl -L "https://api.adoptium.net/v3/binary/version/jdk-17.0.12+7/mac/aarch64/jdk/hotspot/normal/eclipse" \
  -o /tmp/temurin17.tar.gz
sudo mkdir -p /Library/Java/JavaVirtualMachines
sudo tar -xzf /tmp/temurin17.tar.gz -C /Library/Java/JavaVirtualMachines
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-17.0.12+7/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

Проверка — должно быть именно `17.0.12`:

```bash
java -version
make check-java
```

`JAVA_HOME` и `PATH` добавьте в `~/.bashrc` / `~/.zshrc`, иначе после
перезахода снова будет старая Java.

### 2. Maven 3.9+

```bash
sudo mkdir -p /opt/maven
curl -L "https://archive.apache.org/dist/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.tar.gz" \
  -o /tmp/maven.tar.gz
sudo tar -xzf /tmp/maven.tar.gz -C /opt/maven --strip-components=1
export PATH="/opt/maven/bin:$PATH"
mvn -version
```

На Ubuntu/Debian также подойдёт `sudo apt-get install -y maven`, если версия
3.8+.

### 3. Сборка и тесты

```bash
make test           # все 36 тестов локально, Docker и БД-сервер не нужны
make build-local    # target/cinema-it.war
# или: mvn -B -ntp clean package
```

Тесты репозиториев поднимают временный SQLite-файл, поэтому Testcontainers и
Docker больше не требуются. Быстрый прогон без интеграционных тестов:
`make test-unit`.

### 4. Tomcat 10.1 и деплой

```bash
sudo mkdir -p /opt/tomcat
curl -L "https://archive.apache.org/dist/tomcat/tomcat-10/v10.1.63/bin/apache-tomcat-10.1.63.tar.gz" \
  -o /tmp/tomcat.tar.gz
sudo tar -xzf /tmp/tomcat.tar.gz -C /opt/tomcat --strip-components=1
```

Запуск одной командой (соберёт WAR, положит его как `ROOT.war`, создаст
`data/cinema.db` и запустит Tomcat в текущем терминале):

```bash
export TOMCAT_HOME=/opt/tomcat
make run-local TOMCAT_HOME="$TOMCAT_HOME"
```

Остановка — `Ctrl+C`. Путь к SQLite-файлу можно переопределить:

```bash
make run-local TOMCAT_HOME="$TOMCAT_HOME" DB_FILE=/var/lib/cinema-it/cinema.db
```

Вручную то же самое:

```bash
sudo rm -rf /opt/tomcat/webapps/ROOT /opt/tomcat/webapps/ROOT.war
sudo cp target/cinema-it.war /opt/tomcat/webapps/ROOT.war
DB_URL=jdbc:sqlite:/var/lib/cinema-it/cinema.db \
/opt/tomcat/bin/catalina.sh run
```

Важно:
- WAR должен называться `ROOT.war` (или лежать в `webapps/ROOT/`), тогда
  эндпоинты будут на `/halls`, `/films`, `/screenings`, а не на `/cinema-it/...`.
- Каталог для файла БД должен существовать и быть доступен на запись.
- Если `DB_URL` не задан, приложение создаст `cinema.db` в рабочей директории
  Tomcat. В `make run-local` по умолчанию используется `data/cinema.db` в корне проекта.

### 5. Как сервис systemd (для сервера)

Создайте пользователя, каталоги и отдайте права:

```bash
sudo useradd --system --no-create-home --shell /usr/sbin/nologin cinema || true
sudo chown -R cinema:cinema /opt/tomcat
sudo install -d -o cinema -g cinema /var/lib/cinema-it
```

Файл окружения (права только на чтение для сервиса):

```bash
sudo install -d -m 750 -o root -g cinema /etc/cinema-it
sudo tee /etc/cinema-it/cinema-it.env >/dev/null <<'ENV'
JAVA_HOME=/opt/java/jdk-17.0.12+7
CATALINA_HOME=/opt/tomcat
DB_URL=jdbc:sqlite:/var/lib/cinema-it/cinema.db
ENV
sudo chown root:cinema /etc/cinema-it/cinema-it.env
sudo chmod 640 /etc/cinema-it/cinema-it.env
```

Unit `/etc/systemd/system/cinema-it.service`:

```ini
[Unit]
Description=Cinema IT (Tomcat 10.1 + SQLite)
After=network.target

[Service]
User=cinema
Group=cinema
EnvironmentFile=/etc/cinema-it/cinema-it.env
ExecStart=/opt/tomcat/bin/catalina.sh run
ExecStop=/opt/tomcat/bin/catalina.sh stop
Restart=on-failure
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

Запуск и логи:

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now cinema-it
sudo systemctl status cinema-it
sudo journalctl -u cinema-it -f
```

Если сервер смотрит в интернет напрямую, откройте порт (лучше ставить перед
ним nginx/Caddy с HTTPS):

```bash
sudo ufw allow 8080/tcp
```

Проверка после любого варианта запуска:

```bash
curl -s http://localhost:8080/halls
```

### Бэкап SQLite

Файл БД — обычный файл. Остановите приложение и скопируйте его:

```bash
sudo systemctl stop cinema-it
sudo cp /var/lib/cinema-it/cinema.db /var/backups/cinema-$(date +%F).db
sudo systemctl start cinema-it
```

Для горячего бэкапа используйте `sqlite3 /var/lib/cinema-it/cinema.db ".backup ..."`
(если установлен CLI `sqlite3`).

---

## Переменные окружения приложения

| Переменная | По умолчанию в коде | Docker | `make run-local` |
|------------|---------------------|--------|------------------|
| `DB_URL` | `jdbc:sqlite:cinema.db` | `jdbc:sqlite:/data/cinema.db` | `jdbc:sqlite:<корень проекта>/data/cinema.db` |

`DB_USER` и `DB_PASSWORD` больше не нужны — SQLite не использует логин/пароль.
Переопределить путь в Make: `make run-local TOMCAT_HOME=... DB_FILE=/path/cinema.db`
или `DB_URL=jdbc:sqlite:/path/cinema.db`.

Схема БД применяется при каждом старте приложения и идемпотентна
(`CREATE TABLE IF NOT EXISTS`), поэтому отдельная команда `db-init` не нужна.

## Дымовой тест API

```bash
BASE=http://localhost:8080

curl -s -X POST $BASE/halls -H 'Content-Type: application/json' \
  -d '{"name":"Main Hall"}'

curl -s -X POST $BASE/films -H 'Content-Type: application/json' \
  -d '{"type":"FEATURE","title":"Dune","durationMinutes":155,"genre":"Sci-Fi","ageRating":16}'

curl -s -X POST $BASE/screenings -H 'Content-Type: application/json' \
  -d '{"startsAt":"2030-01-15T19:00:00","ticketPrice":12.50,"hallId":1,"filmId":1}'

curl -s $BASE/screenings/1
```

`startsAt` должен быть в будущем — иначе сервис вернёт 400.

---

## Проблемы с Make и их лечение

| Ошибка / симптом | Причина и решение |
|------------------|-------------------|
| `make: command not found` | Установите make: Ubuntu/Debian `sudo apt-get install -y make`, macOS `xcode-select --install` или `brew install make`. |
| `Makefile:NN: *** missing separator. Stop.` или `missing separator (did you mean TAB instead of 8 spaces?)` | В рецептах Make перед командой обязана быть **табуляция**, не пробелы. Редактор заменил табы на пробелы — проверьте `sed -n l Makefile \| head -n 40` (таб показывается как `\t`) и верните табы. `git diff --check` тоже ловит проблемы пробелов. |
| `Makefile:NN: *** recipe commences before first target` | Сломана структура Makefile (рецепт без цели или лишний отступ). Возьмите файл из репозитория заново: `git checkout -- Makefile`. |
| `make: *** No rule to make target '...'` | Запускаете из другой директории или опечатались в цели. Перейдите в корень проекта и смотрите `make help`. |
| `missing separator` после правки на Windows | Файл получил CRLF. Выполните `git config core.autocrlf input`, переклонируйте/перечекьте файл; либо `sed -i 's/\r$//' Makefile`. |
| `ERROR: docker не найден` | Установите Docker Desktop / Docker Engine, перезапустите терминал. Нужен только для `make up`/`test-docker`. |
| `ERROR: Docker daemon не запущен` | Запустите Docker Desktop или `sudo systemctl start docker`; проверьте `docker info`. |
| `ERROR: не найден ни 'docker compose', ни 'docker-compose'` | Поставьте плагин Compose (`docker compose version`) или пакет `docker-compose`. Make сам выберет доступный вариант. |
| `make up` падает на сборке с `no space left on device` | Место кончилось в виртуальном диске Docker Desktop. Посмотрите `docker system df`, очистите кэш сборки `docker builder prune -f` и dangling-образы `docker image prune -f`, увеличьте размер диска в Docker Desktop → Settings → Resources. |
| `make build-local` / `make run-local`: `нужна Java 17` | `JAVA_HOME` указывает на другую Java. Поправьте `JAVA_HOME`/`PATH` (см. шаг 1) и проверьте `java -version` и `mvn -version` — Maven тоже должен видеть 17.0.12. |
| `WARN: рекомендуется Java 17.0.12` | У вас другая patch-версия Java 17. Сборка с `--release 17` обычно работает, но целевая версия проекта — 17.0.12. |
| `ERROR: укажите TOMCAT_HOME` | Передайте путь: `make run-local TOMCAT_HOME=/opt/tomcat`. Внутри должна быть папка `bin/catalina.sh`. |
| `mvn не найден` | Установите Maven и добавьте `bin` в `PATH`. |
| Переменные не подхватываются | Переопределяйте их аргументами Make: `make run-local TOMCAT_HOME=/opt/tomcat DB_FILE=/tmp/cinema.db`, а не `export` после запуска. |
| `make test` не запускается без Docker | Полный прогон теперь локальный: нужны только Java 17 и Maven. Docker нужен лишь для `make test-docker`. |

## Проблемы SQLite и Tomcat

| Ошибка / симптом | Причина и решение |
|------------------|-------------------|
| `[SQLITE_CANTOPEN] Unable to open the database file` | Каталога для файла БД нет или нет прав на запись. Создайте каталог (`mkdir -p /var/lib/cinema-it`) и выдайте права пользователю Tomcat (`chown cinema:cinema /var/lib/cinema-it`). |
| `database is locked` / `SQLITE_BUSY` | С одним SQLite-файлом одновременно работают два процесса приложения или долгий писатель. Проверьте, не запущен ли второй Tomcat/контейнер на тот же файл (`ps aux \| grep catalina`, `docker ps`). В приложении уже выставлены `busy_timeout=5000` и `PRAGMA foreign_keys=ON`; для учебного проекта достаточно одного экземпляра приложения. |
| `relation "halls" does not exist` / `no such table: halls` | Схема не применилась. Проверьте логи старта на `SchemaInitializer`, права на файл/каталог БД. Файл мог быть создан в другом месте — проверьте `DB_URL` и откуда запущен Tomcat (относительный `jdbc:sqlite:cinema.db` создаётся в рабочей директории процесса). |
| Старая структура БД после обновления схемы | Миграций нет, таблицы создаются `CREATE TABLE IF NOT EXISTS`. Для учебного проекта удалите файл БД и перезапустите: локально `make clean-db`, в Docker `make down && make up`. |
| `FOREIGN KEY constraint failed` / `CHECK constraint failed` в логах | Это ожидаемые ошибки валидации: приложение переводит их в 409/400. Если видите 500 — проверьте, что подключение идёт через пул приложения (с `PRAGMA foreign_keys = ON`), а не сторонним клиентом. |
| `java -version` показывает не 17.0.12 | Проверьте `echo $JAVA_HOME`, `which java`, `mvn -version`. Пропишите экспорт в `~/.bashrc`/`~/.zshrc` или systemd `EnvironmentFile`. |
| `Address already in use` / порт 8080 занят | Найдите процесс: `lsof -i :8080` (macOS/Linux) или `ss -ltnp \| grep 8080`; остановите его либо смените порт в `/opt/tomcat/conf/server.xml`. |
| После деплоя 404 на `/halls` | WAR лежит под другим именем (нужен `ROOT.war`) или Tomcat не 10.1 (Tomcat 9 не понимает Jakarta Servlet). Смотрите `/opt/tomcat/logs/catalina.out`. |
| 500 при запросах к API | Смотрите `catalina.out` / `journalctl -u cinema-it`: чаще всего нет прав на запись файла SQLite или неверный `DB_URL`. |
| Приложение не видит переменные в systemd | В `EnvironmentFile` строки только `KEY=VALUE` без `export`; после правки: `sudo systemctl daemon-reload && sudo systemctl restart cinema-it`. |
