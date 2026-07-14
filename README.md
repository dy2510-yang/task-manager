# Task Manager

A Java 17 Spring Boot application for managing tasks with a REST API, AI-powered task suggestions, a static web UI, and an in-memory H2 database.

## Project overview

This project provides:

- **REST CRUD API** for tasks (`/tasks`)
- **AI-powered task suggestion endpoint** (`/tasks/suggest`) with OpenAI-compatible chat completions when an API key is configured
- **Deterministic fallback mode** when no API key is set or when AI calls fail
- **Static web UI** served from `src/main/resources/static/index.html`
- **H2 in-memory database** for local development and tests
- **Bean Validation** and **global error handling** for consistent API errors
- **Automated tests** (unit, integration, and fallback/AI validation tests)

**Stack:** Spring Boot 4.0.6, Spring Web MVC, Spring Data JPA, Bean Validation, H2, Maven Wrapper.

---

## Runtime requirements

### You need

- **Java 17 JDK**
- **Internet access** for the first Maven Wrapper dependency download (subsequent runs can use cached dependencies)

### You do not need

- Local Maven installation (the project includes `mvnw` / `mvnw.cmd`)
- Node.js or npm (the UI is plain HTML/CSS/JavaScript with no build step)
- Docker
- External database
- IDE
- API key for default functionality (fallback mode works without one)

---

## Quick start

From the project root on Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Open the UI in your browser at:

**http://localhost:8080**

The application does not open a browser or GUI automatically.

---

## Run tests

```powershell
.\mvnw.cmd test
```

Tests use the `test` profile with an H2 in-memory database (`application-test.properties`). They do **not** require `TASKMANAGER_OPENAI_API_KEY` and do **not** call the real OpenAI API (the completion gateway is mocked in integration tests).

---

## Application URLs

| Resource | URL |
|----------|-----|
| Static UI | http://localhost:8080 |
| Task API | http://localhost:8080/tasks |
| AI suggestion API | http://localhost:8080/tasks/suggest |
| H2 console (dev) | http://localhost:8080/h2-console |

**H2 console connection (default `application.properties`):**

- JDBC URL: `jdbc:h2:mem:taskdb`
- Username: `sa`
- Password: *(empty)*

---

## AI behavior

### A. No API key configured

When `app.ai.api-key` is empty and `TASKMANAGER_OPENAI_API_KEY` is not set:

- The application starts normally
- CRUD and the UI work as expected
- `POST /tasks/suggest` uses **deterministic fallback** (`TaskSuggestionFallback` + `RelativeDateParser`)
- No external AI call is made
- This supports one-command reviewer execution without secrets

### B. `TASKMANAGER_OPENAI_API_KEY` configured

When a non-blank API key is provided via environment variable or local config:

```powershell
$env:TASKMANAGER_OPENAI_API_KEY = "your-key-here"
.\mvnw.cmd spring-boot:run
```

Alternatively, set `app.ai.api-key` in a local file such as `src/main/resources/application-local.properties` (not committed; see `.gitignore`).

- The backend calls the configured OpenAI-compatible API (`app.ai.api-url`, default `https://api.openai.com/v1/chat/completions`)
- Model is configured via `app.ai.model` (default `gpt-4o-mini`)
- The API key is **not** committed to the repository
- The API key is **not** exposed to the frontend
- Responses may vary depending on the AI model and provider

### C. Invalid key, quota issues, network failure, or provider errors

- The application does **not** crash
- `POST /tasks/suggest` falls back to deterministic fallback behavior
- Provider errors are **not** returned directly to the client
- The API key is **not** logged
- If the AI returns a `dueDate` before today, that response is rejected and fallback is used (no automatic “add one year” correction)

---

## API documentation

All endpoints are under `/tasks` (no `/api` prefix). Request and response bodies are JSON unless noted.

### POST /tasks

Create a task.

**Request**

