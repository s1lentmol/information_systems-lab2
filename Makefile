.PHONY: help build up down restart logs clean ps exec-app exec-db health test

# Цвета для вывода
GREEN  := \033[0;32m
YELLOW := \033[0;33m
NC     := \033[0m # No Color

help: ## Показать справку
	@echo "$(GREEN)Доступные команды:$(NC)"
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  $(YELLOW)%-15s$(NC) %s\n", $$1, $$2}'

build: ## Собрать Docker образы
	@echo "$(GREEN)Сборка образов...$(NC)"
	docker-compose build

up: ## Запустить приложение
	@echo "$(GREEN)Запуск приложения...$(NC)"
	docker-compose up -d
	@echo "$(GREEN)Приложение запущено на http://localhost:8088$(NC)"

down: ## Остановить приложение
	@echo "$(YELLOW)Остановка приложения...$(NC)"
	docker-compose down

restart: ## Перезапустить приложение
	@echo "$(YELLOW)Перезапуск приложения...$(NC)"
	docker-compose restart

logs: ## Показать логи (Ctrl+C для выхода)
	docker-compose logs -f

logs-app: ## Показать логи приложения
	docker-compose logs -f app

logs-db: ## Показать логи базы данных
	docker-compose logs -f postgres

ps: ## Показать статус контейнеров
	docker-compose ps

exec-app: ## Подключиться к контейнеру приложения
	docker-compose exec app sh

exec-db: ## Подключиться к PostgreSQL
	docker-compose exec postgres psql -U postgres -d is_persons

health: ## Проверить здоровье сервисов
	@echo "$(GREEN)Проверка здоровья сервисов...$(NC)"
	@docker-compose exec postgres pg_isready -U postgres && echo "$(GREEN)✓ PostgreSQL работает$(NC)" || echo "$(YELLOW)✗ PostgreSQL недоступен$(NC)"
	@curl -sf http://localhost:8080/actuator/health > /dev/null && echo "$(GREEN)✓ Приложение работает$(NC)" || echo "$(YELLOW)✗ Приложение недоступно$(NC)"

clean: ## Удалить контейнеры и volumes
	@echo "$(YELLOW)Удаление контейнеров и данных...$(NC)"
	docker-compose down -v

clean-all: ## Удалить всё включая образы
	@echo "$(YELLOW)Полная очистка...$(NC)"
	docker-compose down -v --rmi all

rebuild: clean build up ## Полная пересборка

prod-up: ## Запустить в production режиме
	@echo "$(GREEN)Запуск в production режиме...$(NC)"
	docker-compose -f docker-compose.yml -f docker-compose.prod.yml up -d

prod-down: ## Остановить production
	docker-compose -f docker-compose.yml -f docker-compose.prod.yml down

stats: ## Показать использование ресурсов
	docker stats --format "table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}\t{{.NetIO}}"

clean-db: ## Очистить базу данных (локально)
	@echo "$(YELLOW)Очистка базы данных...$(NC)"
	psql -U postgres -d is_persons -f scripts/clean-database.sql

clean-db-docker: ## Очистить базу данных (Docker)
	@echo "$(YELLOW)Очистка базы данных в Docker...$(NC)"
	docker-compose exec -T postgres psql -U postgres -d is_persons < scripts/clean-database.sql