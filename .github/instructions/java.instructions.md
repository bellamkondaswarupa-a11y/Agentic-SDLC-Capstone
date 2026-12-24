---
name: Java implementation conventions
description: Apply the approved Java and Spring layering rules when editing Java source.
applyTo: 'src/**/*.java'
---

- Target Java 21 and Spring Boot 4.2.1.
- Keep controllers focused on HTTP binding/status mapping; place use cases and transaction boundaries in services; use Spring Data JPA repositories for persistence.
- Do not expose JPA entities as API request or response types. Use the approved DTO contracts.
- Persist salary as `DECIMAL(15,2)` / `BigDecimal`; reject non-positive values, more than 13 integer digits, or more than 2 fractional digits without silent rounding.
- Canonicalize email to lowercase before comparison and storage; rely on a database unique constraint for race-safe uniqueness.
- Generate employee IDs server-side. Do not accept client-supplied IDs.
- Use centralized exception handling and the approved 400/404/409 JSON error shape.
- Log CRUD operations/errors without employee names, email, phone, salary, request bodies, or credentials.
- Before editing application code, follow the active human-approved milestone in `.github/approvals/ACTIVE_MILESTONE.md` and `impl-plan.md`.
