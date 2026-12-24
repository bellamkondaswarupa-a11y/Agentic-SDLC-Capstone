---
name: Java and API testing rules
description: Apply when creating or changing Java tests, performance plans, Maven verification, or CI workflows.
applyTo: 'src/test/**/*.java, performance/**, pom.xml, .github/workflows/**'
---

- Use JUnit 5 for unit and integration test structure.
- Use REST Assured for end-to-end HTTP integration tests. Run them automatically with unit tests in the GitHub Actions push/pull-request workflow.
- Cover AC1-AC9, error status/body fields, input boundaries, case-insensitive duplicate email, and pagination behavior. Test `DELETE 204` with no body.
- Use isolated H2 state and deterministic cleanup; do not depend on test order.
- JaCoCo aggregate production-code line coverage must be at least 80%. Bind the Maven check after unit and integration tests so `mvnw verify` fails below 80%.
- Keep JMeter outside per-commit CI unless the user explicitly approves otherwise. Use 20 concurrent users, 5 minutes steady load, and p95 < 2 seconds.
- Do not include employee PII, credentials, tokens, or secrets in test fixtures, output, or workflow logs.
- Before editing tests or workflows, verify human approval for the task's active milestone.
