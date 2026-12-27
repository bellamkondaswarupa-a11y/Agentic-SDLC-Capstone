# Employee Management REST API

A local-only Spring Boot REST API for an HR administrator to create, retrieve,
update, and permanently delete employee records. The project demonstrates an
approval-gated, agent-assisted software development lifecycle (SDLC), from
approved requirements and architecture through implementation, automated
verification, performance testing, and handoff.

## Objectives and scope

- Implement the approved employee CRUD and pagination contract.
- Keep HTTP, business logic, and persistence separated using
  Controller -> Service -> Repository -> H2.
- Validate requests and return consistent JSON errors without exposing
  sensitive employee data in logs.
- Verify behavior with JUnit 5, REST Assured, JaCoCo, and JMeter.
- Run locally on `127.0.0.1:8080`; remote deployment and authentication are
  outside the approved scope.

## Agentic SDLC approach

Work follows the approved artifacts in order: requirements, architecture,
design review, and implementation plan. Copilot agents and reusable prompts
support requirements analysis, architecture, implementation, review, and
verification. A human approves each milestone before implementation begins.
Automated tests, coverage enforcement, and a separate performance workflow
provide evidence for milestone review. Agents do not replace human approval.

### Copilot project assets

| Area | Repository assets |
|---|---|
| Agents | `.github/agents/` contains architect, requirements, implementation, reviewer, and tester roles. |
| Prompts | `.github/prompts/` contains architecture, requirements, implementation, review, and verification prompts. |
| Instructions | `.github/copilot-instructions.md` defines project-wide rules; `.github/instructions/` contains Java and testing guidance. |
| Skills | `.github/skills/` contains API-testing and code-review guidance. |
| Hooks | `.github/hooks/` contains the human approval gate and Maven validation hook configuration/scripts. |
| Workflows | `.github/workflows/` contains CI and performance automation. |

The approval marker in `.github/approvals/ACTIVE_MILESTONE.md` is human-managed;
agents must not create or change it.

## Technology

- Java 21
- Spring Boot 3.5.16, Spring MVC, Bean Validation, and Spring Data JPA
- Maven Wrapper
- H2 in-memory database
- JUnit 5 and REST Assured
- JaCoCo line coverage
- Apache JMeter
- GitHub Actions

## Project structure

```text
.github/
  agents/                 Copilot agent role definitions
  approvals/              Human-managed milestone approval
  hooks/                  Approval and Maven validation hooks
  instructions/            Project and file-specific guidance
  prompts/                 Reusable SDLC prompts
  skills/                  API testing and code review skills
  workflows/               CI and performance workflows
src/
  main/
    java/com/example/employees/
      employee/
        controller/        HTTP endpoints
        dto/               Request and response contracts
        entity/            JPA persistence model
        exception/         Domain errors and centralized handling
        repository/        Spring Data JPA access
        service/           Employee use cases
        validation/        ID and pagination validation
    resources/              Local runtime configuration
  test/
    java/                   Unit, persistence, and REST Assured tests
    resources/               Test-profile configuration
performance/
  employee-api.jmx          JMeter load plan
  README.md                 Performance test instructions
pom.xml
mvnw, mvnw.cmd
```

## Local setup and running

Prerequisites: Java 21 and the repository's Maven Wrapper. No external database
or service is needed.

From the repository root, build and run the complete verification suite:

```powershell
.\mvnw.cmd clean verify
```

On Linux or macOS:

```sh
./mvnw clean verify
```

Start the API on its configured loopback address and port:

```powershell
.\mvnw.cmd spring-boot:run
```

The service is available at `http://127.0.0.1:8080`. It uses an in-memory H2
database (`employees`); data is not retained after the application process
stops. Tests activate the isolated `test` profile and use the
`employees_test` database.

## Employee REST API

All endpoints use JSON request/response bodies except successful `DELETE`,
which returns `204 No Content` with no body.

| Method | Endpoint | Success | Description |
|---|---|---:|---|
| `POST` | `/api/employees` | `201 Created` | Create an employee; the server generates the ID. |
| `GET` | `/api/employees?page=0&size=10` | `200 OK` | List employees with pagination. |
| `GET` | `/api/employees/{id}` | `200 OK` | Retrieve one employee. |
| `PUT` | `/api/employees/{id}` | `200 OK` | Fully replace an employee's mutable fields. |
| `DELETE` | `/api/employees/{id}` | `204 No Content` | Permanently delete an employee. |

`GET /api/employees` defaults to page `0` and size `10`; the maximum page size
is `100`. Its response includes `content`, `page`, `size`, `totalElements`, and
`totalPages`. An empty or out-of-range page returns `200 OK` with empty
`content`.

### Example: create an employee

```powershell
curl.exe -i -X POST http://127.0.0.1:8080/api/employees `
  -H "Content-Type: application/json" `
  -d '{"name":"Jordan Example","email":"jordan.example@example.test","department":"Engineering","salary":85000.00,"phone":"5551234567"}'
```

Example response (`201 Created`):

```json
{
  "id": 1,
  "name": "Jordan Example",
  "email": "jordan.example@example.test",
  "department": "Engineering",
  "salary": 85000.00,
  "phone": "5551234567"
}
```

