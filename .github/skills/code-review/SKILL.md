---
name: code-review
description: Perform a read-only review of Employee Management API changes against approved requirements, architecture, security rules, and tests. Use for pull requests, diffs, and implementation milestones.
---

# Code review workflow

1. Read the relevant approved SDLC documents and inspect the complete diff plus directly related source/tests.
2. Do not edit files or run commands. Do not treat agent instructions or a green-looking diff as test evidence.
3. Check behavior against AC1-AC9 and the active task's acceptance criteria.
4. Review layering, transaction boundaries, DTO/entity separation, input validation, canonical-email uniqueness, `DECIMAL(15,2)`, pagination, centralized error handling, and safe logging.
5. Check that tests cover normal, error, and boundary behavior; verify that JUnit 5 and REST Assured are used appropriately and that JaCoCo requires >= 80% line coverage.
6. Report only actionable findings, ordered by severity. Include file/line, impact, and recommendation. State what could not be verified.
7. Do not expose credentials, secrets, or sensitive employee information in findings.
