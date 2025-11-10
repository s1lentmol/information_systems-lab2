# JMeter сценарии

- `POST /api/persons` — `@Transactional(isolation = SERIALIZABLE)`. Глобальная настройка изоляции этот метод не меняет.
- `PUT /api/persons/{id}` — `@Transactional(isolation = REPEATABLE_READ)`.

## Сценарий 1 — concurrent create с одинаковым email
Файл: `1-concurrent-create-unique-email.jmx`

- 5 потоков одновременно отправляют `POST /api/persons` с одним и тем же `email` (генерируется один раз в переменной `UNIQUE_EMAIL`).
  ```bash
  jmeter -n \
    -t jmeter-tests/1-concurrent-create-unique-email.jmx \
    -l jmeter-tests/results/1-create.jtl \
    -JBASE_URL=http://localhost:8088
  ```
- Поведение при изоляции
  -  `SERIALIZABLE`: ожидаемо 1 успех (`201`), 4 ошибки (`400`). Причина — проверка уникальности и конфликт сериализации.
  - Если убрать `SERIALIZABLE` у метода и полагаться на глобальную изоляцию:
    - READ_UNCOMMITTED / READ_COMMITTED / REPEATABLE_READ: все 5 успехов (`201`, 0 ошибок), но в БД появятся дубли (нет уникального индекса, проверка не атомарна).

---

## Сценарий 2 — concurrent update одного и того же объекта
Файл: `2-concurrent-update-same-object.jmx`

- Что делает
  - setUp: создаёт персону, извлекает `id`.
  - 10 потоков одновременно выполняют `PUT /api/persons/{id}` (полная перезапись полей).
  - tearDown: читает финальное состояние.
  ```bash
  jmeter -n \
    -t jmeter-tests/2-concurrent-update-same-object.jmx \
    -l jmeter-tests/results/2-update.jtl \
    -JBASE_URL=http://localhost:8088
  ```
- Поведение при изоляции
  - READ_UNCOMMITTED / READ_COMMITTED: 10 успехов (`200`, 0 ошибок); «last‑writer‑wins».
  - REPEATABLE_READ: 
  - Почему: нет `@Version`, lost update не предотвращается моделью.

---

## Сценарий 3 — concurrent delete одного и того же объекта
Файл: `3-concurrent-delete-same-object.jmx`

- Что делает
  - setUp: создаёт персону, сохраняет `PERSON_ID`.
  - 5 потоков одновременно вызывают `DELETE /api/persons/{PERSON_ID}`.
  - post: `GET /api/persons/{PERSON_ID}` с ожиданием `404`.
  ```bash
  jmeter -n \
    -t jmeter-tests/3-concurrent-delete-same-object.jmx \
    -l jmeter-tests/results/3-delete.jtl \
    -JBASE_URL=http://localhost:8088
  ```
- Поведение при изоляции
  - Во всех уровнях: один `DELETE` успешный (`204`), оставшиеся 4 — `404` (считаются ошибками JMeter). Проверочный `GET` — `404` (успех).
  - Итого семплов: 7 (1 create + 5 delete + 1 get). Ожидаемо ошибок: 4.
  - Почему: после первого удаления строки уже нет; остальные удаляют «пустоту».

---

## Сценарий 4 — concurrent import с дублирующимися email
Файл: `4-concurrent-import-duplicate-emails.jmx`

- Что делает
  - 3 потока отправляют `POST /api/import/persons` (multipart, поле `file`) с временно сгенерированным JSON из 10 объектов, у всех один и тот же `email`.
  - post: `GET /api/persons?size=1000` + Groovy‑проверка отсутствия дублей, затем `GET /api/import/history`.
  ```bash
  jmeter -n \
    -t jmeter-tests/4-concurrent-import-duplicate-emails.jmx \
    -l jmeter-tests/results/4-import.jtl \
    -JBASE_URL=http://localhost:8088
  ```
- Поведение при изоляции
  - Эффективная изоляция — глобальная (транзакция на `saveBatch()`).
  - READ_UNCOMMITTED / READ_COMMITTED / REPEATABLE_READ / SERIALIZABLE:
    - Внутри батча при обнаружении дубликатов кидается `IllegalArgumentException`, транзакция батча откатывается. HTTP отвечает `202 Accepted` (асинхронно). В истории импортов будут записи `FAILED`.
    - Проверка дублей через `GET /api/persons` проходит (новые записи не коммитятся). Ожидаемо 0 ошибок.
  - Итого семплов: 5 (3 post + 1 get persons + 1 get history). Ожидаемо ошибок: 0.

---

