# Employee Management REST API - Implementation Plan

**Status:** APPROVED - implementation remains gated by human sign-off before each milestone  
**Baseline:** Approved `requirements.md`, `architecture.md`, and `design-review.md`  
**Scope:** Planning only. No application code is included in this plan.

## 1. Planning Assumptions

- Base package: `com.example.employees` (adjust once the Maven group ID is confirmed).
- Runtime: Java 21 LTS, Spring Boot 3.5.16, Maven, local H2, bound to `127.0.0.1:8080`.
- Employee salary: `BigDecimal`, persisted as `DECIMAL(15,2)`; reject non-positive values, more than 13 integer digits, or more than 2 fractional digits.
- Email is canonicalized to lowercase before comparison and storage; database uniqueness applies to the canonical value.
- JMeter test: 20 concurrent users, 30-second ramp-up, 5-minute steady state, p95 response time strictly below 2 seconds.
- No remote deployment, authentication, or authorization is included.
- JaCoCo enforces at least 80% aggregate production-code line coverage; Maven verification fails below the threshold.
- Unit tests and REST Assured integration tests run automatically in GitHub Actions on pushes and pull requests.
- JMeter runs manually or through a separate performance workflow; it does not extend the per-commit CI job.
- Human approval is required before work starts on each major milestone.

## 2. Task List

Priority: **P0** = foundation/blocking, **P1** = required delivery, **P2** = quality/documentation.

### TASK-001 - Establish Maven and Spring Boot project

- **Description:** Create the Maven application skeleton using Java 21 and Spring Boot 3.5.16. Add required starters/dependencies for Web, Validation, Data JPA, H2, JUnit 5, and REST Assured; add Maven Wrapper.
- **Priority:** P0
- **Dependencies:** None.
- **Expected files:** `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/wrapper/*`, `.gitignore`.
- **Acceptance criteria:** Maven resolves the selected Spring Boot version; Java release/toolchain is 21; `mvnw.cmd test` / `mvnw.cmd package` (Windows) and `./mvnw test` / `./mvnw package` (Unix-like) execute successfully on a clean skeleton.
- **Verification method:** Run Maven Wrapper with Java 21; inspect effective dependency resolution and build output.
- **Parallelization:** Project foundation; must complete before all code tasks.

### TASK-002 - Create application bootstrap and package structure

- **Description:** Add the Spring Boot entry point and establish the approved layered package boundaries.
- **Priority:** P0
- **Dependencies:** TASK-001.
- **Expected files:** `src/main/java/com/example/employees/EmployeeManagementApplication.java`, `src/test/java/com/example/employees/ApplicationContextTest.java`; package boundaries for `employee/controller`, `service`, `repository`, `entity`, `dto`, `exception`, and `config`.
- **Acceptance criteria:** Application context starts; component scanning covers all planned packages; no business or API behavior is implemented in this task.
- **Verification method:** `mvnw.cmd spring-boot:run` (Windows) or `./mvnw spring-boot:run` starts the app; a context-load test succeeds.
- **Parallelization:** Complete before TASK-003; both are sequential foundation tasks after TASK-001.

### TASK-003 - Configure local runtime and H2

- **Description:** Configure local and test profiles, in-memory H2, JPA/schema settings, and loopback port 8080.
- **Priority:** P0
- **Dependencies:** TASK-002.
- **Expected files:** `src/main/resources/application.yml`, `src/test/resources/application-test.yml` (or equivalent profile configuration).
- **Acceptance criteria:** Local app listens on `127.0.0.1:8080`; H2 is available without an external service; test data is isolated/reset between runs; database state is not expected to persist after restart.
- **Verification method:** Start the app and confirm the configured address/port and H2 datasource; run tests twice and confirm test isolation.
- **Parallelization:** Can proceed alongside TASK-005 after TASK-002; TASK-004 persistence verification waits for this configuration.

### TASK-004 - Implement Employee entity and persistence constraints

- **Description:** Implement the JPA entity with a generated immutable ID, required fields, salary mapping, and canonical email storage constraints.
- **Priority:** P0
- **Dependencies:** TASK-002, TASK-003.
- **Expected files:** `src/main/java/com/example/employees/employee/entity/Employee.java`, `src/test/java/com/example/employees/employee/entity/EmployeePersistenceTest.java`.
- **Acceptance criteria:** ID is database-generated; email column is non-null and unique on the canonical lowercase value; salary uses `DECIMAL(15,2)`; entity columns reflect name and department limits; phone is nullable.
- **Verification method:** JPA/H2 persistence test verifies generated ID, exact decimal column metadata, nullability, and unique-email constraint.
- **Parallelization:** Can proceed in parallel with TASK-005.

