package com.example.shared.di

import com.example.shared.data.repository.InMemoryEvaluationRecordRepository
import com.example.shared.data.repository.InMemoryHandoffRepository
import com.example.shared.domain.repository.EvaluationRecordRepository
import com.example.shared.domain.repository.HandoffRepository
import com.example.shared.domain.usecase.ConsolidateHandoffsUseCase
import com.example.shared.domain.usecase.DetectOwnershipConflictsUseCase
import com.example.shared.domain.usecase.DiagnoseRootCauseUseCase
import com.example.shared.domain.usecase.EvaluatePreToolUseUseCase
import com.example.shared.domain.usecase.ExtractGitPushUseCase
import com.example.shared.domain.usecase.EvaluateRunUseCase
import com.example.shared.domain.usecase.PlanOrchestrationUseCase
import com.example.shared.domain.usecase.RecordEvaluationUseCase
import com.example.shared.domain.usecase.SelectGuardrailControlUseCase
import com.example.shared.presentation.home.HomeViewModel
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

fun initKoin(appDeclaration: KoinAppDeclaration = {}): KoinApplication = startKoin {
    appDeclaration()
    modules(platformModule, appModule, networkModule)
}

/**
 * Convenience overload for iOS (Swift) and Wasm entry points that do not need platform Koin DSL
 * or KoinApplication on their classpath.
 */
fun initKoin() {
    initKoin {}
}

/**
 * Initializes cross-platform Napier logging. Call once at app startup on each platform.
 * Only installs [DebugAntilog] when [isDebug] is true so release builds do not emit debug logs.
 */
fun initLogger(isDebug: Boolean) {
    if (isDebug) {
        Napier.base(DebugAntilog())
    }
}

/**
 * Convenience zero-arg overload for Swift/Wasm entry points.
 */
fun initLogger() {
    initLogger(isDebug = true)
}

// Shared application dependencies (repositories, use cases, view models)
val appModule = module {
    // GH-600 Domain 4: durable evaluation evidence
    single<EvaluationRecordRepository> { InMemoryEvaluationRecordRepository() }

    // GH-600 Domain 4: evaluation, error analysis, and tuning
    factory { DiagnoseRootCauseUseCase() }
    factory { EvaluateRunUseCase(diagnoseRootCause = get()) }
    factory { RecordEvaluationUseCase(repository = get(), evaluateRun = get()) }

    // GH-600 Domain 5: multi-agent coordination and durable handoffs
    single<HandoffRepository> { InMemoryHandoffRepository() }
    factory { DetectOwnershipConflictsUseCase() }
    factory { PlanOrchestrationUseCase() }
    factory { ConsolidateHandoffsUseCase() }

    // GH-600 Domain 6: guardrails and accountability
    factory { ExtractGitPushUseCase() }
    factory { EvaluatePreToolUseUseCase(extractGitPush = get()) }
    factory { SelectGuardrailControlUseCase() }

    // Reference MVVM ViewModel (lifecycle-scoped via koin-compose-viewmodel)
    viewModelOf(::HomeViewModel)
}
