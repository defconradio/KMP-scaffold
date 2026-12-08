# Agent Plan: GH-600 Domain 6 — Guardrails & Accountability (KMP-scaffold)

## Goal

Implement GH-600 Domain 6 in `defconradio/KMP-scaffold` so the scaffold demonstrates the full control
stack — preventive hooks, a detective audit trail, a corrective recovery ladder — plus the pure-Kotlin
policy the hooks call into, and an inventory of the platform-side controls a repository cannot commit.
This closes the README's Domain 6 gap ("hooks and stricter guardrail checks pending").

## Scope & Autonomy Level

- **Autonomy Level:** Medium–High (new hooks, instructions, skill, docs, and a pure Kotlin domain
  slice with tests; no UI change; `docs/ruleset.json` content unchanged).
- **Inputs:** GH-600 Domain 6 requirements (study guide §7); the Domain 3/4 conventions and the
  hardening commit (`c3e64ed`) already in this repository.
- **Outputs:**
  - `shared/src/commonMain/.../domain/model/GuardrailModels.kt`
  - `shared/src/commonMain/.../domain/usecase/{ExtractGitPush,EvaluatePreToolUse,SelectGuardrailControl}UseCase.kt`
  - Koin registrations, `shared/src/commonTest/.../GuardrailTest.kt`
  - `.github/hooks/pre-tool-policy.json` + `scripts/{pre-tool-policy,post-tool-observe}.sh`
  - `scripts/pre_tool_policy.py` (hook IO seam, mirrors the Kotlin policy)
  - `.github/instructions/guardrails-accountability.instructions.md`,
    `.github/skills/stalled-agent-recovery/SKILL.md`, `.github/agents/kmp-auditor.agent.md`
  - `docs/GH-600-Domain-6-Guardrails-Accountability-Guide.md`, `docs/ruleset.md`, this plan
  - `README.md` Domain 6 row 🟡 → ✅, badge `1--4` → `1--6`
  - A hook/handoff **self-test** job in `.github/workflows/orchestration.yml` so the guardrail is
    exercised in CI, not just documented.

## Boundaries

- **Touched:** the files above.
- **Forbidden:** UI, `gradle/libs.versions.toml` dependency changes, and any change to the required
  check contexts or `bypass_actors` in `docs/ruleset.json` — weakening it to clear a gate is exactly
  what Domain 6 forbids.
- **Secrets:** no token, keystore, `signing.properties`, `local.properties`, or `*.scp` content in any
  hook, report, artifact, or job summary.
- **Cloud-agent correctness:** hooks provide `bash`/`command` (never `powershell`-only) and always
  `exit 0` so a broken guardrail fails open rather than breaking the agent.

## Steps

1. **Branch isolation:** same branch as Domain 5, off `origin/master` (`d8a64a3`).
2. **Domain models:** `ControlType`, `HookDecision` (no `ASK`), `HookEvent`, CLI-only events,
   `capabilityForToolName`, `matchesMatcher` (anchored, never throws), `GitPush`, and the
   `GUARDRAIL_CONTROL_SELECTION` table.
3. **Use cases:** `ExtractGitPushUseCase`, `EvaluatePreToolUseUseCase` (deny protected ref / deny
   unprovable refspec / allow feature branch / fail open / never `ask`), `SelectGuardrailControlUseCase`
   (case-insensitive, `null` for unknown).
4. **Hooks:** `pre-tool-policy.json` (`matcher: bash|powershell`, 30 s timeouts) + the two executable
   scripts + the Python policy seam.
5. **Tests:** `GuardrailTest.kt` (anchored matcher, invalid matcher, tool mapping, push extraction,
   protected-ref deny, unprovable deny, feature allow, non-shell ignore, blank fail-open, control
   selection coverage incl. `null`, three families).
6. **CI self-test:** a `self-test` job in `orchestration.yml` asserting deny/allow/fail-open and that
   consolidation fails on missing evidence.
7. **Docs:** Domain 6 guide, `docs/ruleset.md` control inventory + platform checklist, this plan,
   README row/badge.
8. **Validation:** `:shared:jvmTest` and `:shared:detekt` offline; `bash -n`; hook JSON parses; hook
   pipeline demos produce the documented decisions.
9. **Publish:** open a PR using `.github/pull_request_template.md`.

## Validation Criteria

- `./gradlew :shared:jvmTest --offline` passes (`GuardrailTest` = 12 tests).
- `./gradlew :shared:detekt --offline` reports zero findings.
- `bash -n` passes for both hook scripts; both are committed executable (`100755`).
- Hook pipeline: `git push origin master` → `deny`; bare `git push` → `deny`; `git push -u origin
  feat/x` → `allow`; `./gradlew …` → `allow`; non-shell tool → `allow`; garbage payload → allow with
  exit 0.
- `.github/hooks/pre-tool-policy.json` parses with `json.load`; every workflow parses with
  `yaml.safe_load`.
- `docs/ruleset.json` byte-identical to `origin/master`; `temp/agent-audit.log` stays gitignored.
- No UI or dependency change; no secrets staged.