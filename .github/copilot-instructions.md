# Project-wide Copilot instructions

- Treat `requirements.md`, `architecture.md`, `design-review.md`, and `impl-plan.md` as approved baselines. Do not edit them unless the user explicitly authorizes the specific document change.
- Follow the 19 task dependencies and milestone gates in `impl-plan.md`. Human approval is required before work starts on each milestone.
- Do not implement application code until `.github/approvals/ACTIVE_MILESTONE.md` is created or updated by a human and contains the exact active milestone approval. Never create or edit that approval file through an agent.
- Keep work within the approved milestone and task. Stop if approval is missing, invalid, or for a different milestone.
- Use Java 21, Spring Boot 4.2.1, Maven, Spring Data JPA, H2, JUnit 5, REST Assured, JaCoCo, JMeter, and GitHub Actions as approved.
- Preserve the Controller -> Service -> Repository -> Database architecture; use DTOs and centralized exception handling.
- Require aggregate JaCoCo line coverage of at least 80%; `mvnw verify` must fail below the threshold. Unit and REST Assured integration tests run automatically in GitHub Actions.
- Keep JMeter separate from per-commit CI. Its approved load is 20 concurrent users for 5 minutes steady state and p95 response time strictly below 2 seconds.
- Keep the runtime local-only on `127.0.0.1:8080`. Do not add authentication, external services, or remote deployment without a new approved decision.
- Never expose secrets, credentials, tokens, or sensitive employee data in code, logs, tests, prompts, hooks, or CI artifacts.
- Add focused tests for behavior changes. Report verification commands and results accurately; do not claim unrun checks passed.
- Hooks are guardrails, not a substitute for human review, workspace trust, or CI. Do not disable or weaken approval or validation hooks.
- The approval hook permits only Maven Wrapper `test`, `package`, `verify`, or `clean verify` terminal commands after a valid human milestone approval. Use file tools for edits; do not run arbitrary shell commands.
- The post-edit hook runs Maven verification after Java, Maven, or application-resource changes when `mvnw.cmd` exists. Report its result accurately. JMeter load execution remains a human-run or separate-workflow activity.
