# Support Task System — Onion Architecture

Spring Boot 4.0.1 + Spring Data JPA + H2, structured in concentric rings, each
depending only inward.

## Rings (innermost → outermost)

```
com.example.supporttask.onion
├── domain
│   ├── model           SupportTask, TaskStatus, Priority   (ring 1: pure domain model)
│   ├── service           TaskTransitionPolicy                (ring 2: domain services - business rules, still framework-free)
│   ├── repository       TaskRepository interface             (contract OWNED by the domain, implemented outside)
│   └── exception
├── application
│   ├── service            TaskApplicationService (+Impl)     (ring 3: orchestrates domain model/services, uses @Service)
│   └── dto                  TaskDto, CreateTaskCommand
└── infrastructure
    ├── persistence          TaskJpaEntity, Spring Data repo, TaskRepositoryImpl (ring 4: implements domain.repository.TaskRepository)
    └── web                    TaskController, request DTOs, GlobalExceptionHandler (ring 4: UI/API)
```

**Dependency rule:** every arrow points inward. `domain.model` and `domain.service`
have zero imports from Spring or JPA. `domain.repository` defines the persistence
contract but does not implement it — `infrastructure.persistence` does, satisfying
the Dependency Inversion Principle that onion architecture is built around.
`infrastructure.web` never touches JPA entities; it only talks to `TaskApplicationService`
and works exclusively with DTOs.

## Run it

```bash
mvn spring-boot:run
```

App starts on **http://localhost:8082**. H2 console at `/h2-console`.

## Import into Eclipse

`File → Import → Maven → Existing Maven Projects`, select this folder, Finish.
Requires the M2E plugin and an internet connection for the first dependency download.

## API

1. Create task
curl -X POST "http://localhost:8082/api/v1/tasks" ^
  -H "Content-Type: application/json" ^
  -d "{\"title\":\"Implement payment service\",\"description\":\"Develop payment processing API\",\"priority\":\"HIGH\",\"assignee\":\"ramana\"}"
  
2. List all tasks
curl -X GET "http://localhost:8082/api/v1/tasks"

3. Get task
curl -X GET "http://localhost:8082/api/v1/tasks/<task-id>"

4. Change status
curl -X PATCH "http://localhost:8082/api/v1/tasks/<task-id>/status" ^
  -H "Content-Type: application/json" ^
  -d "{\"status\":\"IN_PROGRESS\"}"
  
5. Reassign task
curl -X PATCH "http://localhost:8082/api/v1/tasks/<task-id>/assignee" ^
  -H "Content-Type: application/json" ^
  -d "{\"assignee\":\"john\"}"
  
6. Delete task
curl -X DELETE "http://localhost:8082/api/v1/tasks/<task-id>"



`priority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
`status`: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED` (illegal transitions, validated
by `TaskTransitionPolicy`, return `400`).
