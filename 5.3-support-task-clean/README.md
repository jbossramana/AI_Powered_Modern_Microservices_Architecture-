# Support Task System — Clean Architecture (Uncle Bob)

Spring Boot 4.0.1 + Spring Data JPA + H2, structured as the four classic
concentric circles: Entities → Use Cases → Interface Adapters → Frameworks & Drivers.

## Layout

```
com.example.supporttask.clean
├── entities                          Circle 1: SupportTask, TaskStatus, Priority — enterprise business rules, zero framework code
├── usecases
│   ├── port.in                        Input boundaries (interfaces): CreateTaskInputBoundary, GetTaskInputBoundary, ...
│   ├── port.out                       Output boundary: TaskRepositoryGateway (interface, no implementation here)
│   ├── model                          Request/response models local to the use-case layer
│   └── interactor                      Circle 2: CreateTaskInteractor, ... — plain Java, implement the input boundaries
├── interfaceadapters
│   ├── controller                      TaskController — translates HTTP → request models, calls input boundaries
│   ├── presenter                        TaskPresenter — converts response models → view models
│   ├── gateway                          TaskRepositoryGatewayImpl — implements usecases.port.out.TaskRepositoryGateway using JPA
│   └── dto                                Circle 3: TaskViewModel, request DTOs, ApiError
└── frameworks
    ├── persistence                    Circle 4: TaskJpaEntity, SpringDataTaskJpaRepository — pure DB/ORM detail
    └── config                           UseCaseConfig — composition root; the only place Spring wires interactors/gateway as beans
```

**Dependency rule:** source-code dependencies point only inward. `entities` depends on
nothing. `usecases` depends only on `entities`. `interfaceadapters` depends on `usecases`
(never the other way). `frameworks` sits outermost and depends on everything else.

A deliberate design choice here: **interactors and the gateway implementation are plain
Java classes with no Spring annotations** — proof they don't need Spring to function or
be unit tested. `UseCaseConfig` (in `frameworks.config`) is the single composition root
that wires them into Spring's `ApplicationContext` as beans, which is where Uncle Bob's
architecture says framework wiring belongs: at the outermost edge, not sprinkled through
the business logic.

## Run it

```bash
mvn spring-boot:run
```

App starts on **http://localhost:8083**. H2 console at `/h2-console`.

## Import into Eclipse

`File → Import → Maven → Existing Maven Projects`, select this folder, Finish.
Requires the M2E plugin and an internet connection for the first dependency download.

## API

| Method | Path                          | Body                                      | Purpose            |
|--------|-------------------------------|--------------------------------------------|--------------------|
| POST   | `/api/v1/tasks`                | `{title, description, priority, assignee}` | Create task        |
| GET    | `/api/v1/tasks`                | —                                           | List all tasks     |
| GET    | `/api/v1/tasks/{id}`           | —                                           | Get one task       |
| PATCH  | `/api/v1/tasks/{id}/status`    | `{status}`                                  | Change status      |
| PATCH  | `/api/v1/tasks/{id}/assignee`  | `{assignee}`                                | Reassign task      |
| DELETE | `/api/v1/tasks/{id}`           | —                                           | Delete task        |

`priority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
`status`: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED` (illegal transitions return `400`).

1. Create Task
curl -X POST http://localhost:8083/api/v1/tasks ^
-H "Content-Type: application/json" ^
-d "{\"title\":\"Printer offline\",\"description\":\"3rd floor printer not responding\",\"priority\":\"HIGH\",\"assignee\":\"jane.doe\"}"

2. List All Tasks
curl http://localhost:8083/api/v1/tasks

3. Get Task by ID
curl http://localhost:8083/api/v1/tasks/<task-id>

4. Change Status
curl -X PATCH http://localhost:8083/api/v1/tasks/<task-id>/status ^
-H "Content-Type: application/json" ^
-d "{\"status\":\"IN_PROGRESS\"}"

5. Reassign Task
curl -X PATCH http://localhost:8083/api/v1/tasks/<task-id>/assignee ^
-H "Content-Type: application/json" ^
-d "{\"assignee\":\"john.smith\"}"

6. Delete Task
curl -X DELETE http://localhost:8083/api/v1/tasks/<task-id>

## A note on transactions

Because interactors are intentionally framework-agnostic (no `@Transactional`), each
Spring Data JPA call is transactional on its own. For multi-step interactors that need a
single atomic transaction, the usual clean-architecture-compliant approach is to wrap the
call at the controller or via a transactional decorator around the input boundary bean in
`UseCaseConfig`, rather than annotating the interactor itself.
