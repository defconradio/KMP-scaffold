# Agent Plan: GH-600 Domains 1–4 KMP, Android & Compose Hardening

**Branch:** `feat/gh-600-kmp-compose-hardening`
**Base:** `master` (`64b914a`)
**Goal:** Close remaining GH-600 Domains 1–4 gaps across Android, Compose Multiplatform, and KMP targets (JVM, Android, iOS, Wasm) so CI evidence, static analysis, agent guardrails, and state persistence match production KMP + Compose best practices.

---

## Scope & Autonomy Level
- **Autonomy Level:** Medium (CI workflow hardening, Detekt + Compose lint rules, agent/instruction scope updates, and documentation/persistence parity; no breaking changes to existing domain or UI behavior).
- **Inputs:**
  - Current `master` state with GH-600 Domains 1–4 and MVVM KMP scaffold refactor merged.
  - `.github/copilot-instructions.md` and `.github/instructions/*.instructions.md`.
- **Target Outputs:**
  - Updated CI & quality-gate workflows (`.github/workflows/ci.yml`, `.github/workflows/copilot-setup-steps.yml`).
  - Updated agent & instruction configs (`.github/agents/`, `.github/instructions/`, `.github/mcp.json`).
  - Compose-aware Detekt rules & expanded source-set coverage (`gradle/libs.versions.toml`, `config/detekt/detekt.yml`, `shared/build.gradle.kts`, `androidApp/build.gradle.kts`, `composeApp/build.gradle.kts`).
  - Documented Compose/Android UI state tiers and optional Wasm persistence adapter.

## Boundaries
- **Touched:** `.github/**`, `config/detekt/**`, `docs/**`, `gradle/libs.versions.toml`, `shared/build.gradle.kts`, `androidApp/build.gradle.kts`, `composeApp/build.gradle.kts`, and any Kotlin files requiring fixes for newly enabled Compose/Android lint rules.
- **Forbidden:** Secrets, keystores (`*.jks`, `*.keystore`), `signing.properties`, `local.properties`, `*.scp`, direct pushes to `master`, or suppressing real Detekt/Lint findings with baseline debt.
- **Preserved:** Pure-Kotlin `shared/src/commonMain/kotlin/.../domain/` isolation, tool-agnostic `.github/actions/evaluate/action.yml` and `.github/workflows/quality-gate.yml`, and `Shared.xcframework` compatibility.

---

## Phased Implementation Plan

### Phase 1: Domain 1 & Domain 4 — CI Signal & Evidence Hardening
1. **Fix test evidence upload ordering and fail-loudly policy (`.github/workflows/ci.yml`):**
   - Move `Upload test evidence` to run **after** `Run Tests (Wasm)` so JVM, Android, and Wasm test reports are all captured in the `test-reports` artifact.
   - Change `if-no-files-found: ignore` → `if-no-files-found: error` to align with `evaluation-tuning.instructions.md` ("Fail loudly on missing evidence").
2. **Add Android Lint & Android unit tests to CI (`.github/workflows/ci.yml`):**
   - Run `./gradlew :androidApp:lintDebug :androidApp:testDebugUnitTest` in the `build` job so `lint { abortOnError = true }` in `androidApp/build.gradle.kts` is actually enforced on every PR.
3. **Add iOS compilation check (optional / cost-controlled):**
   - Add an `ios-compile` job running `./gradlew :shared:compileKotlinIosArm64 :shared:compileKotlinIosSimulatorArm64`.
     *Delivered on `ubuntu-latest` on every PR (see `docs/ruleset.md`); Kotlin/Native cross-compiles the
     Apple targets from Linux, so the original `macos-latest` + `push`-only design was unnecessary.*

### Phase 2: Domain 4 — Compose Static Analysis & Multi-Module Detekt Coverage
1. **Add Compose Detekt ruleset (`io.nlopez.compose.rules:detekt`):**
   - Register the dependency in `gradle/libs.versions.toml` and wire `detektPlugins(libs.compose.rules.detekt)` so Compose anti-patterns (missing `Modifier` parameter, mutable state in composition, unstable collections/lambdas, improper `ViewModel` forwarding) are enforced by `quality-gate / quality-gate`.
   - Tune `config/detekt/detekt.yml` only where strictly required for Compose Multiplatform conventions while keeping `maxIssues: 0`, `warningsAsErrors: true`, and an empty `detekt-baseline.xml`.