### TASK-005 - Define request, response, and page DTOs

- **Description:** Define API DTOs independently of JPA entities, including stable page and error response contracts.
- **Priority:** P0
- **Dependencies:** TASK-002.
- **Expected files:** `CreateEmployeeRequest.java`, `UpdateEmployeeRequest.java`, `EmployeeResponse.java`, `EmployeePageResponse.java`, `ErrorResponse.java` under `employee/dto`; `src/test/java/com/example/employees/employee/dto/EmployeeDtoTest.java`.
- **Acceptance criteria:** Request DTOs contain no `id`; update request represents full replacement; response contains ID and employee fields; page DTO exposes `content`, `page`, `size`, `totalElements`, `totalPages`; error DTO exposes `status`, `error`, `message`, `timestamp`.
- **Verification method:** DTO serialization/deserialization tests confirm JSON property names and shapes.
- **Parallelization:** Can proceed in parallel with TASK-004.

### TASK-006 - Add request and parameter validation

- **Description:** Apply Bean Validation to employee request DTOs and define validation for pagination and ID syntax.
- **Priority:** P1
- **Dependencies:** TASK-005.
- **Expected files:** DTO validation annotations, focused validation tests under `src/test/java/com/example/employees/employee/dto/`, and, if required, `employee/validation/*` validators.
- **Acceptance criteria:** Enforce required name (2-100), valid required email, required department (max 50), positive salary with at most 13 integer and 2 fractional digits, optional phone exactly 10 digits; invalid pagination and malformed ID syntax are rejected as 400.
- **Verification method:** Focused validation tests cover valid boundary values and invalid/missing values for each field and parameter.
- **Parallelization:** Can proceed in parallel with TASK-007 and TASK-008.

### TASK-007 - Implement centralized exception handling

- **Description:** Add domain exceptions and `@RestControllerAdvice` mappings for validation, malformed requests/IDs, not found, duplicate email/persistence uniqueness conflict, and unexpected errors.
- **Priority:** P1
- **Dependencies:** TASK-005.
- **Expected files:** `employee/exception/EmployeeNotFoundException.java`, `DuplicateEmailException.java`, `GlobalExceptionHandler.java` (or equivalent); focused exception-handler tests under `src/test/java/com/example/employees/employee/exception/`.
- **Acceptance criteria:** Errors consistently serialize the agreed JSON fields and ISO-8601 timestamp; mappings are 400, 404, 409, and generic 500; no SQL, stack traces, or sensitive employee details leak.
- **Verification method:** MVC exception-handler tests assert status, JSON shape, messages, timestamp format, and absence of internal details.
- **Parallelization:** Can proceed in parallel with TASK-006 and TASK-008.

### TASK-008 - Implement Spring Data JPA repository

- **Description:** Add repository operations for ID lookup, canonical email lookup/existence checks, CRUD, and `Pageable` listing.
- **Priority:** P1
- **Dependencies:** TASK-004.
- **Expected files:** `src/main/java/com/example/employees/employee/repository/EmployeeRepository.java`, `src/test/java/com/example/employees/employee/repository/EmployeeRepositoryTest.java`.
- **Acceptance criteria:** Repository supports `Long` IDs, canonical email queries, and paginated reads; database uniqueness remains authoritative during concurrent duplicate attempts.
- **Verification method:** Repository slice tests against H2 exercise save, lookup, paging, and duplicate constraint behavior.
- **Parallelization:** Can proceed in parallel with TASK-006 and TASK-007.

### TASK-009 - Implement employee service use cases

- **Description:** Implement transactional create, retrieve-one, full update, and hard-delete use cases; canonicalize email to lowercase; map entities to response DTOs.
- **Priority:** P1
- **Dependencies:** TASK-004, TASK-005, TASK-006, TASK-007, TASK-008.
- **Expected files:** `src/main/java/com/example/employees/employee/service/EmployeeService.java`; optional mapper in `employee/mapper/`.
- **Acceptance criteria:** Duplicate canonical email maps to conflict; updating with the same employee's email succeeds; another employee's email conflicts; absent employee raises not-found; delete is permanent; important CRUD outcomes are logged without employee PII.
- **Verification method:** Service unit tests with mocked repository verify transaction-level business outcomes and mapping.
- **Parallelization:** After dependencies, this task completes before TASK-010 and TASK-011; downstream work is blocked until service contracts are stable.

