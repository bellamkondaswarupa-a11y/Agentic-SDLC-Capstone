# Employee Management REST API - Architecture Design Review

**Review type:** Structured architecture and technical design review  
**Review status:** APPROVED  
**Reviewed documents:** `requirements.md` and `architecture.md`  
**Scope:** Architecture and design only; no application code was reviewed or implemented.

## 1. Executive Summary

The proposed layered architecture covers all approved Employee CRUD requirements and has suitable separation among the HTTP controller, service, Spring Data JPA repository, and H2 database. The review found no missing core functional capability.

The architecture has been updated with the finalized decisions: bodyless `204` deletes, case-insensitive email uniqueness, `DECIMAL(15,2)` salary storage, ID-ascending pagination, safe CRUD/error logging, Java 21 with Spring Boot 3.5.16, local-only deployment on port 8080, explicit invalid-ID/pagination behavior, and Apache JMeter verification under the approved workload.

The design is **APPROVED**. No critical or high-severity issues remain unresolved. All architecture decisions in the reviewed scope are finalized.

## 2. Findings

Severity definitions:

- **High:** Major risk to correctness, security, or required behavior.
- **Medium:** Important contract or implementation decision that should be resolved before the affected design is finalized.
- **Low:** Improvement or clarification that reduces ambiguity or maintenance risk.
- **Informational:** Review confirmation; no corrective action required.

| ID | Area | Severity | Finding | Recommendation | Resolution |
|---|---|---:|---|---|---|
| DR-01 | Requirements traceability | Informational | Create, retrieve one/all, full update, hard delete, generated IDs, validation, duplicate email handling, pagination, and test coverage are represented in the architecture. No core functional requirement was found missing. | Maintain a requirement-to-test trace when implementation begins, particularly for AC1-AC9. | Covered in `architecture.md`; REST Assured integration tests are mapped to AC1-AC9. |
| DR-02 | API response contract | Medium | Requirements state that responses use JSON, while delete success is `204 No Content`, which must not include a response body. | Treat the 204 response as an explicit exception to the JSON-body rule. | Approved. `architecture.md` now documents the 204 response as bodyless and as the exception to JSON response bodies. |
| DR-03 | Email uniqueness | Medium | A plain unique email constraint may be case-sensitive, allowing differently cased versions of the same address. A service-only pre-check is also vulnerable to concurrent requests. | Canonicalize emails consistently before lookup and persistence, and enforce uniqueness in the database on the canonical value. | Approved as case-insensitive uniqueness. Architecture specifies lowercase canonicalization and a unique constraint, with no unapproved trimming behavior. |
| DR-04 | Salary representation | Medium | `BigDecimal` scale and database precision were initially unspecified. | Use `DECIMAL(15,2)` and reject values outside its range rather than silently rounding. | Resolved: `BigDecimal` is persisted as `DECIMAL(15,2)`; values must be positive, have at most 13 integer digits and 2 fractional digits. |
| DR-05 | Pagination | Low | Pagination was bounded but did not specify deterministic ordering, so rows could shift between pages when order is unspecified. | Use a stable default sort by employee ID ascending; do not expose additional sorting until it is part of the API contract. | Approved and documented for `GET /api/employees`. |
| DR-06 | Logging and data handling | Medium | The initial architecture prohibited sensitive logging but did not explicitly require logs for important CRUD operations. Employee name, email, phone, and salary must not leak into logs. | Log operation and outcome with safe diagnostic context using SLF4J; omit request bodies and sensitive employee fields. | Approved. Architecture now requires logging important CRUD operations and errors without sensitive employee data. |
| DR-07 | Performance verification | Medium | The 20-user p95 target lacked a selected load-testing tool and repeatable verification approach. | Use a dedicated JMeter plan, define its workload, retain reports, and compare p95 to the strict threshold. | Resolved: Apache JMeter uses 20 concurrent users, a 30-second ramp-up, and 5 minutes of steady load. p95 must be strictly below 2 seconds. It runs in a separate scheduled/manual workflow. |
| DR-08 | Layer responsibilities | Low | The initial overview assigned DTO mapping to the Controller, while detailed responsibilities assigned entity-to-DTO mapping to the Service. | Establish one mapping boundary; keep the Controller focused on HTTP concerns and map in the Service or a mapper it uses. | Resolved in `architecture.md`: Service (or its mapper) owns DTO mapping; Controller owns HTTP handling and status mapping. |
| DR-09 | Centralized exception flow | Low | The initial component/data-flow diagrams could imply that the Service directly invokes the exception handler. | Show exceptions propagating to the web exception-handling layer, which formats the HTTP response. | Resolved in the architecture diagrams; exceptions propagate to `GlobalExceptionHandler`. |
| DR-10 | Validation and errors | Informational | DTO validation, service-level business checks, database uniqueness, and centralized 400/404/409/500 mappings are appropriate. | In implementation, ensure required strings reject blank values, salary is non-null and positive, phone is exactly 10 digits when present, and persistence conflicts become the agreed 409 shape. | Addressed at design level in `architecture.md`; implementation and tests must verify the constraints and uniform error body (`status`, `error`, `message`, `timestamp`). |
| DR-11 | Security | Medium | Authentication/authorization are intentionally absent, which is acceptable for local capstone use but unsafe if the service is exposed to untrusted networks. Employee data is sensitive. | Keep the service local/trusted-only, avoid sensitive logging and detailed 500 responses, and add authentication/authorization before broader deployment. | Accepted risk within approved scope. Architecture includes local-only exposure guidance and future authentication requirement. |
| DR-12 | Test architecture | Informational | JUnit 5 unit tests and REST Assured integration tests with isolated H2 state cover the requested functional behaviors. | Include case-insensitive duplicate scenarios, updating with the same employee's email, another employee's email conflict, scale validation, pagination boundaries/order, and bodyless delete assertions. | Test recommendations are recorded in `architecture.md`; implementation tests remain to be written. |
| DR-13 | CI/CD and deployment | Low | CI was described, but deployment target and exposure boundary were not defined. | Keep CI build/test/package automated and document the runtime boundary. | Resolved: deploy/run locally on `127.0.0.1:8080`; no remote deployment stage is in scope. |
| DR-14 | Platform/version choices | Low | The original Spring Boot test stack was incompatible with the required JUnit 5 API. | Use a Java 21-compatible Spring Boot release that manages JUnit 5. | Approved baseline: Java 21 LTS, Spring Boot 3.5.16, and Boot-managed JUnit 5. See the [Spring Boot 3.5 system requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html). TASK-002 build verification is pending. |
| DR-15 | Invalid identifiers and pagination boundaries | Low | Behavior for malformed IDs and out-of-range pages was initially unspecified. | Distinguish invalid syntax from a valid missing resource and define out-of-range page behavior. | Resolved: malformed employee ID and invalid pagination parameters return 400; valid nonexistent employee ID returns 404; out-of-range page returns 200 with empty `content`. |

