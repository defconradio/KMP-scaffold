package com.example.shared.domain.usecase

import com.example.shared.domain.model.EvaluationEvidence
import com.example.shared.domain.model.EvaluationReport
import com.example.shared.domain.model.FailureSignature

/**
 * Builds an [EvaluationReport] from observed signals and the symptoms they expose.
 *
 * Signals answer "what failed"; symptoms answer "why". Composing the two here keeps the triage in one
 * deterministic place instead of scattering ad-hoc conclusions across review comments.
 */
class EvaluateRunUseCase(
    private val diagnoseRootCause: DiagnoseRootCauseUseCase = DiagnoseRootCauseUseCase(),
) {

    operator fun invoke(
        signals: List<EvaluationEvidence>,
        symptoms: List<FailureSignature> = emptyList(),
    ): EvaluationReport = EvaluationReport(
        signals = signals,
        findings = symptoms.map { diagnoseRootCause(it) },
    )
}
