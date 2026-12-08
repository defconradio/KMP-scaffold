package com.example.shared.domain.usecase

import com.example.shared.domain.model.EvaluationEvidence
import com.example.shared.domain.model.EvaluationRecord
import com.example.shared.domain.model.FailureSignature
import com.example.shared.domain.repository.EvaluationRecordRepository

/**
 * Evaluates a run and persists a durable, keyed record of the evidence.
 *
 * [key] follows the Domain 3 convention (`branch@shortSha`) so a later run can look up the previous
 * evaluation with [EvaluationRecordRepository.latest] and compare evidence across commits instead of
 * relying on memory of what failed last time.
 */
class RecordEvaluationUseCase(
    private val repository: EvaluationRecordRepository,
    private val evaluateRun: EvaluateRunUseCase = EvaluateRunUseCase(),
) {

    suspend operator fun invoke(
        key: String,
        signals: List<EvaluationEvidence>,
        symptoms: List<FailureSignature> = emptyList(),
        recordedAtEpochMillis: Long,
    ): EvaluationRecord {
        val record = EvaluationRecord(
            key = key,
            report = evaluateRun(signals, symptoms),
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
        repository.save(record)
        return record
    }
}