### TASK-010 - Add service-level pagination behavior

- **Description:** Implement paged employee retrieval and mapping to the stable `EmployeePageResponse`.
- **Priority:** P1
- **Dependencies:** TASK-005, TASK-008, TASK-009.
- **Expected files:** Updates to `EmployeeService.java`; pagination mapper/helper if needed.
- **Acceptance criteria:** Default page is 0, default size 10, maximum size 100, sort is employee ID ascending; empty and out-of-range pages return empty `content` with 200 semantics and metadata; invalid parameters are rejected as 400.
- **Verification method:** Service/repository tests verify ordering, metadata, maximum size, and out-of-range behavior.
- **Parallelization:** Complete before TASK-011, which depends on the full paginated service contract.

### TASK-011 - Implement REST controller endpoints

- **Description:** Expose POST, GET collection, GET by ID, PUT full update, and DELETE routes; bind JSON/path/query values and map results to required HTTP responses.
- **Priority:** P1
- **Dependencies:** TASK-006, TASK-007, TASK-009, TASK-010.
- **Expected files:** `src/main/java/com/example/employees/employee/controller/EmployeeController.java`.
- **Acceptance criteria:** Routes and status codes match the API contract; create returns 201 and response body; reads/update return 200; delete returns 204 with no body; malformed IDs return 400; valid missing IDs return 404; GET collection returns required page JSON.
- **Verification method:** Spring MVC/controller tests or initial REST Assured smoke tests assert each route and status.
- **Parallelization:** Controller implementation can proceed alongside TASK-012 once service contracts are stable.

### TASK-012 - Add JUnit 5 service and repository unit/slice tests

- **Description:** Verify business rules and persistence mapping independently of full HTTP tests.
- **Priority:** P1
- **Dependencies:** TASK-008, TASK-009, TASK-010.
- **Expected files:** `src/test/java/com/example/employees/employee/service/EmployeeServiceTest.java`.
- **Acceptance criteria:** Cover create/update, case-insensitive duplicate checks, same-email update, other-employee conflict, missing IDs, hard delete, salary range/scale, paging and stable sort.
- **Verification method:** `mvnw.cmd -Dtest=EmployeeServiceTest,EmployeeRepositoryTest test` (Windows) or the equivalent `./mvnw` command; tests are deterministic and do not rely on prior state.
- **Parallelization:** Can proceed in parallel with TASK-011 after service contracts stabilize.

### TASK-013 - Add REST Assured integration tests

- **Description:** Exercise the running Spring Boot API against isolated H2 using REST Assured and JUnit 5; configure Maven Failsafe so integration tests run automatically during `verify`.
- **Priority:** P1
- **Dependencies:** TASK-003, TASK-006, TASK-007, TASK-011.
- **Expected files:** `src/test/java/com/example/employees/employee/EmployeeApiIntegrationTest.java` (or `*IT` naming), integration-test configuration, and Failsafe configuration in `pom.xml`.
- **Acceptance criteria:** Verify AC1-AC9; cover response fields/status codes, malformed ID 400, missing ID 404, duplicate email 409, validation 400, delete 204 with no body, pagination defaults/limits/order/out-of-range behavior, and cleanup/isolation. `mvnw verify` runs the full integration suite without a separate manual test command.
- **Verification method:** `mvnw.cmd verify` (Windows) or `./mvnw verify` runs integration tests against the test profile; reruns pass without depending on test order.
- **Parallelization:** Can proceed after controller and test-profile work; TASK-014 report verification waits for this task.

### TASK-014 - Configure JaCoCo coverage reporting

- **Description:** Integrate JaCoCo with Maven, collect execution data from both Surefire unit tests and Failsafe integration tests, and enforce the approved aggregate line-coverage minimum.
- **Priority:** P1
- **Dependencies:** TASK-001, TASK-012, TASK-013.
- **Expected files:** `pom.xml`; generated `target/site/jacoco/` report.
- **Acceptance criteria:** Configure JaCoCo `check` for BUNDLE LINE COVEREDRATIO >= 0.80; `mvnw.cmd verify` / `./mvnw verify` fails when it is below 0.80; the report includes coverage from both test suites.
- **Verification method:** Run `mvnw.cmd clean verify` (Windows) or `./mvnw clean verify`; inspect HTML/XML reports and verify the JaCoCo `check` goal fails below 80% and passes at or above 80%. Bind the check after both test runners in the Maven `verify` lifecycle.
- **Parallelization:** Plugin wiring may be prepared earlier, but acceptance verification depends on TASK-012 and TASK-013.

