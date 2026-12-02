# Bank service

Сервис пользователей, счетов и денежных переводов.

**Стек:** Java 11, Spring Boot 2.7, PostgreSQL, Redis (кэш), Liquibase, Spring Security + JWT, ShedLock, springdoc (Swagger), Testcontainers.

## Запуск

```bash
# PostgreSQL + Redis
docker compose up -d

# приложение
./mvnw spring-boot:run
```

Или полностью в Docker: `docker compose --profile app up --build`.

Swagger UI: http://localhost:8080/swagger-ui.html

### Тестовые пользователи (создаются миграцией)

| id | email                                     | phone                    | пароль      | баланс  |
|----|-------------------------------------------|--------------------------|-------------|---------|
| 1  | ivan@example.com, ivan.work@example.com   | 79207865432              | password123 | 100.00  |
| 2  | anna@example.com                          | 79161234567, 79031112233 | password123 | 250.50  |
| 3  | petr@example.com                          | 79995554433              | password123 | 1000.00 |

## API

Все эндпоинты, кроме логина, требуют заголовок `Authorization: Bearer <token>`.

| Метод  | Путь                                  | Описание |
|--------|---------------------------------------|----------|
| POST   | `/api/v1/auth/login`                  | Получение JWT: `{"login": "<email или телефон>", "password": "..."}` |
| GET    | `/api/v1/users`                       | Поиск: `dateOfBirth` (dd.MM.yyyy, родившиеся позже), `name` (префикс), `email`, `phone` (точное совпадение), `page`, `size` |
| GET    | `/api/v1/users/{id}`                  | Пользователь по id |
| GET    | `/api/v1/users/me`                    | Текущий пользователь |
| POST   | `/api/v1/users/me/emails`             | Добавить email |
| PUT    | `/api/v1/users/me/emails/{emailId}`   | Изменить email |
| DELETE | `/api/v1/users/me/emails/{emailId}`   | Удалить email (последний удалить нельзя) |
| POST   | `/api/v1/users/me/phones`             | Добавить телефон |
| PUT    | `/api/v1/users/me/phones/{phoneId}`   | Изменить телефон |
| DELETE | `/api/v1/users/me/phones/{phoneId}`   | Удалить телефон (последний удалить нельзя) |
| GET    | `/api/v1/account/balance`             | Баланс текущего пользователя |
| POST   | `/api/v1/account/transfers`           | Перевод: `{"toUserId": 2, "value": 10.50}` |

Пример:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"login":"ivan@example.com","password":"password123"}' | jq -r .accessToken)

curl -s -X POST localhost:8080/api/v1/account/transfers \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"toUserId":2,"value":10.50}'
```

Ошибки возвращаются в едином формате `{timestamp, status, error, message, details}`:
400 - невалидный запрос, 401 - нет/невалидный токен или неверный логин/пароль, 404 - не найдено,
409 - email/телефон занят, 422 - нарушено бизнес-правило (недостаточно средств, перевод самому себе, удаление последнего email/телефона).

## Решения

**Схема БД.** Таблица `USER` названа `users` - `user` зарезервированное слово в PostgreSQL. В `account` добавлено поле
`initial_balance` - без него невозможно ограничить начисление 207% от начального депозита. На `balance` стоит
`CHECK (balance >= 0)` - страховка на уровне БД помимо проверки в коде.

**Перевод денег.** Одна транзакция, обе строки `account` блокируются через `SELECT ... FOR UPDATE`.
Блокировки берутся всегда в порядке возрастания `user_id`, поэтому встречные переводы A→B и B→A не дают дедлока.
Проверка достаточности средств делается уже после получения блокировки. Валидации: сумма > 0, не более 2 знаков после
запятой, получатель существует, перевод самому себе запрещён, отправитель берётся только из токена.

**Начисление процентов.** Каждые 30 секунд одним SQL-запросом: `balance = LEAST(balance * 1.1, initial_balance * 2.07)`.
Никакого read-modify-write в Java, поэтому параллельный перевод не теряется. Строки блокируются в том же порядке
(`user_id`), что и при переводе. ShedLock гарантирует, что при нескольких инстансах задача выполняется только на одном.
Если сумма уже ≥ 207% начального депозита (например, после входящих переводов), начисление не производится.

**Контакты пользователя.** Изменения email/телефона сериализуются блокировкой строки пользователя - иначе два
параллельных удаления двух последних email оставили бы пользователя без email. Уникальность проверяется в коде
(понятная ошибка 409) и гарантируется уникальным индексом в БД (гонка параллельных вставок тоже даёт 409).
Email приводится к нижнему регистру.

**Кэширование (Redis).** Кэшируются пользователь по id и результаты поиска. Баланс специально не входит в `UserDto`
и не кэшируется: он меняется каждые 30 секунд и при переводах. При любом изменении контактов инвалидируется запись
пользователя и весь кэш поиска (у поиска короткий TTL - 1 минута). Если Redis недоступен, запросы обслуживаются из БД.

**JWT.** HMAC-SHA256, единственный claim - `USER_ID`, время жизни настраивается (`app.jwt.ttl`, по умолчанию 1 час).
Секрет передаётся через переменную `JWT_SECRET`.

## Тесты

```bash
./mvnw test
```

Нужен запущенный Docker (Testcontainers поднимает PostgreSQL).

- `TransferServiceTest` - unit-тесты перевода (валидации, порядок блокировок, недостаток средств).
- `JwtServiceTest` - выдача и проверка токена: истечение срока (через подменённый `Clock`), чужая подпись, подделанный payload.
- `TransferControllerIntegrationTest` - MockMvc + Testcontainers: логин, перевод, ошибки, авторизация,
  параллельные встречные переводы (сумма денег сохраняется, балансы не уходят в минус).
- `UserControllerIntegrationTest` - поиск с фильтрами и пагинацией, управление email/телефонами.
- `BalanceAccrualServiceIntegrationTest` - начисление 10% и ограничение в 207%.
