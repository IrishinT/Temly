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

* **Глобальные эндпоинты (заголовок `X-Workspace-Id` НЕ нужен):**
    * `/api/v1/auth/**` (регистрация, логин, профиль)
    * `/api/v1/workspaces/**` (создание, переименование, список организаций)
* **Изолированные эндпоинты (заголовок `X-Workspace-Id` ОБЯЗАТЕЛЕН):**
    * `/api/v1/members/**` (управление командой)
    * `/api/v1/projects/**` (проекты)
    * `/api/v1/timer/**` (таймер и записи времени)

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

## 8. Сводная таблица кодов ошибок (Error Codes)

| Код ошибки | HTTP Статус | Описание |
| :--- | :---: | :--- |
| `WORKSPACE_HEADER_MISSING` | `400` | Не передан обязательный заголовок `X-Workspace-Id`. |
| `WORKSPACE_HEADER_INVALID` | `400` | Заголовок `X-Workspace-Id` содержит не число. |
| `WORKSPACE_PERSONAL_EDIT_FORBIDDEN` | `400` | Попытка переименовать или передать `Personal` спейс. |
| `WORKSPACE_PERSONAL_DELETE_FORBIDDEN` | `400` | Попытка удалить `Personal` спейс. |
| `WORKSPACE_PERSONAL_ADD_MEMBER_FORBIDDEN` | `400` | Попытка добавить участника в `Personal` спейс. |
| `INVALID_TIME_RANGE` | `400` | `endTime` раньше или равен `startTime`. |
| `TIMER_NO_ACTIVE` | `400` | Попытка остановить таймер, когда нет активного. |
| `VALIDATION_FAILED` | `400` | Ошибки валидации входного DTO (например, пустой email). |
| `BAD_CREDENTIALS` | `401` | Неверный логин или пароль. |
| `JWT_INVALID` | `401` | Невалидный или просроченный токен авторизации. |
| `ACCESS_DENIED` | `403` | Недостаточно прав (например, `MEMBER` пытается удалить проект). |
| `NOT_A_WORKSPACE_MEMBER` | `403` | Пользователь не состоит в указанном воркспейсе. |
| `CANNOT_REMOVE_OWNER` | `400` / `403` | Попытка удалить владельца из организации. |
| `USER_NOT_FOUND` | `404` | Пользователь не найден. |
| `WORKSPACE_NOT_FOUND` | `404` | Воркспейс не найден. |
| `PROJECT_NOT_FOUND` | `404` | Проект не найден в текущем воркспейсе. |
| `TIME_ENTRY_NOT_FOUND` | `404` | Запись времени не найдена. |
| `MEMBER_NOT_FOUND` | `404` | Участник не найден в текущем воркспейсе. |
| `USER_ALREADY_EXISTS` | `409` | Регистрация на уже занятый email. |
| `PROJECT_NAME_TAKEN` | `409` | Проект с таким именем уже есть в воркспейсе. |
| `MEMBER_ALREADY_EXISTS` | `409` | Пользователь уже состоит в этом воркспейсе. |
| `TIMER_ALREADY_RUNNING` | `409` | Таймер уже запущен. |
| `INTERNAL_SERVER_ERROR` | `500` | Непредвиденная ошибка сервера. |