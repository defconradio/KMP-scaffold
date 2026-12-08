# MVVM KMP Android Scaffold Refactor Plan

**Branch:** `feat/mvvm-kmp-scaffold-refactor`
**Goal:** Align the KMP + Android + Compose Multiplatform scaffold with modern MVVM, Clean Architecture, and Gradle best practices while preserving all targets (Android, JVM, iOS, Wasm) and GH-600 Domains 1–4 gates.

## Scope & Phases

### Phase 1: Version Catalog & Build Configuration Hygiene
- Clean `gradle/libs.versions.toml`:
  - Remove Android-only Hilt entries (`hilt`, `androidxHilt`, `hilt-android`, `hilt-compiler`, `androidx-hilt-*`, `plugins.hilt`) to avoid DI conflicts with Koin 4.0.0.
  - Upgrade Coil 2 → Coil 3 KMP (`io.coil-kt.coil3:coil-compose`, `io.coil-kt.coil3:coil-network-ktor3`).
  - Replace Google `androidx.lifecycle:lifecycle-viewmodel` with JetBrains multiplatform Lifecycle (`org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose`, `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose`).
  - Align Kotlin 2.3.21 sibling versions: `kotlinxCoroutines` (`1.10.2`), `kotlinxSerializationJson` (`1.8.1`), `kotlinxDatetime` (`0.6.2`).
  - Replace `androidx-datastore-preferences` with KMP `androidx-datastore-preferences-core`.
  - Prune dead aliases (`navigationCompose`, `ktorClientJava`, `androidx-runtime-livedata`).
- Register `alias(libs.plugins.ksp) apply false` in root `build.gradle.kts` so target-scoped KSP processors can be enabled cleanly.
- Remove unnecessary JetBrains Compose dev Maven repository from `settings.gradle.kts`.
- Update `shared/build.gradle.kts`:
  - Add JetBrains Lifecycle ViewModel/Runtime Compose, Koin Compose/ViewModel, and Ktor Logging to `commonMain`.
  - Remove `compose.materialIconsExtended` from `commonMain` to reduce APK/Wasm size.
  - Switch `androidMain` Ktor engine from `cio` to `okhttp`.
  - Use `datastore-preferences-core` across `androidMain`, `iosMain`, `jvmMain` and remove duplicated `androidx-lifecycle-viewmodel`.
- Harden `androidApp/build.gradle.kts`:
  - Enable `buildConfig = true` for debug-gated logging.
  - Enable `isMinifyEnabled = true` and `isShrinkResources = true` for `release` with starter `androidApp/proguard-rules.pro`.
  - Enforce `lint { abortOnError = true }`.

### Phase 2: MVVM Reference Slice & Type-Safe Navigation
- Move `ScreenA`, `ScreenB`, `ScreenC` under `shared/src/commonMain/kotlin/com/example/shared/presentation/ui/screens/` for Clean Architecture package consistency.
- Upgrade `presentation/navigation/Screen.kt` to `@Serializable` type-safe routes (`HomeRoute`, `TradeRoute`, `ProfileRoute`, `SettingsRoute`) with `TopLevelDestination`.
- Add reference MVVM slice under `presentation/home/`:
  - `HomeUiState.kt` (immutable UI state)
  - `HomeEvent.kt` (sealed one-off events)
  - `HomeViewModel.kt` (`ViewModel` with `StateFlow<HomeUiState>` + `Channel`-backed `Flow<HomeEvent>`)
- Wire `viewModelOf(::HomeViewModel)` in `KoinModule.kt` and inject via `koinViewModel()` in `ScreenA` with stateless `ScreenAContent`.
- Add unit tests in `shared/src/commonTest/` (`HomeViewModelTest.kt`, updated `KoinModuleTest.kt`).

### Phase 3: Networking, Logging, Concurrency & Docs
- Gate `DebugAntilog()` behind `initLogger(isDebug: Boolean)` (keeping zero-arg `initLogger()` overload for Swift/Wasm callers) and pass `BuildConfig.DEBUG` from `AndroidApp`.
- Update `NetworkModule.kt`: remove `prettyPrint = true` on network `Json` and wire Ktor `Logging` to Napier with `Authorization` header sanitization.
- Guard `InMemoryEvaluationRecordRepository` with `kotlinx.coroutines.sync.Mutex` for multi-dispatcher thread safety.
- Keep `shared/` as UI+core host (preserving `iosApp/Frameworks/Shared.xcframework` and CI) and align `.github/copilot-instructions.md` to match the actual module structure.

## Verification Checklist
- [x] `./gradlew :shared:assemble :shared:jvmTest :shared:testDebugUnitTest :shared:detekt`
- [x] `./gradlew :androidApp:assembleDebug :androidApp:lintDebug`
- [x] `./gradlew :composeApp:wasmJsBrowserDistribution`
- [ ] `./gradlew :shared:wasmJsBrowserTest` (runs in CI with headless Chrome)

