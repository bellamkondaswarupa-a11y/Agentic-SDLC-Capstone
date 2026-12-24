---
name: implementation
description: Execute one implementation-plan task within its human-approved milestone.
agent: agent
argument-hint: [TASK-001 through TASK-019]
---

Read [impl-plan](../../impl-plan.md) and the approved requirements, architecture, and design review. Implement only the requested task and its accepted dependencies.

Before any application/build/test/workflow/performance edit, verify the human-created `.github/approvals/ACTIVE_MILESTONE.md` contains the exact approval for the task's milestone. If it is absent or mismatched, stop and request approval; never create or change the approval file. Do not work ahead of the active milestone.

Add focused tests, run the prescribed verification, preserve the 80% JaCoCo line-coverage gate, and report files and results. Do not modify approved SDLC documents without explicit authorization. Never expose secrets or credentials.
