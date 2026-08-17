# Support Task System — Hexagonal Architecture (Ports & Adapters)

Spring Boot 4.0.1 + Spring Data JPA + H2, structured as a hexagon: a framework-free
domain/application core in the middle, with adapters plugged into it through ports.

## Package layout

```
com.example.supporttask.hexagonal
├── domain
│   ├── model            SupportTask, TaskStatus, Priority  (plain Java, no annotations)
│   └── exception         TaskNotFoundException, InvalidTaskStateException
├── application
│   ├── port.in            Inbound ports (use case interfaces): CreateTaskUseCase, GetTaskUseCase, ...
│   ├── port.out           Outbound port: TaskRepositoryPort (interface the core needs, not implements)
│   └── service             TaskService — implements every inbound port, depends only on the outbound port
└── adapter
    ├── in.web              Driving adapter: TaskController, DTOs, GlobalExceptionHandler
    └── out.persistence     Driven adapter: TaskJpaEntity, Spring Data repo, TaskPersistenceAdapter (implements TaskRepositoryPort)
```

**Dependency rule:** `domain` knows nothing about `application` or `adapter`. `application`
knows the domain and its own port interfaces, but never a concrete adapter class. Both
adapters depend inward on the application's ports — never the reverse. Swapping H2/JPA for
MongoDB, or REST for a CLI, only touches the relevant adapter package.

## Run it

```bash
mvn spring-boot:run
```

App starts on **http://localhost:8081**. H2 console at `/h2-console` (JDBC URL `jdbc:h2:mem:supporttaskdb`).

## Import into Eclipse

`File → Import → Maven → Existing Maven Projects`, select this folder, Finish.
(Requires the M2E plugin, bundled with Eclipse IDE for Java EE / Enterprise Java Developers.)
An internet connection is needed the first time so Maven can download dependencies.

## API

1. Create task
curl -X POST "http://localhost:8081/api/v1/tasks" ^
  -H "Content-Type: application/json" ^
  -d "{\"title\":\"Implement payment service\",\"description\":\"Develop payment processing API\",\"priority\":\"HIGH\",\"assignee\":\"ramana\"}"
  
2. List all tasks
curl -X GET "http://localhost:8081/api/v1/tasks"

3. Get task
curl -X GET "http://localhost:8081/api/v1/tasks/<task-id>"

4. Change status
curl -X PATCH "http://localhost:8081/api/v1/tasks/<task-id>/status" ^
  -H "Content-Type: application/json" ^
  -d "{\"status\":\"IN_PROGRESS\"}"
  
5. Reassign task
curl -X PATCH "http://localhost:8081/api/v1/tasks/<task-id>/assignee" ^
  -H "Content-Type: application/json" ^
  -d "{\"assignee\":\"john\"}"
  
6. Delete task
curl -X DELETE "http://localhost:8081/api/v1/tasks/<task-id>"


`priority`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
`status`: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED` (illegal transitions return `400`).

### Example

curl -X POST http://localhost:8081/api/v1/tasks ^
-H "Content-Type: application/json" ^
-d "{\"title\":\"Printer offline\",\"description\":\"3rd floor printer not responding\",\"priority\":\"HIGH\",\"assignee\":\"jane.doe\"}"
