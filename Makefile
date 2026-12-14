SHELL := /bin/sh

COMPOSE := $(shell (docker compose version >/dev/null 2>&1 && echo "docker compose") || (docker-compose version >/dev/null 2>&1 && echo "docker-compose"))

DB_FILE ?= data/cinema.db
DB_PATH := $(abspath $(DB_FILE))
DB_URL ?= jdbc:sqlite:$(DB_PATH)
TOMCAT_HOME ?=
WAR_FILE := target/cinema-it.war

.DEFAULT_GOAL := help
.PHONY: help check-docker check-java check-maven check-tomcat \
	build up test test-docker test-unit down logs \
	build-local run-local clean-db clean

help:
	@echo "Cinema IT — команды (SQLite, внешняя БД не нужна):"
	@echo "  make up                собрать и запустить Docker (app + SQLite volume)"
	@echo "  make down              остановить Docker и удалить volume с БД"
	@echo "  make logs              логи app-контейнера"
	@echo "  make test              все тесты локально (SQLite, Docker не нужен)"
	@echo "  make test-docker       все тесты внутри Docker"
	@echo "  make test-unit         только юнит-тесты локально"
	@echo "  make check-java        проверить локальную Java 17"
	@echo "  make build-local       собрать target/cinema-it.war локально (Maven)"
	@echo "  make run-local TOMCAT_HOME=/path/to/tomcat  собрать и запустить в Tomcat 10.1"
	@echo "  make clean-db          удалить локальный файл БД $(DB_PATH)"
	@echo "  make clean             удалить target/"

check-docker:
	@command -v docker >/dev/null 2>&1 || { echo "ERROR: docker не найден. Установите Docker Desktop / Docker Engine."; exit 1; }
	@docker info >/dev/null 2>&1 || { echo "ERROR: Docker daemon не запущен. Запустите Docker Desktop или 'sudo systemctl start docker'."; exit 1; }
	@test -n "$(COMPOSE)" || { echo "ERROR: не найден ни 'docker compose', ни 'docker-compose'."; exit 1; }

check-java:
	@command -v java >/dev/null 2>&1 || { echo "ERROR: java не найдена. Установите JDK 17.0.12 и задайте JAVA_HOME (см. docs/deploy.md)."; exit 1; }
	@java -version 2>&1 | grep -q 'version "17' || { echo "ERROR: нужна Java 17 (проект собран и проверен на 17.0.12). Сейчас:"; java -version 2>&1; exit 1; }
	@java -version 2>&1 | grep -q '17\.0\.12' || echo "WARN: рекомендуется Java 17.0.12 (см. docs/deploy.md)."

check-maven:
	@command -v mvn >/dev/null 2>&1 || { echo "ERROR: mvn не найден. Установите Maven 3.9+ (см. docs/deploy.md)."; exit 1; }

check-tomcat:
	@test -n "$(TOMCAT_HOME)" || { echo "ERROR: укажите TOMCAT_HOME=/путь/к/apache-tomcat-10.1.x (см. docs/deploy.md)."; exit 1; }
	@test -x "$(TOMCAT_HOME)/bin/catalina.sh" || { echo "ERROR: $(TOMCAT_HOME)/bin/catalina.sh не найден или не исполняемый. Нужен Tomcat 10.1.x."; exit 1; }

build: check-docker
	$(COMPOSE) build

up: build
	$(COMPOSE) up -d
	@echo "Готово: http://localhost:8080/halls (логи: make logs)"

test: check-java check-maven
	mvn -B -ntp test

test-docker: check-docker
	docker build --target test -t cinema-it-test .
	docker run --rm cinema-it-test mvn -B -ntp test

test-unit: check-java check-maven
	mvn -B -ntp test -Dtest='!Jdbc*Test'

down: check-docker
	$(COMPOSE) down -v

logs: check-docker
	$(COMPOSE) logs -f app

build-local: check-java check-maven
	mvn -B -ntp clean package

run-local: check-tomcat
	$(MAKE) build-local
	mkdir -p "$(dir $(DB_PATH))"
	rm -rf "$(TOMCAT_HOME)/webapps/ROOT" "$(TOMCAT_HOME)/webapps/ROOT.war"
	cp "$(WAR_FILE)" "$(TOMCAT_HOME)/webapps/ROOT.war"
	@echo "Запуск Tomcat на http://localhost:8080 (Ctrl+C — остановить)"
	@echo "SQLite: $(DB_PATH)"
	DB_URL="$(DB_URL)" "$(TOMCAT_HOME)/bin/catalina.sh" run

clean-db:
	rm -f "$(DB_PATH)" "$(DB_PATH)-wal" "$(DB_PATH)-shm"

clean:
	rm -rf target