### TASK-015 - Create and verify JMeter performance plan

- **Description:** Build a repeatable JMeter plan for the local API, using isolated employee test data and a representative CRUD/pagination mix.
- **Priority:** P1
- **Dependencies:** TASK-003, TASK-011.
- **Expected files:** `performance/employee-api.jmx`.
- **Acceptance criteria:** Plan targets `127.0.0.1:8080`, ramps up for 30 seconds, sustains 20 users for 5 minutes, exercises create/read/list/update/delete, cleans up test data, and fails if measured p95 is >= 2,000 ms.
- **Verification method:** Run JMeter locally against the application; retain JTL/results and HTML report with throughput, errors, concurrency, and p95.
- **Parallelization:** Can start when the API contract and all routes are stable.

### TASK-016 - Add GitHub Actions build and test workflow

- **Description:** Automate Java 21/Maven verification on pushes and pull requests; execute unit and REST Assured integration tests automatically and enforce JaCoCo coverage.
- **Priority:** P1
- **Dependencies:** TASK-001, TASK-012, TASK-013, TASK-014.
- **Expected files:** `.github/workflows/ci.yml`.
- **Acceptance criteria:** Workflow checks out code, sets up Java 21/Maven cache, runs `./mvnw clean verify` (including Surefire unit tests, Failsafe integration tests, and JaCoCo check), fails on test/build/coverage failures, and uploads the packaged JAR plus test/coverage reports.
- **Verification method:** Trigger workflow on a test branch or pull request; confirm green build and downloadable reports.
- **Parallelization:** Workflow authoring can begin after TASK-001; final verification depends on test and coverage tasks.

### TASK-017 - Add scheduled/manual JMeter workflow

- **Description:** Add a separate, manually dispatchable GitHub Actions workflow for performance verification against an app instance started on the runner with H2; a scheduled trigger may also be enabled.
- **Priority:** P2
- **Dependencies:** TASK-003, TASK-015, TASK-016.
- **Expected files:** `.github/workflows/performance.yml`; workflow report artifact configuration.
- **Acceptance criteria:** Supports manual dispatch (and optional schedule); starts the app on loopback port 8080; runs 20 concurrent users for 5 minutes of steady load; fails the performance job when p95 is not below 2 seconds; preserves reports for diagnosis.
- **Verification method:** Manual workflow dispatch; inspect JMeter report artifact and threshold result.
- **Parallelization:** Can be drafted alongside TASK-018 after TASK-015's file contract is set.

### TASK-018 - Write project and operations documentation

- **Description:** Document local setup, API examples, validation/error contracts, tests, coverage, JMeter execution, and CI workflows.
- **Priority:** P2
- **Dependencies:** TASK-011, TASK-014, TASK-015, TASK-016.
- **Expected files:** `README.md`, `performance/README.md` (if not completed in TASK-015).
- **Acceptance criteria:** A new developer can build/run locally, use all API endpoints, execute tests and coverage, and run the prescribed JMeter test; documentation matches the approved architecture and API behavior.
- **Verification method:** Follow the written steps on a clean checkout and confirm commands, ports, and reported thresholds are accurate.
- **Parallelization:** Can run in parallel with TASK-017.

### TASK-019 - Execute end-to-end acceptance and release-readiness review

- **Description:** Run the full validation matrix, review requirements traceability, confirm no sensitive logging, and capture final evidence.
- **Priority:** P1
- **Dependencies:** TASK-013, TASK-014, TASK-016, TASK-017, TASK-018.
- **Expected files:** CI test/coverage artifacts and JMeter result report; no additional source file required.
- **Acceptance criteria:** AC1-AC9 pass; CI is green; JaCoCo aggregate line coverage is at least 80%; JMeter p95 is below 2 seconds for 20 users and 5-minute steady load; logs and response errors do not expose sensitive employee data.
- **Verification method:** Review CI artifacts, integration test reports, JMeter output, and a final traceability checklist.
- **Parallelization:** Final gate; no downstream implementation tasks.

## 3. Dependency Order and Parallel Work

