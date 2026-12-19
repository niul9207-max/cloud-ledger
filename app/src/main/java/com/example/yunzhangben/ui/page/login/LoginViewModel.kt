package com.example.yunzhangben.ui.page.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yunzhangben.data.remote.ApiException
import com.example.yunzhangben.data.remote.toServerMessage
import com.example.yunzhangben.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val username: String = "demo",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null
)

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUsernameChange(value: String) = _uiState.update { it.copy(username = value, error = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }

    fun submit() {
        val state = _uiState.value
        when {
            state.username.isBlank() -> {
                _uiState.update { it.copy(error = "请输入账号") }
                return
            }
            state.password.length < 6 -> {
                _uiState.update { it.copy(error = "密码至少 6 位") }
                return
            }
        }
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repository.login(state.username, state.password)
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = when (e) {
                                is ApiException -> e.message
                                else -> e.toServerMessage()
                            }
                        )
                    }
                }
                .onSuccess {
                    _uiState.update { it.copy(loading = false, password = "") }
                }
        }
    }

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { LoginViewModel(repository) } }
    }
}
