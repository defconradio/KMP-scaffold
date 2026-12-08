package com.example.shared

import com.example.shared.presentation.home.HomeEvent
import com.example.shared.presentation.home.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateContainsSharedGreetingAndZeroTaps() {
        val viewModel = HomeViewModel()
        assertEquals(Greeting.MESSAGE, viewModel.uiState.value.greeting)
        assertEquals(0, viewModel.uiState.value.tapCount)
    }

    @Test
    fun onIncrementTapUpdatesUiState() {
        val viewModel = HomeViewModel()
        viewModel.onIncrementTap()
        viewModel.onIncrementTap()
        assertEquals(2, viewModel.uiState.value.tapCount)
    }

    @Test
    fun onNavigateToTradeClickedEmitsOneOffEvent() = runTest(testDispatcher) {
        val viewModel = HomeViewModel()
        viewModel.onNavigateToTradeClicked()
        testScheduler.advanceUntilIdle()
        assertEquals(HomeEvent.NavigateToTrade, viewModel.events.first())
    }
}

