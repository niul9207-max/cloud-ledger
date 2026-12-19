package com.example.yunzhangben.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.page.login.LoginScreen
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.Primary

@Composable
fun AppRoot(container: AppContainer) {
    val vm: AppViewModel = viewModel(factory = AppViewModel.factory(container.sessionManager))
    val state by vm.state.collectAsStateWithLifecycle()

    when (state) {
        SessionState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(Background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Primary)
            }
        }

        SessionState.LoggedOut -> LoginScreen(container)
        SessionState.LoggedIn -> MainScaffold(container)
    }
}