| Work group | Tasks | Dependency/parallel guidance |
|---|---|---|
| Foundation | TASK-001 → TASK-002 → TASK-003 | Sequential project bootstrap; runtime configuration follows app bootstrap. |
| Contract and persistence design | TASK-004 and TASK-005 | DTOs can start after package bootstrap; entity implementation and persistence verification also require H2 configuration. |
| Supporting layers | TASK-006, TASK-007, TASK-008 | Parallel after their individual prerequisites: validation and exception handling depend on DTOs; repository depends on entity. |
| Core behavior | TASK-009 → TASK-010 | Service CRUD precedes page mapping; avoid concurrent edits to the same service file. |
| API and unit verification | TASK-011 and TASK-012 | Can proceed in parallel once service contracts stabilize; avoid shared-file edits. |
| Integration and coverage | TASK-013 → TASK-014 | Failsafe integration tests validate HTTP behavior; JaCoCo aggregates unit and integration execution data and enforces 80% line coverage. |
| Delivery quality | TASK-015, TASK-016, TASK-017, TASK-018 | TASK-015 follows API completion; TASK-016 follows both automated test suites and coverage; TASK-017 and TASK-018 follow their listed dependencies and can proceed in parallel. |
| Final gate | TASK-019 | Blocked until all test, automation, and documentation tasks pass. |

### Explicit blockers and prerequisites

- TASK-001 is blocked if Java 21 or Maven Wrapper setup cannot be obtained; resolve the local toolchain before implementation.
- TASK-008 requires the canonical-email and DECIMAL column mappings established in TASK-004.
- TASK-009 requires the repository, DTO, validation, and exception contracts; do not begin service integration before those are stable.
- TASK-011 requires error mappings and service semantics to be agreed; controller tests are blocked until service behavior is available.
- TASK-013 is blocked until every endpoint and the test H2 profile are available.
- TASK-015 is blocked until the complete API is reachable on the approved local port.
- TASK-017 is blocked until the JMeter plan and application startup command are repeatable in an Actions runner.
- TASK-019 is the release-readiness gate and is blocked by any failing acceptance test or performance threshold.

There are no unresolved design or dependency blockers. Java 21/Maven availability is a TASK-001 preflight check, not an outstanding architecture decision.

## 4. Implementation Milestones

| Milestone | Included tasks | Human approval gate | Exit criteria |
|---|---|---|---|
| M0 - Build foundation | TASK-001 to TASK-003 | Required before TASK-001 begins. | Java 21/Spring Boot 3.5.16 Maven skeleton starts locally with H2 on loopback port 8080 using Boot-managed JUnit 5 dependencies. |
| M1 - Domain and persistence | TASK-004 to TASK-008 | Required before TASK-004 begins; M0 exit evidence must be reviewed. | Entity, DTOs, validation, centralized exception types, and repository behavior are independently verified. |
| M2 - Working REST API | TASK-009 to TASK-011 | Required before TASK-009 begins; M1 exit evidence must be reviewed. | All required endpoints, status codes, canonical-email rules, pagination, and error formats work end to end. |
| M3 - Functional quality | TASK-012 to TASK-014 | Required before TASK-012 begins; M2 exit evidence must be reviewed. | JUnit 5 unit tests and REST Assured integration tests pass automatically in CI; JaCoCo aggregate line coverage is at least 80% and Maven fails below it. |
| M4 - Performance and automation | TASK-015 to TASK-017 | Required before TASK-015 begins; M3 exit evidence must be reviewed. | JMeter meets the p95 target; GitHub Actions build/test and separate performance workflows are reproducible. |
| M5 - Handoff and acceptance | TASK-018 to TASK-019 | Required before TASK-018 begins; M4 exit evidence must be reviewed. | Documentation is validated and final acceptance/release-readiness evidence is complete. |

**Approval protocol:** No task in a milestone may begin until the designated human reviewer explicitly approves that milestone. At milestone completion, share its exit evidence and obtain approval before proceeding to the next milestone. Approval of this plan does not waive these execution gates.

## 5. Requirements-to-Task Traceability

