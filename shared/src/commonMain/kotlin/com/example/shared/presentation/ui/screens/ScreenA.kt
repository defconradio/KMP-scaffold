package com.example.shared.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shared.presentation.home.HomeEvent
import com.example.shared.presentation.home.HomeUiState
import com.example.shared.presentation.home.HomeViewModel
import com.example.shared.resources.Res
import com.example.shared.resources.shared_greeting
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ScreenA(
    onNavigateToTrade: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateToTrade by rememberUpdatedState(onNavigateToTrade)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.NavigateToTrade -> currentOnNavigateToTrade()
            }
        }
    }

    ScreenAContent(
        uiState = uiState,
        onIncrementTap = viewModel::onIncrementTap,
        onNavigateToTrade = viewModel::onNavigateToTradeClicked,
        modifier = modifier,
    )
}

@Composable
fun ScreenAContent(
    uiState: HomeUiState,
    onIncrementTap: () -> Unit,
    onNavigateToTrade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(Res.string.shared_greeting))
        Spacer(modifier = Modifier.height(8.dp))
        Text("${uiState.greeting} (taps: ${uiState.tapCount})")
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(onClick = onIncrementTap) {
            Text("Increment")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onNavigateToTrade) {
            Text("Go to Screen B")
        }
    }
}

