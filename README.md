# Task Manager Service

REST-сервис для управления задачами с реактивной архитектурой на Kotlin + Spring WebFlux.

## 🛠 Технологии

| Технология | Версия | Назначение |
|------------|--------|-------------|
| Kotlin | 1.9.23 | Язык программирования |
| Spring Boot | 3.2.4 | Фреймворк |
| Spring WebFlux | - | Реактивный веб-слой |
| Project Reactor | - | Реактивное программирование |
| JdbcClient | - | Работа с БД (native SQL) |
| PostgreSQL | 16 | База данных |
| Flyway | 9.22.3 | Миграции БД |
| Testcontainers | 1.19.7 | Интеграционное тестирование |

## 📦 Требования

- **Java 17** или выше
- **Docker** (для запуска PostgreSQL)
- **Gradle** (или использовать встроенный wrapper)

## 🚀 Быстрый старт

### 1. Клонирование репозитория
```bash
git clone <repository-url>
cd task-manager
```
### 2. Запуск базы данных
```bash
docker run -d \
  --name task-manager-postgres \
  -e POSTGRES_DB=taskdb \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=password \
  -p 5432:5432 \
  -v postgres_data:/var/lib/postgresql/data \
  --restart unless-stopped \
  postgres:16-alpine

docker ps
```
### 3. Запуск приложения
```bash
./gradlew bootRun
```
### 4. Проверка работоспособности
#### 4.1 Создание задачи
```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Моя первая задача",
    "description": "Описание задачи"
  }'
```
#### 4.2 Получение списка задач
```bash
curl "http://localhost:8080/api/tasks?page=0&size=10"
```
### 5. Остановка БД
```bash
docker stop task-manager-postgres
```
### 6. Удаление БД
```bash
docker rm task-manager-postgres && docker volume rm postgres_data
```