| Requirement / acceptance criteria | Implementing tasks |
|---|---|
| Create employee, generated ID, 201 response (AC1) | TASK-004, TASK-005, TASK-008, TASK-009, TASK-011, TASK-013 |
| Get all employees, empty results, pagination response (AC2, AC9) | TASK-005, TASK-006, TASK-008, TASK-010, TASK-011, TASK-012, TASK-013 |
| Get employee by ID; valid missing ID returns 404 (AC3, AC6) | TASK-007, TASK-008, TASK-009, TASK-011, TASK-013 |
| Full update, 200 response (AC4) | TASK-005, TASK-008, TASK-009, TASK-011, TASK-012, TASK-013 |
| Hard delete, 204/no body and subsequent 404 (AC5) | TASK-007, TASK-009, TASK-011, TASK-013 |
| Required fields, formats, limits, and invalid ID returns 400 (AC7) | TASK-006, TASK-007, TASK-011, TASK-012, TASK-013 |
| Case-insensitive duplicate email returns 409 (AC8) | TASK-004, TASK-006, TASK-008, TASK-009, TASK-012, TASK-013 |
| Invalid pagination returns 400; out-of-range page returns 200 empty content | TASK-006, TASK-010, TASK-011, TASK-012, TASK-013 |
| Error JSON: status, reason, message, ISO-8601 timestamp | TASK-005, TASK-007, TASK-013 |
| Java 21, Spring Boot 3.5.16, Maven, local H2, port 8080 | TASK-001, TASK-002, TASK-003 |
| SLF4J CRUD/error logging without sensitive information | TASK-009, TASK-013, TASK-019 |
| 20 users, 5-minute steady load, p95 < 2 seconds | TASK-015, TASK-017, TASK-019 |
| JUnit 5 unit tests and REST Assured integration tests | TASK-001, TASK-012, TASK-013 |
| JaCoCo minimum 80% line coverage; Maven fails below threshold | TASK-014, TASK-016, TASK-019 |
| Unit and REST Assured integration tests run automatically in GitHub Actions | TASK-013, TASK-016, TASK-019 |
| Manual/separate-workflow JMeter performance testing | TASK-015, TASK-017, TASK-019 |
| Human approval before each major milestone | Milestone approval gates M0-M5 |
| GitHub Actions CI; no remote CD | TASK-016, TASK-017 |
| Developer/API/performance documentation | TASK-018 |

## 6. Implementation Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Spring Boot 3.5.16, Java 21, and Boot-managed JUnit 5 compatibility | Build or test failures from incompatible plugins/libraries or test-stack dependencies. | Verify Maven Wrapper and Boot-managed JUnit 5 dependency resolution in TASK-001; pin compatible plugin/dependency versions; keep the CI build on Java 21. |
| Case-insensitive email uniqueness race | Concurrent creates could bypass an application-only check. | Store canonical lowercase email and enforce a database unique constraint; translate the persistence conflict to 409; test concurrent duplicate attempts where practical. |
| Salary precision/scale mismatch | Overflow or silent rounding can corrupt or reject valid data. | Validate 13 integer/2 fractional digit limits before persistence; map to `DECIMAL(15,2)`; reject excess scale without rounding. |
| H2 behavior differs from production databases | Constraint, collation, or SQL behavior may differ if a different database is introduced later. | Keep repository/JPA usage portable; test the canonical-email constraint explicitly; treat production DB migration as a future design review. |
| Pagination inconsistency under changing data | Duplicate or skipped records across requests if sort order is unstable. | Always sort by immutable employee ID ascending and test page metadata and ordering. |
| Sensitive employee data appears in logs or test artifacts | Privacy exposure in local logs or CI artifacts. | Use allowlisted operational fields; never log request/response bodies or employee PII; inspect logs and reports during TASK-019. |
| JMeter results are noisy or non-repeatable | False performance failures or misleading p95 results. | Use controlled local/runner environment, fixed concurrency/ramp/steady interval, isolated data, documented request mix, and retain raw and HTML reports. |
| 80% line-coverage gate exposes test gaps late | Maven verification may fail near completion until uncovered branches/lines are tested. | Configure and run JaCoCo incrementally; inspect reports each milestone; add focused tests to cover meaningful production behavior rather than weakening the gate. |
| Unauthenticated API exposure | Employee data could be accessible if bound to external interfaces. | Bind to `127.0.0.1:8080`; no remote deployment; require a security review before network exposure. |
| CI performance cost/flakiness | Long or variable JMeter runs can slow PR feedback. | Keep performance testing separate from per-commit CI; use scheduled/manual dispatch and fail that workflow against the approved threshold. |

## 7. Human Review Checklist

- [ ] Record explicit human approval for M0 before TASK-001 starts.
- [ ] Review each milestone's exit evidence and record approval before starting the next milestone.
- [ ] Keep implementation paused if a milestone gate is not approved.
