package com.example.yunzhangben.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yunzhangben.data.local.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data object LoggedIn : SessionState
}

class AppViewModel(sessionManager: SessionManager) : ViewModel() {

    val state: StateFlow<SessionState> = sessionManager.sessionFlow
        .map { session ->
            if (session != null && !session.isExpired()) SessionState.LoggedIn
            else SessionState.LoggedOut
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SessionState.Loading
        )

    companion object {
        fun factory(sessionManager: SessionManager): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { AppViewModel(sessionManager) }
            }
    }
}
