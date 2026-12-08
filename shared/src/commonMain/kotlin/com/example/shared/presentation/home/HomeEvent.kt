package com.example.shared.presentation.home

/**
 * One-off UI events emitted by [HomeViewModel] via a buffered [kotlinx.coroutines.channels.Channel]
 * so navigation and transient effects are never re-triggered on configuration changes.
 */
sealed interface HomeEvent {
    data object NavigateToTrade : HomeEvent
}

