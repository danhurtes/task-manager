# Task Manager

REST-сервис для управления задачами на Kotlin + Spring Boot + Reactor + JdbcClient + PostgreSQL.

## Стек

- Kotlin 2.0 / JVM 17
- Spring Boot 3.3 (Web MVC + Reactor-типы в сервисном слое)
- Spring JDBC `JdbcClient` + native SQL (без ORM/JPA)
- PostgreSQL, Liquibase для миграций
- H2 in-memory (только в тестах)
- JUnit 5 + Mockito-Kotlin

## Запуск

### Локальная разработка (рекомендуется)

Только PostgreSQL в Docker, приложение запускается локально:

```bash
docker-compose up -d
./gradlew bootRun
```

### Полный запуск через Docker

```bash
./gradlew bootJar
docker-compose -f docker-compose.full.yml up --build
```

Сервис доступен на `http://localhost:8080`.

## Тесты

```bash
./gradlew test
```

Тесты используют H2 in-memory, PostgreSQL не требуется.

## Примеры запросов

Открой `requests.http` в IntelliJ IDEA - все запросы можно запускать прямо из редактора через встроенный HTTP Client.

### curl

```bash
# Создать задачу
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"title": "Prepare report", "description": "Monthly financial report"}'

# Список задач
curl "http://localhost:8080/api/tasks?page=0&size=10"

# Фильтр по статусу
curl "http://localhost:8080/api/tasks?page=0&size=10&status=NEW"

# Получить по id
curl http://localhost:8080/api/tasks/1

# Обновить статус
curl -X PATCH http://localhost:8080/api/tasks/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "DONE"}'

# Удалить
curl -X DELETE http://localhost:8080/api/tasks/1
```

## Структура проекта

```
src/main/kotlin/com/taskmanager/
├── controller/    # TaskController
├── service/       # TaskService  (Mono, subscribeOn boundedElastic)
├── repository/    # TaskRepository (JdbcClient + native SQL)
├── model/         # Task, TaskStatus
├── dto/           # CreateTaskRequest, UpdateStatusRequest, TaskResponse, PageResponse
└── exception/     # TaskNotFoundException, GlobalExceptionHandler, ErrorResponse

src/test/kotlin/com/taskmanager/
├── controller/    # TaskControllerTest  (WebMvcTest + MockMvcWebTestClient)
├── service/       # TaskServiceTest     (StepVerifier + Mockito)
└── repository/    # TaskRepositoryTest  (JdbcClient mocked)
```
