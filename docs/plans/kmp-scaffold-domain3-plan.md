# Agent Plan: KMP-scaffold Domain 3 Memory, State & Execution Setup

## Goal
Implement GH-600 Domain 3 ("Manage Memory, State, and Execution") in `KMP-scaffold` so the
repository demonstrates continuity: what an agent knows now, what persists, what can be resumed,
and how stale context is detected — with GitHub-native, auditable boundaries.

## Scope & Autonomy Level
- **Autonomy Level:** Medium (new configuration, workflow, docs, and a bounded pure-Kotlin domain
  slice with unit tests; no changes to existing app behavior or public contracts).
- **Inputs:** GH-600 Domain 3 requirements from the public study guide,
  the Domain 1–2 pattern already merged in this repository.
- **Outputs:**
  - `docs/GH-600-Domain-3-Memory-State-Guide.md` — domain reference guide.
  - `docs/plans/kmp-scaffold-domain3-plan.md` — this durable plan artifact.
  - `.github/instructions/state-persistence.instructions.md` — path-scoped state/persistence rules.
  - `.github/workflows/durable-state.yml` — cross-job handoff artifact + job summary (least privilege).
  - `.github/skills/session-state-recovery/SKILL.md` — reusable session/log recovery playbook.
  - `docs/examples/sdk-session-persistence.md` — TypeScript/Python resume examples.

## Boundaries
- **Touched:** the files above; `.github/instructions/`, `.github/skills/`, `.github/workflows/`,
  `docs/`, `README.md`.
- **Forbidden:** `.github/copilot-instructions.md` (Domain 1 contract), existing app behavior,
  existing public interfaces/DTOs, `local.properties`, `*.scp`, credentials, keystores.
- **No application code:** this scaffold keeps Domain 3 at the documentation and `.github` layer;
  the Kotlin session-state slice lives in `apagar-org`.

## Steps
1. **Branch Isolation:** create `feat/gh-600-domain-guides-1-3` from `origin/master`.
2. **Path-Scoped Instructions:** add `state-persistence.instructions.md` targeting persistence code.
3. **Durable Handoff Workflow:** add `durable-state.yml` that computes state, uploads an artifact,
   and writes a job summary so downstream jobs/agents resume from an artifact instead of chat memory.
4. **Session Recovery Skill:** add `session-state-recovery/SKILL.md` covering `~/.copilot/` layout,
   `events.jsonl`, resume detection, and context-drift recovery.
5. **Guide + SDK Examples:** author the Domain 3 guide and the TS/Python resume examples.
6. **README:** mark Domain 3 implemented with links and tick the roadmap item.
7. **Validation:** validate workflow YAML and JSON.
8. **Publish:** open a PR using `.github/pull_request_template.md`.

## Validation Criteria
- Workflow YAML parses and uses least-privilege `permissions: contents: read` and `cancel-in-progress`.
- Working tree contains only Domain 3 artifacts; no secrets or `*.scp` files are staged.
