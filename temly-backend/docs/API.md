# Temly Backend REST API Specification (v1)

Документация REST API сервиса учёта времени **Temly**.

---

## 1. Общие принципы и заголовки

### Базовый URL
```text
http://localhost:8080/api/v1
```

### Аутентификация
Сервис использует **JWT Bearer Authentication**. Токен передается в заголовке:
```http
Authorization: Bearer <JWT_TOKEN>
```

### Контекст организации (Multi-Tenancy)
Большинство бизнес-эндпоинтов изолированы внутри конкретной организации. Для указания активного пространства передается специальный заголовок:
```http
X-Workspace-Id: <WORKSPACE_ID>
```

* **Глобальные эндпоинты (заголовок `X-Workspace-Id` НЕ требуется):**
  * `/api/v1/auth/**` (регистрация, логин, профиль)
  * `/api/v1/workspaces/**` (создание, переименование, список организаций)
* **Изолированные эндпоинты (заголовок `X-Workspace-Id` ОБЯЗАТЕЛЕН):**
  * `/api/v1/members/**` (управление командой)
  * `/api/v1/projects/**` (проекты)
  * `/api/v1/timer/**` (таймер и записи времени)
  * `/api/v1/dashboard/**` (аналитический дашборд и графики)
  * `/api/v1/team-activity/**` (мониторинг активности команды за сегодня)
  * `/api/v1/reports/**` (динамические сводные отчеты и выгрузка в Excel)

---

## 2. Формат ошибок (Error Response)

В случае ошибки сервер возвращает локализованный JSON в соответствии с языком заголовка `Accept-Language` (`ru` / `en`):

```json
{
  "timestamp": "2026-08-25T17:40:00.123Z",
  "status": 400,
  "code": "WORKSPACE_HEADER_MISSING",
  "error": "Bad Request",
  "message": "Заголовок X-Workspace-Id обязателен для этой операции.",
  "path": "/api/v1/projects"
}
```

При ошибках валидации полей (`400 Bad Request`):
```json
{
  "timestamp": "2026-08-25T17:40:00.123Z",
  "status": 400,
  "code": "VALIDATION_FAILED",
  "error": "Bad Request",
  "message": "Ошибка валидации данных. Пожалуйста, проверьте переданные поля.",
  "path": "/api/v1/auth/register",
  "validationErrors": {
    "email": "Email must be a valid email address",
    "password": "Password must be between 6 and 100 characters"
  }
}
```

---

## 3. Аутентификация и Профиль (`/api/v1/auth`)

### 3.1. Регистрация нового пользователя
Автоматически создает пользователя, дефолтное личное пространство (`Personal`) и назначает его владельцем (`OWNER`).

* **POST** `/api/v1/auth/register`
* **Заголовки:** `Content-Type: application/json`

**Тело запроса:**
```json
{
  "email": "user@example.com",
  "password": "secretpassword"
}
```

**Ответ `201 Created`:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "email": "user@example.com",
  "defaultWorkspaceId": 1
}
```

---

### 3.2. Аутентификация (Логин)
* **POST** `/api/v1/auth/login`
* **Заголовки:** `Content-Type: application/json`

**Тело запроса:**
```json
{
  "email": "user@example.com",
  "password": "secretpassword"
}
```

**Ответ `200 OK`:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "email": "user@example.com",
  "defaultWorkspaceId": 1
}
```

---

### 3.3. Данные текущего пользователя
* **GET** `/api/v1/auth/me`
* **Заголовки:** `Authorization: Bearer <token>`

**Ответ `200 OK`:**
```json
{
  "id": 1,
  "email": "user@example.com"
}
```

---

## 4. Рабочие Пространства (`/api/v1/workspaces`)

