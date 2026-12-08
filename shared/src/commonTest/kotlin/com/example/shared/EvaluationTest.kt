package com.example.shared

import com.example.shared.data.repository.InMemoryEvaluationRecordRepository
import com.example.shared.domain.model.EvaluationEvidence
import com.example.shared.domain.model.EvaluationSignal
import com.example.shared.domain.model.FailureSignature
import com.example.shared.domain.model.RootCause
import com.example.shared.domain.model.TuningLever
import com.example.shared.domain.usecase.DiagnoseRootCauseUseCase
import com.example.shared.domain.usecase.EvaluateRunUseCase
import com.example.shared.domain.usecase.RecordEvaluationUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EvaluationTest {

    private val passed = EvaluationEvidence(EvaluationSignal.TESTS, passed = true)
    private val failedLint = EvaluationEvidence(
        EvaluationSignal.LINT_TYPECHECK,
        passed = false,
        detail = "unused import in Foo.kt",
    )

    @Test
    fun healthyReportWhenAllSignalsPass() {
        val report = EvaluateRunUseCase()(signals = listOf(passed))

        assertTrue(report.isHealthy)
        assertTrue(report.failedSignals.isEmpty())
        assertTrue(report.recommendations.isEmpty())
    }

    @Test
    fun failedSignalMakesReportUnhealthy() {
        val report = EvaluateRunUseCase()(signals = listOf(passed, failedLint))

        assertFalse(report.isHealthy)
        assertEquals(listOf(failedLint), report.failedSignals)
        assertEquals("unused import in Foo.kt", report.failedSignals.single().detail)
    }

    @Test
    fun rootCauseMapsSymptomToLeverAndFix() {
        val finding = DiagnoseRootCauseUseCase()(FailureSignature.WRONG_FILES_EDITED)

        assertEquals(RootCause.SCOPE_TOO_BROAD, finding.cause)
        assertEquals(TuningLever.TOOL_SCOPE, finding.lever)
        assertTrue(finding.fix.isNotBlank())
    }

    @Test
    fun recommendationsAreOrderedByTuningPrecedence() {
        // Model choice (order 8) must never come before instructions (order 2), even if listed first.
        val report = EvaluateRunUseCase()(
            signals = listOf(failedLint),
            symptoms = listOf(FailureSignature.STALE_STYLE, FailureSignature.STALE_STYLE),
        )

        assertEquals(1, report.recommendations.size)
        assertEquals(TuningLever.INSTRUCTIONS, report.recommendations.single().lever)
    }

    @Test
    fun recommendationsDeduplicateByLever() {
        val report = EvaluateRunUseCase()(
            signals = listOf(failedLint),
            symptoms = listOf(
                FailureSignature.INTERACTIVE_PROMPT_IN_CI,
                FailureSignature.SHARED_BRANCH_CONFLICT,
                FailureSignature.ARTIFACT_MISSING,
            ),
        )

        // All three symptoms belong to the WORKFLOW lever; only one recommendation should surface.
        assertEquals(1, report.recommendations.size)
        assertEquals(TuningLever.WORKFLOW, report.recommendations.single().lever)
    }

    @Test
    fun recordPersistsLatestByKey() = runTest {
        val repository = InMemoryEvaluationRecordRepository()
        val record = RecordEvaluationUseCase(repository)

        assertNull(repository.latest("feat/x@aaa111"))

        record(
            key = "feat/x@aaa111",
            signals = listOf(failedLint),
            symptoms = listOf(FailureSignature.ARTIFACT_MISSING),
            recordedAtEpochMillis = 1,
        )

        val stored = repository.latest("feat/x@aaa111")
        assertEquals("feat/x@aaa111", stored?.key)
        assertFalse(stored!!.report.isHealthy)
        assertEquals(TuningLever.WORKFLOW, stored.report.recommendations.single().lever)
    }
}