```json
{
  "title": "Submit quarterly report",
  "description": "Gather numbers from finance",
  "dueDate": "2026-06-15",
  "priority": "HIGH",
  "status": "TODO"
}
```

| Field | Required | Notes |
|-------|----------|-------|
| `title` | Yes | Max 200 characters |
| `description` | No | Max 2000 characters |
| `dueDate` | No | ISO date `YYYY-MM-DD` |
| `priority` | No | Defaults to `MEDIUM` if omitted |
| `status` | No | Defaults to `TODO` if omitted |

**Response:** `201 Created`

```json
{
  "id": 1,
  "title": "Submit quarterly report",
  "description": "Gather numbers from finance",
  "dueDate": "2026-06-15",
  "priority": "HIGH",
  "status": "TODO",
  "createdAt": "2026-05-28T18:00:00Z",
  "updatedAt": "2026-05-28T18:00:00Z"
}
```

**Errors:** `400 Bad Request` for validation failures (e.g. blank `title`).

---

### GET /tasks

List all tasks.

**Response:** `200 OK` — JSON array of task objects (same shape as create response).

---

### GET /tasks/{id}

Get one task by ID.

**Response:** `200 OK` — single task object.

**Errors:** `404 Not Found` if the task does not exist.

---

### PUT /tasks/{id}

Update a task (full update of mutable fields).

**Request**

```json
{
  "title": "Submit quarterly report",
  "description": "Updated description",
  "dueDate": "2026-06-20",
  "priority": "MEDIUM",
  "status": "IN_PROGRESS"
}
```

| Field | Required | Notes |
|-------|----------|-------|
| `title` | Yes | Max 200 characters |
| `description` | No | Max 2000 characters |
| `dueDate` | No | ISO date or `null` |
| `priority` | Yes | `LOW`, `MEDIUM`, or `HIGH` |
| `status` | Yes | `TODO`, `IN_PROGRESS`, or `DONE` |

**Response:** `200 OK` — updated task object.

**Errors:** `400 Bad Request` for validation failures; `404 Not Found` if the task does not exist.

---

### DELETE /tasks/{id}

Delete a task.

**Response:** `204 No Content` (empty body).

**Errors:** `404 Not Found` if the task does not exist.

---

### POST /tasks/suggest

Suggest a task from natural language.

**Request**

```json
{
  "text": "remind me to submit the quarterly report before Friday"
}
```

| Field | Required | Notes |
|-------|----------|-------|
| `text` | Yes | Max 2000 characters |

**Response:** `200 OK`

```json
{
  "title": "Submit quarterly report",
  "description": "remind me to submit the quarterly report before Friday",
  "dueDate": "2026-05-29",
  "priority": "MEDIUM",
  "status": "TODO"
}
```

`dueDate` may be `null` when no date can be inferred (AI mode). Fallback mode typically returns a deterministic date.

**Errors:** `400 Bad Request` if `text` is blank or missing.

---

## Task data model

### Task fields (API response)

| Field | Type | Description |
|-------|------|-------------|
| `id` | number | Generated primary key |
| `title` | string | Task title |
| `description` | string | Optional description |
| `dueDate` | string (`YYYY-MM-DD`) or null | Due date |
| `priority` | enum | Task priority |
| `status` | enum | Task status |
| `createdAt` | string (ISO-8601 instant) | Creation timestamp |
| `updatedAt` | string (ISO-8601 instant) | Last update timestamp |

### Enum values

**Priority:** `LOW`, `MEDIUM`, `HIGH`

**Status:** `TODO`, `IN_PROGRESS`, `DONE`

---

## Error handling

Errors return a JSON object with a single `message` field:

```json
{
  "message": "..."
}
```

### 400 — validation error

Example (missing title on create):

```json
{
  "message": "title: must not be blank"
}
```

Multiple field errors are joined with `"; "` (e.g. `title: must not be blank; priority: must not be null`).

Malformed JSON bodies return:

```json
{
  "message": "Invalid request body"
}
```

### 404 — task not found