### 4.1. Создать новую организацию
* **POST** `/api/v1/workspaces`
* **Заголовки:** `Authorization: Bearer <token>`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "name": "Outsource Agency"
}
```

**Ответ `201 Created`:**
```json
{
  "id": 2,
  "name": "Outsource Agency",
  "isPersonal": false,
  "createdAt": "2026-08-25T17:45:00Z"
}
```

---

### 4.2. Получить список всех воркспейсов пользователя
Используется для выпадающего списка переключения организаций на фронтенде.

* **GET** `/api/v1/workspaces`
* **Заголовки:** `Authorization: Bearer <token>`

**Ответ `200 OK`:**
```json
[
  {
    "id": 1,
    "name": "Personal",
    "isPersonal": true,
    "role": "OWNER"
  },
  {
    "id": 2,
    "name": "Outsource Agency",
    "isPersonal": false,
    "role": "OWNER"
  },
  {
    "id": 5,
    "name": "Client Team",
    "isPersonal": false,
    "role": "MEMBER"
  }
]
```

---

### 4.3. Получить данные воркспейса по ID
* **GET** `/api/v1/workspaces/{id}`
* **Заголовки:** `Authorization: Bearer <token>`

**Ответ `200 OK`:**
```json
{
  "id": 2,
  "name": "Outsource Agency",
  "isPersonal": false,
  "createdAt": "2026-08-25T17:45:00Z"
}
```

---

### 4.4. Переименовать воркспейс
*(Доступно только `OWNER` и `ADMIN`. Запрещено для `Personal` пространства).*

* **PUT** `/api/v1/workspaces/{id}`
* **Заголовки:** `Authorization: Bearer <token>`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "name": "Acme Corporation"
}
```

**Ответ `200 OK`:**
```json
{
  "id": 2,
  "name": "Acme Corporation",
  "isPersonal": false,
  "createdAt": "2026-08-25T17:45:00Z"
}
```

---

### 4.5. Удалить воркспейс
*(Доступно только `OWNER`. Запрещено для `Personal` пространства).*

* **DELETE** `/api/v1/workspaces/{id}`
* **Заголовки:** `Authorization: Bearer <token>`

**Ответ `204 No Content`**

---

## 5. Управление Командой (`/api/v1/members`)

> Все запросы требуют заголовок: `X-Workspace-Id: <ID>`.

### 5.1. Добавить участника в организацию по email (Direct Add)
*(Доступно только `OWNER` и `ADMIN`. Запрещено для `Personal` пространства).*

* **POST** `/api/v1/members`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "email": "colleague@agency.com",
  "role": "MEMBER" 
}
```
*(Допустимые роли: `MEMBER`, `ADMIN`).*

**Ответ `201 Created`:**
```json
{
  "userId": 7,
  "email": "colleague@agency.com",
  "role": "MEMBER",
  "joinedAt": "2026-08-25T18:00:00Z"
}
```

---

### 5.2. Получить список всех участников организации
* **GET** `/api/v1/members`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK`:**
```json
[
  {
    "userId": 1,
    "email": "boss@agency.com",
    "role": "OWNER",
    "joinedAt": "2026-08-25T17:45:00Z"
  },
  {
    "userId": 7,
    "email": "colleague@agency.com",
    "role": "MEMBER",
    "joinedAt": "2026-08-25T18:00:00Z"
  }
]
```

---

### 5.3. Изменить роль участника
*(Доступно только `OWNER` и `ADMIN`).*

* **PATCH** `/api/v1/members/{userId}/role`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "role": "ADMIN"
}
```

**Ответ `200 OK`:**
```json
{
  "userId": 7,
  "email": "colleague@agency.com",
  "role": "ADMIN",
  "joinedAt": "2026-08-25T18:00:00Z"
}
```

---

### 5.4. Передать права владения организацией (Transfer Ownership)
*(Доступно только текущему `OWNER`).*

* **POST** `/api/v1/members/{userId}/transfer-ownership`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK`:**
```json
{
  "userId": 7,
  "email": "colleague@agency.com",
  "role": "OWNER",
  "joinedAt": "2026-08-25T18:00:00Z"
}
```

---

### 5.5. Удалить участника / Выйти из организации
* **DELETE** `/api/v1/members/{userId}`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `204 No Content`**

---

## 6. Проекты (`/api/v1/projects`)

> Все запросы требуют заголовок: `X-Workspace-Id: <ID>`.

