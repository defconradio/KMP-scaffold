# GH-600 Domain 4: Evaluation, Error Analysis & Tuning Guide

Reference: [GH-600 Public Study Guide gist](https://gist.github.com/defconradio/e4941d7577cbd1e2a1b0ccf346515f74)

This guide covers **Domain 4** of the GH-600 Agentic AI Systems study guide: how an agent run is
evaluated, how failures are traced to a root cause, and which lever to tune. Domain 1 set up the SDLC
and instructions, Domain 2 gave the agent tools and an environment, Domain 3 gave it memory and
resumable state. Domain 4 is what tells you whether any of it actually worked.

---

## 1. Core Philosophy: Evidence, Not Opinion

An agent saying "done" is not evidence. A passing test, a clean scan, a workflow artifact, and a log
are evidence. Domain 4 exists to replace judgement calls with signals a reviewer can independently
inspect.

Three rules follow from that:

1. **No signal, no evaluation.** If a claim cannot be traced to an artifact, it stays an opinion.
2. **Missing evidence is a failure.** An expected report that is absent must fail loudly, never pass
   silently.
3. **Tune the cheapest lever first.** Most failures are environment or instruction problems, not model
   problems.

---

## 2. Evaluation Signals

Each signal is a proof source and is modelled by `EvaluationSignal` in the Kotlin slice.

| Signal | What it proves | Where it comes from here |
|---|---|---|
| `TESTS` | Behavior still works | `./gradlew :shared:jvmTest` |
| `LINT_TYPECHECK` | Code quality and compile correctness | `./gradlew :shared:detekt` (quality gate) |
| `CODE_SCANNING` | No known vulnerability patterns | `codeql.yml` |
| `SECRET_SCANNING` | No leaked credentials | GitHub secret scanning |
| `DEPENDENCY_REVIEW` | Dependency risk is reviewed | `dependabot.yml` |
| `WORKFLOW_LOGS` | What the run actually executed | Actions run logs |
| `WORKFLOW_ARTIFACTS` | Files the run produced | `test-reports`, `evaluation-report` artifacts |
| `SESSION_LOGS` | What the agent did and why | Copilot session logs (see Domain 3) |
| `PR_REVIEW` | A human validated the change | PR review threads |
| `AUDIT_LOGS` | Administrative trail | Branch ruleset / audit log |

### Signal coverage in this repository

| Signal | Status | Evidence |
|---|---|---|
| `TESTS` | ✅ | `ci.yml` build job |
| `LINT_TYPECHECK` | ✅ | `ci.yml` → `quality-gate.yml` (detekt) |
| `CODE_SCANNING` | ✅ | `.github/workflows/codeql.yml` |
| `SECRET_SCANNING` | ✅ | GitHub-native secret scanning |
| `DEPENDENCY_REVIEW` | ✅ | `.github/dependabot.yml` |
| `WORKFLOW_LOGS` | ✅ | Every Actions run |
| `WORKFLOW_ARTIFACTS` | ✅ | `test-reports`, `evaluation-report` |
| `SESSION_LOGS` | ✅ | Domain 3 conventions (`docs/examples/`) |
| `PR_REVIEW` | ✅ | `.github/pull_request_template.md` + ruleset |
| `AUDIT_LOGS` | ✅ | `docs/ruleset.json` |

---

## 3. Root Cause Table

`DiagnoseRootCauseUseCase` is the code form of this table: a symptom maps deterministically to a
cause, a lever, and a concrete fix.

| Symptom | Cause | Lever | Fix |
|---|---|---|---|
| Edits wrong files | scope too broad | tool scope | narrow tools, add path-scoped instructions |
| Cannot install deps | missing setup | environment | fix setup steps / package auth |
| Cannot reach a service | external access | environment | check MCP config, secret, firewall |
| Repeats work | missing durable state | memory/state | persist an artifact or session state |
| Asks questions in CI | interactive prompt | workflow | run non-interactively (`--no-ask-user`) |
| Stale style | stale context | instructions | update instructions/memory, re-verify branch |
| Agents conflict | shared branch | workflow | disjoint ownership, concurrency control |
| Blocked after push | approval needed | workflow | "Approve and run workflows" |
| Artifact missing | wrong path/retention | workflow | fix path, use `if-no-files-found: error` |

---

## 4. Tuning Levers & Precedence

Tune in this order and stop at the first lever that explains the failure:

`PROMPT_TASK` → `INSTRUCTIONS` → `TOOL_SCOPE` → `SETUP_ENVIRONMENT` → `WORKFLOW` → `REPO_STATE` →
`MEMORY_STATE` → **`MODEL_CHOICE`**

`TuningLever` encodes the order as its **declaration order**, so `EvaluationReport.recommendations`
can sort by `ordinal` and the highest-leverage fix is always first. Model choice is deliberately last:
it is the most expensive lever and the least likely cause of a first failure.

`recommendations` also de-duplicates by lever (`distinctBy`), so a report never repeats the same
advice three times because three symptoms happened to share a lever.

---

## 5. Artifact & Audit Evaluation

Everything an evaluator needs must outlive the run:

- **Job summary** — `action.yml` appends `evaluation/report.md` to `$GITHUB_STEP_SUMMARY`, so the
  verdict is readable without downloading anything.
- **Artifact** — `evaluation/` is uploaded as `evaluation-report` with `if-no-files-found: error`, so
  a run that produces no evidence fails rather than passing quietly.
- **PR comment** — when `apagar_comment: true`, the report is posted on the PR, putting evidence where
  review actually happens.
- **Keyed record** — `EvaluationRecord(key = "branch@shortSha")` mirrors the Domain 3 convention, so a
  later run can compare against the previous evaluation.

### Posting evidence to the PR

`action.yml` uses plain `gh pr comment` (no third-party action) and never fails the job if commenting
is unavailable — a permissions gap must not masquerade as a gate failure.

### Promoting the gate to a required check

The gate is advisory until enforced. Add `quality-gate / quality-gate` to the required status checks
in `docs/ruleset.json` to make a lint finding block a merge.

---

## 6. Worked Examples

**A test fails on the branch.**
Signal: `TESTS` failed → symptom `ARTIFACT_MISSING` is *not* right here, so diagnose from the log.
Fix the code, re-run. Lever: `REPO_STATE`.

**Agent edited files outside the task.**
Symptom `WRONG_FILES_EDITED` → cause `SCOPE_TOO_BROAD`, lever `TOOL_SCOPE`. Narrow the tool set and
add a path-scoped instruction rather than switching models.

**CI run hangs waiting for input.**
Symptom `INTERACTIVE_PROMPT_IN_CI` → lever `WORKFLOW`. Add `--no-ask-user`. Not a model problem.

**A report that should exist is missing.**
Symptom `ARTIFACT_MISSING` → lever `WORKFLOW`. Check the path and retention; fail with
`if-no-files-found: error` so it cannot recur silently.

**Same failure twice across sessions.**
Symptom `REPEATED_WORK` → lever `MEMORY_STATE`. Persist an artifact (Domain 3) so the next run resumes
instead of rediscovering.

---

## 7. Durable Evidence & Comparison

`RecordEvaluationUseCase` evaluates a run and persists it under a key:

```kotlin
val record = RecordEvaluationUseCase(repository)(
    key = "feat/x@aaa111",
    signals = signals,
    symptoms = symptoms,
    recordedAtEpochMillis = 1,
)
// A later run can compare:
val previous = repository.latest("feat/x@aaa111")
```

In CI the durable copy is the artifact + PR comment; in-process the repository keeps the latest
snapshot per key. Both exist so evidence never lives only in session memory.

---

## 8. Repository Implementation Map

```text
KMP-scaffold/
├── .github/
│   ├── actions/
│   │   └── evaluate/
│   │       └── action.yml                        # Tool-agnostic composite quality gate
│   ├── instructions/
│   │   └── evaluation-tuning.instructions.md     # Evaluation/tuning rules for gate & domain code
│   ├── skills/
│   │   └── root-cause-triage/
│   │       └── SKILL.md                          # Symptom → cause → lever playbook
│   └── workflows/
│       ├── ci.yml                                # build + quality-gate job wiring
│       ├── quality-gate.yml                      # Reusable workflow entry point
│       └── codeql.yml                            # Code scanning signal
├── .github/dependabot.yml                        # Dependency review signal
├── config/detekt/
│   ├── detekt.yml                                # Default rules, warnings-as-errors
│   └── detekt-baseline.xml                       # Empty on purpose (zero findings)
└── shared/src/commonMain/kotlin/com/example/shared/
    ├── domain/model/EvaluationModels.kt          # Signals, levers, signatures, report, record
    ├── domain/usecase/DiagnoseRootCauseUseCase.kt
    ├── domain/usecase/EvaluateRunUseCase.kt
    ├── domain/usecase/RecordEvaluationUseCase.kt
    ├── domain/repository/EvaluationRecordRepository.kt
    └── data/repository/InMemoryEvaluationRecordRepository.kt
```

---

## 9. Reusing This Scaffold in Another Project

The gate assumes no language, so three files move freely:

1. `.github/actions/evaluate/action.yml`
2. `.github/workflows/quality-gate.yml`
3. `.github/dependabot.yml` (adjust ecosystems as needed)

Call it with whatever commands the target project uses:

```yaml
jobs:
  quality-gate:
    uses: ./.github/workflows/quality-gate.yml
    with:
      apagar_lint: ./gradlew ktlintCheck detekt
      apagar_scan: ./gradlew dependencyCheckAnalyze
      apagar_fail_on_error: true
      apagar_setup_java: true
      apagar_comment: true
```

The Kotlin slice only if the target is Kotlin; otherwise port the model
(`EvaluationModels.kt`) to the local language.

---

## 10. Validation

```bash
# Pure-Kotlin evaluation logic + root-cause/precedence tests
./gradlew :shared:assemble :shared:jvmTest

# Lint signal (zero findings expected; regenerate debt with `:shared:detektBaseline` if porting)
./gradlew :shared:detekt

# Workflow / action / config sanity
python3 -c "import yaml,glob; [yaml.safe_load(open(f)) for f in glob.glob('.github/workflows/*.yml')+['.github/actions/evaluate/action.yml','.github/dependabot.yml']]"
```
