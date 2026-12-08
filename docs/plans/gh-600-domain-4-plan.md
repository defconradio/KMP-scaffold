# Agent Plan: GH-600 Domain 4 Evaluation, Error Analysis & Tuning

## Goal
Implement GH-600 Domain 4 ("Evaluation, Error Analysis, and Tuning") in `KMP-scaffold` so the
repository can prove quality with evidence: a deterministic quality gate, a documented root-cause
table, an explicit tuning precedence, and durable evaluation records — with GitHub-native, auditable
boundaries.

## Scope & Autonomy Level
- **Autonomy Level:** Medium (new configuration, workflows, docs, and a bounded pure-Kotlin domain
  slice with unit tests; no changes to existing app behavior or public contracts beyond removing the
  sample `Greeting` class).
- **Inputs:** GH-600 Domain 4 requirements from the public study guide, the Domain 1–3 pattern already
  merged in this repository, and the `apagar-org` implementation for parity.
- **Outputs:**
  - `docs/GH-600-Domain-4-Evaluation-Guide.md` — domain reference guide.
  - `docs/plans/gh-600-domain-4-plan.md` — this durable plan artifact.
  - `CONTRIBUTING.md` — branch/PR flow and pre-PR local checks.
  - `.github/instructions/evaluation-tuning.instructions.md` — path-scoped evaluation/tuning rules.
  - `.github/skills/root-cause-triage/SKILL.md` — reusable failure-triage playbook.
  - `.github/actions/evaluate/action.yml` — tool-agnostic composite quality gate.
  - `.github/workflows/quality-gate.yml` — reusable workflow entry point.
  - `.github/workflows/codeql.yml` — code scanning signal.
  - `.github/dependabot.yml` — dependency review signal.
  - `config/detekt/detekt.yml` + `config/detekt/detekt-baseline.xml` — lint gate (empty baseline).
  - Kotlin domain slice under `shared/src/commonMain/kotlin/com/example/shared/domain/` + tests.

## Boundaries
- **Touched:** the files above; `.github/instructions/`, `.github/skills/`, `.github/workflows/`,
  `.github/actions/`, `.github/dependabot.yml`, `config/detekt/`, `docs/`, `README.md`,
  `gradle/libs.versions.toml`, `build.gradle.kts`, `shared/build.gradle.kts`.
- **Forbidden:** `.github/copilot-instructions.md` (Domain 1 contract), app-specific `apagar-org`
  concepts (Supabase, invoices, Vercel deploy, `org.apagar.*` package), `local.properties`, `*.scp`,
  credentials, keystores.
- **Preserved:** `durable-state.yml`, `copilot-setup-steps.yml`, `docs/examples/`,
  `scripts/serve_wasm.py`, and the existing Domain 1–3 docs are untouched.
- **No app code changes:** only the sample `Greeting` class is simplified (it tripped detekt); no
  behavior or public API changes.

## Steps
1. **Branch Isolation:** create `feat/gh-600-domain-4-evaluation-tuning` from `master`.
2. **Toolchain Parity:** bump Kotlin to `2.3.21` and Ktor to `3.6.2` to match `apagar-org` master.
3. **Domain Slice:** add `EvaluationModels.kt`, the three use cases, the repository port + in-memory
   implementation, and their Koin bindings in `shared/src/commonMain/kotlin/com/example/shared/`.
4. **Tests:** add `EvaluationTest.kt` covering health, root-cause mapping, precedence ordering,
   lever de-duplication, and keyed persistence.
5. **Lint Gate:** add the detekt plugin + config; fix all findings so the baseline ships empty.
6. **Quality Gate:** add the tool-agnostic composite action and the reusable workflow.
7. **Signals:** add `codeql.yml`, `dependabot.yml`, and wire the gate + test-evidence artifact into
   `ci.yml`.
8. **Instructions & Skill:** add the path-scoped evaluation rules and the triage skill.
9. **Guide, Plan, CONTRIBUTING, README:** author the docs and mark Domain 4 implemented.
10. **Validation:** run the build/tests/detekt and validate workflow YAML/JSON.
11. **Publish:** open a PR using `.github/pull_request_template.md`.

## Validation Criteria
- `./gradlew :shared:assemble :shared:jvmTest` passes.
- `./gradlew :shared:detekt` reports zero findings (empty baseline, not suppressed findings).
- Workflow YAML and `docs/ruleset.json` parse; the gate uses least-privilege `permissions`.
- Working tree contains only Domain 4 artifacts; no secrets, `apagar-org`-specific concepts, or
  `*.scp` files are staged.
