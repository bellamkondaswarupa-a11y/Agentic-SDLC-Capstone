---
name: api-testing
description: Create and run JUnit 5 and REST Assured tests for this Employee Management API. Use when validating endpoint behavior, status codes, validation, pagination, duplicate email handling, or acceptance criteria.
---

# API testing workflow

1. Read `requirements.md`, `architecture.md`, and the relevant task in `impl-plan.md`.
2. Confirm the active human approval in `.github/approvals/ACTIVE_MILESTONE.md` before creating or changing tests. Never create or change the approval file.
3. Use JUnit 5. Use REST Assured for API-level HTTP tests; keep service-only rules in focused unit tests.
4. Isolate H2 test state. Create fixture data explicitly and clean it up; do not depend on test order or persistent state.
5. Cover the relevant acceptance criteria:
   - Create 201 with generated ID; reads and update 200; delete 204 with no body.
   - Invalid input and malformed ID 400; valid but nonexistent ID 404; duplicate case-insensitive email 409.
   - Full PUT semantics, same-email update, pagination defaults/limits/order, empty and out-of-range pages.
   - Error JSON fields `status`, `error`, `message`, and ISO-8601 `timestamp`.
6. Run focused tests, then the approved Maven Wrapper command (`test`, `package`, `verify`, or `clean verify`) when appropriate and after milestone approval. JaCoCo must report at least 80% aggregate line coverage; do not weaken the gate to make a build pass.
7. JMeter execution is a human or separate performance-workflow activity: 20 concurrent users, 5 minutes steady state, p95 < 2 seconds. Do not use arbitrary terminal commands.
8. Report test commands and results. Never place secrets or sensitive employee details in test data or logs.
