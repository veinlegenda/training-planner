# Training Planner — планировщик тренировок с учётом погоды

## Идея
Пользователь записывает тренировку и город. Система проверяет, что пользователь существует,
запрашивает погоду во внешнем API Open-Meteo и сохраняет тренировку с советом:
тренироваться на улице или в зале.

## Минимальный сценарий
1. Создать пользователя.
2. Создать тренировку (в ответе придёт совет по погоде).
3. Посмотреть список тренировок.
4. Перезапустить контейнеры — данные остаются в PostgreSQL (volume `db_data`).

## Сервисы
| Сервис | Порт | Ответственность | API |
|---|---|---|---|
| user-service | 8081 | пользователи | POST/GET `/users`, GET `/users/{id}` |
| workout-service | 8082 | тренировки, оркестрация | POST/GET `/workouts` |
| advice-service | 8083 | совет по погоде (Open-Meteo API) | GET `/advice?city=` |
| db (PostgreSQL 16) | 5432 внутри сети | хранение данных, volume `db_data` | — |

Взаимодействие: workout-service → user-service (HTTP), workout-service → advice-service (HTTP),
advice-service → Open-Meteo (внешнее HTTP API).

## Технологии
Java 17, Spring Boot 3.3, PostgreSQL 16, Docker, Docker Compose, Maven.

## Запуск
```bash
docker compose up --build
docker compose ps
```

## Проверка (curl)
```bash
curl -X POST http://localhost:8081/users -H "Content-Type: application/json" \
  -d '{"name":"Ivan","email":"ivan@mail.ru"}'

curl -X POST http://localhost:8082/workouts -H "Content-Type: application/json" \
  -d '{"userId":1,"type":"running","city":"Moscow"}'

curl http://localhost:8082/workouts
curl "http://localhost:8083/advice?city=Moscow"
```
Проверка сохранения данных:
```bash
docker compose down
docker compose up
curl http://localhost:8082/workouts
```
(не используйте `down -v` — он удаляет volume)

## Архитектура
См. `docs/architecture.drawio` и `docs/architecture.png` (C4: Context, Container, Component).