### 6.1. Создать проект
* **POST** `/api/v1/projects`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "name": "Mobile Banking App"
}
```

**Ответ `201 Created`:**
```json
{
  "id": 10,
  "name": "Mobile Banking App"
}
```

---

### 6.2. Получить список всех проектов текущего воркспейса
* **GET** `/api/v1/projects`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK`:**
```json
[
  {
    "id": 10,
    "name": "Mobile Banking App"
  },
  {
    "id": 11,
    "name": "Landing Page"
  }
]
```

---

### 6.3. Получить проект по ID
* **GET** `/api/v1/projects/{id}`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK`:**
```json
{
  "id": 10,
  "name": "Mobile Banking App"
}
```

---

### 6.4. Переименовать проект
* **PUT** `/api/v1/projects/{id}`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "name": "Mobile Banking App v2"
}
```

**Ответ `200 OK`:**
```json
{
  "id": 10,
  "name": "Mobile Banking App v2"
}
```

---

### 6.5. Удалить проект
* **DELETE** `/api/v1/projects/{id}`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `204 No Content`**

---

## 7. Таймер и Записи Времени (`/api/v1/timer`)

> Все запросы требуют заголовок: `X-Workspace-Id: <ID>`.

### 7.1. Запустить таймер (Start Timer)
*(У пользователя может быть только один активный таймер во всей системе).*

* **POST** `/api/v1/timer/start`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "projectId": 10,
  "description": "Разработка API авторизации"
}
```
*(Поля `projectId` и `description` опциональны).*

**Ответ `201 Created`:**
```json
{
  "id": 101,
  "description": "Разработка API авторизации",
  "startTime": "2026-08-25T18:30:00Z",
  "endTime": null,
  "duration": null,
  "projectId": 10,
  "projectName": "Mobile Banking App"
}
```

---

### 7.2. Остановить активный таймер (Stop Timer)
* **POST** `/api/v1/timer/stop`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK`:**
```json
{
  "id": 101,
  "description": "Разработка API авторизации",
  "startTime": "2026-08-25T18:30:00Z",
  "endTime": "2026-08-25T19:45:00Z",
  "duration": 4500,
  "projectId": 10,
  "projectName": "Mobile Banking App"
}
```

---

### 7.3. Получить текущий запущенный таймер
* **GET** `/api/v1/timer/get`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK` (если запущен):**
```json
{
  "id": 101,
  "description": "Разработка API авторизации",
  "startTime": "2026-08-25T18:30:00Z",
  "endTime": null,
  "duration": null,
  "projectId": 10,
  "projectName": "Mobile Banking App"
}
```
**Ответ `204 No Content` (если таймер не запущен).**

---

### 7.4. Создать запись времени вручную (Manual Entry)
* **POST** `/api/v1/timer/create`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "projectId": 10,
  "description": "Утренний созвон с клиентом",
  "startTime": "2026-08-25T09:00:00Z",
  "endTime": "2026-08-25T09:30:00Z"
}
```

**Ответ `201 Created`:**
```json
{
  "id": 102,
  "description": "Утренний созвон с клиентом",
  "startTime": "2026-08-25T09:00:00Z",
  "endTime": "2026-08-25T09:30:00Z",
  "duration": 1800,
  "projectId": 10,
  "projectName": "Mobile Banking App"
}
```

---

