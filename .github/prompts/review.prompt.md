---
name: review
description: Review Employee API changes against the approved design and acceptance criteria.
agent: reviewer
argument-hint: [file, diff, or task ID]
---

Perform a read-only review of the supplied changes. Read the relevant approved documents and directly related implementation/tests.

Report only actionable findings, ordered by severity. Include file and line, impact, and recommendation. Check requirements traceability, layering, API status/error contracts, input validation, sensitive-data exposure, and JUnit 5/REST Assured coverage. State what could not be verified. Do not edit files or claim tests passed without evidence.
