package com.example.shared.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Reference multiplatform MVVM ViewModel using [StateFlow] for persistent screen state
 * and a [Channel]-backed [Flow] for one-off UI events.
 */
class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events: Flow<HomeEvent> = _events.receiveAsFlow()

    fun onIncrementTap() {
        _uiState.update { state -> state.copy(tapCount = state.tapCount + 1) }
    }

    fun onNavigateToTradeClicked() {
        viewModelScope.launch {
            _events.send(HomeEvent.NavigateToTrade)
        }
    }
}