### 7.5. Получить историю записей (с пагинацией)
* **GET** `/api/v1/timer?page=0&size=20&sort=startTime,desc`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK`:**
```json
{
  "content": [
    {
      "id": 101,
      "description": "Разработка API авторизации",
      "startTime": "2026-08-25T18:30:00Z",
      "endTime": "2026-08-25T19:45:00Z",
      "duration": 4500,
      "projectId": 10,
      "projectName": "Mobile Banking App"
    }
  ],
  "page": {
    "size": 20,
    "number": 0,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

---

### 7.6. Получить записи за интервал дат
* **GET** `/api/v1/timer/period?from=2026-08-01T00:00:00Z&to=2026-08-31T23:59:59Z`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `200 OK`:**
```json
[
  {
    "id": 101,
    "description": "Разработка API авторизации",
    "startTime": "2026-08-25T18:30:00Z",
    "endTime": "2026-08-25T19:45:00Z",
    "duration": 4500,
    "projectId": 10,
    "projectName": "Mobile Banking App"
  }
]
```

---

### 7.7. Обновить запись времени
* **PUT** `/api/v1/timer/{id}`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Тело запроса:**
```json
{
  "projectId": 11,
  "description": "Новое описание",
  "startTime": "2026-08-25T18:00:00Z",
  "endTime": "2026-08-25T19:30:00Z"
}
```

**Ответ `200 OK`:**
```json
{
  "id": 101,
  "description": "Новое описание",
  "startTime": "2026-08-25T18:00:00Z",
  "endTime": "2026-08-25T19:30:00Z",
  "duration": 5400,
  "projectId": 11,
  "projectName": "Landing Page"
}
```

---

### 7.8. Удалить запись времени
* **DELETE** `/api/v1/timer/{id}`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`

**Ответ `204 No Content`**

---

## 8. Аналитический Дашборд (`/api/v1/dashboard`)

> Все запросы требуют заголовок: `X-Workspace-Id: <ID>`.

### 8.1. Получить сводные данные, графики и метрики
Возвращает агрегированные KPI, таймлайн (Stacked Bar), накопительную S-кривую, тренды проектов по дням, тепловую карту активности 7x24, границы рабочего дня, топ-5 трудоемких задач и выработку участников.

* **GET** `/api/v1/dashboard`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`
* **Query-параметры:**
  * `from` *(обязательный, ISO-8601)*: Начало интервала (например, `2026-08-01T00:00:00Z`).
  * `to` *(обязательный, ISO-8601)*: Конец интервала (например, `2026-09-01T00:00:00Z`).
  * `tz` *(опциональный, default: `UTC`)*: Временная зона клиента (например, `Europe/Moscow`).
  * `userId` *(опциональный)*: Фильтрация по конкретному пользователю (игнорируется для роли `MEMBER`, который всегда видит только свои данные).
  * `projectId` *(опциональный)*: Фильтрация по конкретному проекту.

> **Примечание по безопасности:** Участники с ролью `MEMBER` видят аналитику только по своим записям, а массив `teamWorkload` для них возвращается пустым (`[]`).

**Ответ `200 OK`:**
```json
{
  "summary": {
    "totalSeconds": 28800,
    "totalEntriesCount": 12,
    "averageSecondsPerActiveDay": 14400,
    "activeMembersCount": 3,
    "totalMembersCount": 5
  },
  "timeline": [
    {
      "date": "2026-08-30",
      "totalSeconds": 14400,
      "projectBreakdown": [
        {
          "projectId": 10,
          "projectName": "Mobile Banking App",
          "seconds": 10800
        },
        {
          "projectId": null,
          "projectName": null,
          "seconds": 3600
        }
      ]
    }
  ],
  "cumulative": [
    {
      "date": "2026-08-30",
      "cumulativeSeconds": 14400
    },
    {
      "date": "2026-08-31",
      "cumulativeSeconds": 28800
    }
  ],
  "projectTrends": [
    {
      "projectId": 10,
      "projectName": "Mobile Banking App",
      "points": [
        {
          "date": "2026-08-30",
          "seconds": 10800
        },
        {
          "date": "2026-08-31",
          "seconds": 7200
        }
      ]
    }
  ],
  "projectShares": [
    {
      "projectId": 10,
      "projectName": "Mobile Banking App",
      "totalSeconds": 18000,
      "percentage": 62.5
    }
  ],
  "heatmap": [
    {
      "dayOfWeek": 1,
      "hour": 9,
      "seconds": 3600
    }
  ],
  "workSchedule": [
    {
      "date": "2026-08-31",
      "earliestStart": "2026-08-31T09:00:00Z",
      "latestEnd": "2026-08-31T18:00:00Z",
      "totalSeconds": 14400
    }
  ],
  "topTimeEaters": [
    {
      "timeEntryId": 101,
      "description": "Разработка API авторизации",
      "projectId": 10,
      "projectName": "Mobile Banking App",
      "userId": 1,
      "userEmail": "boss@agency.com",
      "durationSeconds": 14400
    }
  ],
  "teamWorkload": [
    {
      "userId": 1,
      "userEmail": "boss@agency.com",
      "totalSeconds": 18000,
      "percentage": 62.5
    },
    {
      "userId": 7,
      "userEmail": "colleague@agency.com",
      "totalSeconds": 10800,
      "percentage": 37.5
    }
  ]
}
```

---

## 9. Мониторинг Активности Команды (`/api/v1/team-activity`)

> Все запросы требуют заголовок: `X-Workspace-Id: <ID>`.  
> Доступен только для ролей **`OWNER`** и **`ADMIN`**.

### 9.1. Получить активность команды за сегодня в реальном времени
Возвращает текущие статусы всех участников пространства (включая активный таймер и последнюю завершенную задачу), 24-часовой пульс команды и доли проектов за текущие сутки.

* **GET** `/api/v1/team-activity`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`
* **Query-параметры:**
  * `tz` *(опциональный, default: `UTC`)*: Часовой пояс клиента для определения границ текущих суток.
  * `userId` *(опциональный)*: Фильтр по ID сотрудника.
  * `projectId` *(опциональный)*: Фильтр по ID проекта.

**Ответ `200 OK`:**
```json
{
  "summary": {
    "totalMembersCount": 2,
    "activeMembersCount": 1,
    "totalTrackedTodaySeconds": 16200
  },
  "hourlyPulse": [
    {
      "hour": 10,
      "totalSeconds": 3600,
      "activeUsersCount": 1
    },
    {
      "hour": 11,
      "totalSeconds": 7200,
      "activeUsersCount": 2
    }
  ],
  "projectShare": [
    {
      "projectId": 10,
      "projectName": "Mobile Banking App",
      "totalSeconds": 12600,
      "percentage": 77.78
    }
  ],
  "members": [
    {
      "userId": 1,
      "email": "boss@agency.com",
      "role": "OWNER",
      "isActive": true,
      "todayTrackedSeconds": 12600,
      "currentTimer": {
        "timeEntryId": 105,
        "projectId": 10,
        "projectName": "Mobile Banking App",
        "description": "Code review пулл-реквестов",
        "startTime": "2026-08-31T14:00:00Z"
      },
      "lastCompletedEntry": null
    },
    {
      "userId": 7,
      "email": "colleague@agency.com",
      "role": "MEMBER",
      "isActive": false,
      "todayTrackedSeconds": 3600,
      "currentTimer": null,
      "lastCompletedEntry": {
        "timeEntryId": 103,
        "projectId": 11,
        "projectName": "Landing Page",
        "description": "Верстка главной страницы",
        "durationSeconds": 3600,
        "endTime": "2026-08-31T12:00:00Z"
      }
    }
  ]
}
```

---

## 10. Динамические Отчеты и Экспорт (`/api/v1/reports`)

> Все запросы требуют заголовок: `X-Workspace-Id: <ID>`.

### 10.1. Построить динамический сводный отчет (Composite Tree)
Формирует вложенное N-уровневое дерево группировки по переданной цепочке измерений `groupBy`.

* **POST** `/api/v1/reports/summary`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`

**Доступные измерения для `groupBy` (`ReportDimension`):**
* `PROJECT` — Группировка по проекту.
* `USER` — Группировка по сотруднику (email/ID).
* `DATE` — Группировка по календарному дню (в часовом поясе клиента).
* `DESCRIPTION` — Группировка по описанию / названию задачи.

**Тело запроса:**
```json
{
  "from": "2026-08-01T00:00:00Z",
  "to": "2026-09-01T00:00:00Z",
  "tz": "Europe/Moscow",
  "projectIds": [10, 11],
  "userIds": [1, 7],
  "includeWithoutProject": true,
  "searchQuery": "API",
  "groupBy": ["PROJECT", "USER", "DATE"]
}
```

**Ответ `200 OK`:**
```json
{
  "grandTotalSeconds": 25200,
  "totalEntriesCount": 6,
  "roots": [
    {
      "dimension": "PROJECT",
      "id": 10,
      "label": "Mobile Banking App",
      "totalDurationSeconds": 18000,
      "percentage": 71.43,
      "entriesCount": 4,
      "children": [
        {
          "dimension": "USER",
          "id": 1,
          "label": "boss@agency.com",
          "totalDurationSeconds": 18000,
          "percentage": 100.0,
          "entriesCount": 4,
          "children": [
            {
              "dimension": "DATE",
              "id": null,
              "label": "2026-08-31",
              "totalDurationSeconds": 18000,
              "percentage": 100.0,
              "entriesCount": 4,
              "children": []
            }
          ]
        }
      ]
    }
  ]
}
```

---

### 10.2. Экспортировать отчет в Excel (.xlsx)
Генерирует бинарный Excel-файл со стилизованными заголовками, автоподбором ширины столбцов и отформатированными полями продолжительности (в `HH:mm:ss` и десятичных часах).

* **POST** `/api/v1/reports/export/excel`
* **Заголовки:** `Authorization: Bearer <token>`, `X-Workspace-Id: 2`, `Content-Type: application/json`
* **Тело запроса:** *(аналогично `POST /api/v1/reports/summary`)*:
```json
{
  "from": "2026-08-01T00:00:00Z",
  "to": "2026-09-01T00:00:00Z",
  "tz": "Europe/Moscow",
  "projectIds": [10],
  "groupBy": ["PROJECT"]
}
```

**Ответ `200 OK`:**
* **Headers:**
  * `Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`
  * `Content-Disposition: attachment; filename="time-entries-report.xlsx"`
* **Body:** Бинарный поток данных файла `.xlsx`.

---

## 11. Сводная таблица кодов ошибок (Error Codes)

| Код ошибки | HTTP Статус | Описание |
| :--- | :---: | :--- |
| `WORKSPACE_HEADER_MISSING` | `400` | Не передан обязательный заголовок `X-Workspace-Id`. |
| `WORKSPACE_HEADER_INVALID` | `400` | Заголовок `X-Workspace-Id` содержит нечисловое значение. |
| `WORKSPACE_PERSONAL_EDIT_FORBIDDEN` | `400` | Попытка переименовать или передать права на личное пространство (`Personal`). |
| `WORKSPACE_PERSONAL_DELETE_FORBIDDEN` | `400` | Попытка удалить личное пространство (`Personal`). |
| `WORKSPACE_PERSONAL_ADD_MEMBER_FORBIDDEN` | `400` | Попытка добавить участника в личное пространство (`Personal`). |
| `INVALID_TIME_RANGE` | `400` | Время окончания `to`/`endTime` раньше или равно началу `from`/`startTime`. |
| `TIMER_NO_ACTIVE` | `400` | Попытка остановить таймер, когда нет активного. |
| `VALIDATION_FAILED` | `400` | Ошибки валидации входного DTO (пустые обязательные поля, дубликаты в `groupBy` и т.д.). |
| `BAD_CREDENTIALS` | `401` | Неверный логин или пароль. |
| `JWT_INVALID` | `401` | Невалидный или просроченный токен авторизации. |
| `ACCESS_DENIED` | `403` | Недостаточно прав (например, `MEMBER` запрашивает активность команды или чужие часы). |
| `NOT_A_WORKSPACE_MEMBER` | `403` | Пользователь не состоит в указанном воркспейсе. |
| `CANNOT_REMOVE_OWNER` | `400` / `403` | Попытка удалить владельца из организации. |
| `USER_NOT_FOUND` | `404` | Пользователь не найден. |
| `WORKSPACE_NOT_FOUND` | `404` | Воркспейс не найден. |
| `PROJECT_NOT_FOUND` | `404` | Проект не найден в текущем воркспейсе. |
| `TIME_ENTRY_NOT_FOUND` | `404` | Запись времени не найдена. |
| `MEMBER_NOT_FOUND` | `404` | Участник не найден в текущем воркспейсе. |
| `USER_ALREADY_EXISTS` | `409` | Регистрация на уже занятый email. |
| `PROJECT_NAME_TAKEN` | `409` | Проект с таким именем уже существует в воркспейсе. |
| `MEMBER_ALREADY_EXISTS` | `409` | Пользователь уже состоит в этом воркспейсе. |
| `TIMER_ALREADY_RUNNING` | `409` | У пользователя уже запущен активный таймер. |
| `INTERNAL_SERVER_ERROR` | `500` | Непредвиденная внутренняя ошибка сервера. |