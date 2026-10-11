export JAVA_HOME ?= /opt/homebrew/opt/openjdk@21
export PATH := $(JAVA_HOME)/bin:$(PATH)

.PHONY: help up down restart logs ps status clean test backend admin mobile-customer mobile-staff

help:
	@echo "AURUM - White-Label Jewellery Store Platform"
	@echo "Commands:"
	@echo "  make up              Start local infra containers (Postgres, Redis, MinIO, MailHog, Adminer)"
	@echo "  make down            Stop local infra containers"
	@echo "  make restart         Restart local infra containers"
	@echo "  make logs            Tail logs of local infra containers"
	@echo "  make ps              View status of local infra containers"
	@echo "  make backend         Run Spring Boot backend in dev mode"
	@echo "  make admin           Run admin-web Vite dev server"
	@echo "  make mobile-customer Run customer Flutter app"
	@echo "  make mobile-staff    Run staff Flutter app"
	@echo "  make test            Run all tests across backend, admin, and mobile"
	@echo "  make clean           Clean build artifacts"

up:
	docker compose -f infra/docker-compose.yml up -d

down:
	docker compose -f infra/docker-compose.yml down

restart: down up

monitoring-up:
	docker compose -f infra/docker-compose.yml up -d prometheus alertmanager loki promtail grafana

monitoring-down:
	docker compose -f infra/docker-compose.yml stop prometheus alertmanager loki promtail grafana

logs:
	docker compose -f infra/docker-compose.yml logs -f

ps:
	docker compose -f infra/docker-compose.yml ps

backend:
	cd backend && ./gradlew bootRun

admin:
	cd admin-web && npm run dev

mobile-customer:
	cd mobile/customer_app && flutter run

mobile-staff:
	cd mobile/staff_app && flutter run

test:
	@echo "Testing backend..."
	cd backend && ./gradlew test
	@echo "Testing admin-web..."
	cd admin-web && npm run test || true
	@echo "Testing mobile..."
	cd mobile && melos run test || (cd customer_app && flutter test && cd ../staff_app && flutter test)

clean:
	cd backend && ./gradlew clean || true
	rm -rf admin-web/dist admin-web/node_modules/.vite
