---
name: verification
description: Run the approved functional, coverage, and optional performance verification.
agent: tester
argument-hint: [test scope or TASK ID]
---

Read the approved requirements, architecture, design review, and implementation plan. Verify the requested task or scope without changing production code.

Run focused JUnit 5 tests, REST Assured integration tests, and Maven Wrapper `verify` as appropriate, only after the active milestone is human-approved. The approval hook permits only Maven Wrapper `test`, `package`, `verify`, or `clean verify` terminal commands; do not invoke arbitrary shell commands. Confirm JaCoCo aggregate line coverage is at least 80%; Maven must fail below 80%. JMeter execution is for a human or separate approved workflow, using 20 concurrent users, 5-minute steady load, and p95 < 2 seconds. Report exact commands and results; never expose secrets or sensitive employee data.