2. **Expand Detekt coverage beyond `shared/` main sources:**
   - Include `shared/src/commonTest/kotlin`, `androidApp/src/main/java`, and `composeApp/src/wasmJsMain/kotlin` (either via module-level Detekt tasks aggregated in `apagar_lint` or a root Detekt check).
   - Fix any legitimate findings surfaced; do not add baseline entries.
3. **Clean up stale baseline comment (`shared/build.gradle.kts`):**
   - Update the `detekt { baseline = ... }` comment to reflect that `detekt-baseline.xml` is intentionally kept empty per Domain 4 policy.

### Phase 3: Domain 2 — Agent, Instruction & Tool Least-Privilege Alignment
1. **Expand architecture & reviewer scope to `androidApp/**`:**
   - Update `.github/instructions/kmp-architecture.instructions.md` frontmatter to `applyTo: "{shared/**,composeApp/**,androidApp/**}"`.
   - Update `.github/agents/kmp-reviewer.agent.md` to also inspect `androidApp/` (Compose host, Koin Android wiring, ProGuard/lint config).
2. **Align `kmp-implementer` verification command (`.github/agents/kmp-implementer.agent.md`):**
   - Include `./gradlew :shared:detekt` (matching the required `quality-gate / quality-gate` check) and target-specific checks (`:androidApp:assembleDebug :androidApp:lintDebug` or `:composeApp:wasmJsBrowserDistribution`) when UI/target code changes.
3. **Tighten MCP tool scope (`.github/mcp.json`):**
   - Replace `"tools": ["*"]` with an explicit least-privilege allowlist of GitHub MCP tools needed for PR/issue/check workflows.
4. **Improve agent environment warming (`.github/workflows/copilot-setup-steps.yml`):**
   - Warm Android/Compose/shared dependencies (e.g., `./gradlew :shared:dependencies :androidApp:dependencies --no-daemon`) so coding agents have cached artifacts before running local verification.

### Phase 4: Domain 3 — Compose UI State Tiers & Wasm Persistence Parity
1. **Document Compose/Android UI state tiers (`.github/instructions/state-persistence.instructions.md` and/or `docs/GH-600-Domain-3-Memory-State-Guide.md`):**
   - Explicitly map the app-level state hierarchy alongside agent/session memory:
     - Ephemeral UI state: `remember` / `rememberSaveable`.
     - Screen/feature state: `ViewModel` (`StateFlow<UiState>` + `Channel` one-off events).
     - Durable device state: `datastore-preferences-core` (Android/iOS/JVM) behind a `domain/repository` port.
2. **Wasm persistence parity (optional follow-up):**
   - Evaluate adding a lightweight `wasmJsMain` key-value persistence adapter (backed by `window.localStorage` / `sessionStorage`) behind a shared repository interface so `wasmJsMain` has parity with `androidMain`, `iosMain`, and `jvmMain`.

---

## Multiplatform & Security Risks
- **Detekt + Compose rules compatibility:** Verify `io.nlopez.compose.rules:detekt` matches the Detekt version in `gradle/libs.versions.toml` and Kotlin 2.3.21.
- **CI runtime budget:** Adding `:androidApp:lintDebug` and iOS compilation increases CI minutes; keep the iOS check scoped or path-filtered if needed.
- **MCP allowlist:** Confirm exact tool names exported by `@modelcontextprotocol/server-github` before restricting `.github/mcp.json` so agent PR/issue reads do not break.

---

## Validation Criteria
- [x] `./gradlew :shared:assemble :shared:jvmTest :shared:testDebugUnitTest :shared:detekt :androidApp:detekt :composeApp:detekt` passes with zero warnings/findings and empty `detekt-baseline.xml`.
- [x] `./gradlew :androidApp:assembleDebug :androidApp:lintDebug :androidApp:testDebugUnitTest` passes.
- [x] `./gradlew :composeApp:wasmJsBrowserDistribution` passes.
- [x] CI `build` job uploads `test-reports` with `if-no-files-found: error` after JVM, Android, and Wasm tests complete.
- [ ] `quality-gate / quality-gate` passes on the PR and posts the evidence comment.
- [ ] PR opened using `.github/pull_request_template.md` targeting `master`.