## 3. Requirements Traceability Summary

| Requirement category | Review result |
|---|---|
| Functional CRUD scope | Covered: POST, GET collection, GET by ID, PUT full update, DELETE hard delete. PATCH remains out of scope. |
| Status codes | Covered: create 201, reads/update 200, delete 204 with no body, invalid input 400, missing employee 404, duplicate email 409. |
| Employee data and validation | Covered: generated ID; required name/email/department/salary; optional phone; format, length, positive salary, `DECIMAL(15,2)` range, and case-insensitive uniqueness. |
| Pagination | Covered: zero-based page, default size 10, maximum 100, empty collection behavior, required page metadata, and ID-ascending default sort. Invalid parameters return 400; out-of-range pages return 200 with empty content. |
| Error response | Covered with `status`, `error`, `message`, and ISO-8601 `timestamp`; centralized exception handling is specified. |
| Persistence and technology | Covered with Java, Spring Boot, Maven, Spring Data JPA, and in-memory H2. |
| Security and logging | No authentication is in scope; local-only use is noted. SLF4J CRUD/error logging is required without sensitive employee data. |
| Performance | Covered by JMeter: 20 concurrent users, 30-second ramp-up, 5-minute steady state, and p95 < 2 seconds. |
| Runtime/platform | Covered: Java 21 LTS, Spring Boot 3.5.16, local-only on port 8080 bound to loopback. |
| Testing | JUnit 5 unit testing and REST Assured integration testing are covered, with test data isolation. |
| CI/CD | GitHub Actions CI and separate scheduled/manual JMeter workflow are covered. No remote CD is required for the approved local-only deployment. |

## 4. Architecture Quality Assessment

- **Layering:** Appropriate and aligned with Controller → Service → Repository → Database.
- **Controller:** Owns request binding, validation invocation, and HTTP response mapping; it should not contain persistence or business rules.
- **Service:** Owns use cases, transaction boundaries, uniqueness checks, and DTO mapping (or delegates mapping to a mapper).
- **Repository:** Uses Spring Data JPA for CRUD, email lookup, and `Pageable` access.
- **Database:** H2 is appropriate for local/test scope. A database unique constraint on canonical email complements service checks and protects against concurrent duplicates.
- **DTOs:** Protect the API from persistence model changes and prevent clients from supplying system-generated IDs.
- **Error handling:** Centralized mapping is appropriate; database exceptions must be translated without exposing internal details.
- **Maintainability:** Stable pagination DTO, focused layers, and separate unit/integration tests reduce coupling.

## 5. Remaining Unresolved Issues

**None for the approved architecture scope.** The salary precision, Java/Spring Boot versions, JMeter workload and execution policy, local deployment target, malformed employee ID behavior, and out-of-range pagination behavior are all finalized in `architecture.md`.

## 6. Final Design Review Status

**APPROVED.** The architecture is sound for the capstone scope, all core functional requirements are represented, and all architecture decisions in scope are finalized. No critical or high-severity findings remain unresolved. The local-only unauthenticated runtime is an accepted scope constraint and is bound to loopback; broader exposure or remote deployment would require a separate security and deployment review.

## 7. M0 Platform Decision — 2026-12-24

Spring Boot 3.5.16 replaces 4.2.1 to retain Java 21 and the required JUnit 5 test framework. During TASK-002, the Spring Test extension called a method unavailable in the pinned JUnit 5 API. The revised build will use Spring Boot's managed JUnit dependencies instead of explicit JUnit version overrides.

Status: Design change approved; TASK-002 build verification pending.