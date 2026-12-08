package com.example.shared.presentation.home

import com.example.shared.Greeting

/**
 * Immutable UI state for the Home screen following Unidirectional Data Flow (UDF).
 */
data class HomeUiState(
    val greeting: String = Greeting.MESSAGE,
    val tapCount: Int = 0,
)