```json
{
  "message": "Task not found with id: 999"
}
```

---

## Manual testing (PowerShell)

Replace `$base` and task IDs as needed after creating tasks.

```powershell
$base = "http://localhost:8080"
```

**Create a task**

```powershell
Invoke-RestMethod -Method Post -Uri "$base/tasks" -ContentType "application/json" -Body (@{
  title = "Write documentation"
  description = "Complete README"
  dueDate = "2026-06-01"
  priority = "HIGH"
  status = "TODO"
} | ConvertTo-Json)
```

**Get all tasks**

```powershell
Invoke-RestMethod -Method Get -Uri "$base/tasks"
```

**Get one task**

```powershell
Invoke-RestMethod -Method Get -Uri "$base/tasks/1"
```

**Update a task**

```powershell
Invoke-RestMethod -Method Put -Uri "$base/tasks/1" -ContentType "application/json" -Body (@{
  title = "Write documentation"
  description = "README complete"
  dueDate = "2026-06-05"
  priority = "MEDIUM"
  status = "IN_PROGRESS"
} | ConvertTo-Json)
```

**Delete a task**

```powershell
Invoke-RestMethod -Method Delete -Uri "$base/tasks/1"
```

**Suggest a task**

```powershell
Invoke-RestMethod -Method Post -Uri "$base/tasks/suggest" -ContentType "application/json" -Body (@{
  text = "Thanksgiving party"
} | ConvertTo-Json)
```

---

## Project structure

```
taskmanager/
├── pom.xml
├── mvnw / mvnw.cmd
├── src/main/java/com/example/taskmanager/
│   ├── TaskmanagerApplication.java
│   ├── config/           # AI properties and RestClient configuration
│   ├── controller/       # REST controllers (TaskController)
│   ├── dto/              # Request/response records and TaskMapper
│   ├── exception/        # GlobalExceptionHandler, ApiError, TaskNotFoundException
│   ├── model/            # Task entity, TaskPriority, TaskStatus
│   ├── repository/       # TaskRepository (Spring Data JPA)
│   └── service/          # TaskService, TaskSuggestionService, fallback and AI helpers
├── src/main/resources/
│   ├── application.properties
│   └── static/
│       └── index.html    # Single-page UI
└── src/test/
    ├── resources/
    │   └── application-test.properties
    └── java/com/example/taskmanager/
        ├── TaskmanagerApplicationTests.java
        ├── controller/
        │   └── TaskControllerIntegrationTest.java
        └── service/
            ├── TaskServiceTest.java
            ├── TaskSuggestionServiceTest.java
            ├── RelativeDateParserTest.java
            └── AiSuggestionPromptsTest.java
```

---

## Design notes

- **Layered architecture:** controllers delegate to services; persistence goes through `TaskRepository`.
- **DTOs:** API uses request/response records instead of exposing JPA entities directly.
- **H2:** in-memory database for local runs and automated tests; schema managed via JPA (`ddl-auto=update` in dev, `create-drop` in tests).
- **Validation:** Jakarta Bean Validation on request DTOs; errors handled centrally by `GlobalExceptionHandler`.
- **AI endpoint:** implemented server-side so API keys never reach the browser.
- **Fallback:** deterministic parsing for no-key mode and when AI is unavailable; supports relative dates, weekdays, and common US holidays.
- **Tests:** mock the OpenAI gateway in integration tests; no real external AI calls during `.\mvnw.cmd test`.

---

## Security notes

- No API key is committed to the repository.
- API keys are read from the `TASKMANAGER_OPENAI_API_KEY` environment variable or `app.ai.api-key` in local configuration.
- The frontend never receives or stores the API key.
- Local secret files (`.env`, `application-local.properties`, `src/main/resources/application-local.properties`) are listed in `.gitignore` and should not be committed.

---

## AI-assisted development note

AI tools were used to assist with planning, implementation, debugging, testing, UI, and documentation. Generated output was reviewed, tested, and refined before submission.