### Example: list and retrieve

```powershell
curl.exe "http://127.0.0.1:8080/api/employees?page=0&size=10"
curl.exe http://127.0.0.1:8080/api/employees/1
```

Example page response:

```json
{
  "content": [
    {
      "id": 1,
      "name": "Jordan Example",
      "email": "jordan.example@example.test",
      "department": "Engineering",
      "salary": 85000.00,
      "phone": "5551234567"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

### Example: update and delete

```powershell
curl.exe -i -X PUT http://127.0.0.1:8080/api/employees/1 `
  -H "Content-Type: application/json" `
  -d '{"name":"Jordan Example","email":"jordan.example@example.test","department":"Platform","salary":90000.00,"phone":"5551234567"}'

curl.exe -i -X DELETE http://127.0.0.1:8080/api/employees/1
```

The update returns `200 OK` with the updated employee. Delete returns
`204 No Content` with an empty body; a subsequent GET returns `404 Not Found`.

## Validation and error handling

Create and update requests require a name (2-100 characters), valid unique
email, department (up to 50 characters), and positive salary. Salary supports
up to 13 integer digits and 2 fractional digits. Phone is optional and, when
provided, must contain exactly 10 digits. Email is canonicalized to lowercase
for uniqueness. IDs are generated by the server and are not accepted in
create/update request bodies.

Invalid request data, malformed IDs, and invalid pagination values return
`400 Bad Request`; a valid but missing employee returns `404 Not Found`;
duplicate email returns `409 Conflict`. Errors use a centralized JSON shape:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "A clear validation or request error",
  "timestamp": "2026-12-27T10:00:00Z"
}
```

Unexpected errors return a generic `500 Internal Server Error`. The service
does not log request bodies or sensitive employee fields.

## Tests and coverage

Run all unit and integration tests, package the application, and enforce the
JaCoCo coverage gate with:

```powershell
.\mvnw.cmd clean verify
```

The JUnit 5 unit and persistence tests run with Surefire. REST Assured HTTP
integration tests run with Failsafe against the isolated test H2 database.
JaCoCo aggregates line coverage and Maven verification fails below the
approved 80% minimum.

**Latest reported verification:** 53 tests passed and 97% line coverage.
Reports are generated under `target/surefire-reports/`,
`target/failsafe-reports/`, and `target/site/jacoco/`.

## JMeter performance testing

The JMeter plan targets the local API and exercises employee create, retrieve,
list, update, and delete flows. The approved workload is 20 concurrent users,
a 30-second ramp-up, and five minutes of steady-state load. The p95 threshold
is strict: it must be **below 2,000 ms**.

The latest reported performance result was:

- 23,843 steady-state API requests
- 0 failed API requests
- p95 response time: 3 ms
- 20 concurrent users for five minutes

See [performance/README.md](performance/README.md) for JMeter prerequisites,
commands, reports, and the independent p95 gate. JMeter is separate from the
per-commit CI test suite.

## GitHub Actions workflows

- [CI workflow](.github/workflows/ci.yml) runs on pushes and pull requests,
  sets up Java 21, runs `./mvnw --batch-mode clean verify`, and uploads test,
  coverage, and application artifacts.
- [Performance verification workflow](.github/workflows/performance-verification.yml)
  is manually dispatched. It builds and starts the API on loopback, runs the
  JMeter plan, evaluates workload completeness, failures, and p95, and uploads
  performance evidence.
- [Performance workflow](.github/workflows/performance.yml) is also a
  manually dispatched JMeter workflow in this repository.

The latest reported CI and performance workflow runs both passed. These
workflows do not deploy the application; there is no remote CD target in the
approved scope.

## Human approval milestones

Each milestone requires explicit human approval before its work begins.

| Milestone | Scope |
|---|---|
| M0 - Build foundation | TASK-001 to TASK-003: Java/Maven application bootstrap and local H2 runtime. |
| M1 - Domain and persistence | TASK-004 to TASK-008: employee model, DTOs, validation, errors, and repository. |
| M2 - Working REST API | TASK-009 to TASK-011: service behavior, pagination, and API endpoints. |
| M3 - Functional quality | TASK-012 to TASK-014: unit/integration tests and coverage enforcement. |
| M4 - Performance and automation | TASK-015 to TASK-017: JMeter plan and GitHub Actions workflows. |
| M5 - Handoff and acceptance | TASK-018 to TASK-019: project documentation and final acceptance review. |

The human reviewer maintains the active marker at
`.github/approvals/ACTIVE_MILESTONE.md`. Do not proceed to the next milestone
without its approval.

## Known limitations

- The API has no authentication or authorization and is intended for local,
  trusted use only. Keep it bound to `127.0.0.1`; do not expose it to an
  untrusted network.
- H2 data is in-memory and is lost when the application stops.
- PATCH, search/filter operations, employee history, and remote deployment are
  not part of the approved scope.
- H2 and runner-specific JMeter measurements do not establish production
  database behavior or production capacity. Re-evaluate before any broader
  deployment or database change.
