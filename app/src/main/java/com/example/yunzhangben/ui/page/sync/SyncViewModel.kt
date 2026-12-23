package com.example.yunzhangben.ui.page.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yunzhangben.data.local.SessionManager
import com.example.yunzhangben.data.local.SettingsStore
import com.example.yunzhangben.data.model.Budget
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.remote.UnauthorizedException
import com.example.yunzhangben.data.remote.toServerMessage
import com.example.yunzhangben.data.repository.AuthRepository
import com.example.yunzhangben.data.repository.BillRepository
import com.example.yunzhangben.data.repository.BudgetRepository
import com.example.yunzhangben.data.repository.CategoryRepository
import com.example.yunzhangben.data.sync.SyncEngine
import com.example.yunzhangben.ui.format.nowMonth
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SyncViewModel(
    private val billRepository: BillRepository,
    private val budgetRepository: BudgetRepository,
    categoryRepository: CategoryRepository,
    private val settingsStore: SettingsStore,
    sessionManager: SessionManager,
    private val authRepository: AuthRepository,
    private val syncEngine: SyncEngine
) : ViewModel() {

    val pending: StateFlow<Int> = billRepository.pendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val synced: StateFlow<Int> = billRepository.syncedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val failed: StateFlow<Int> = billRepository.failedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val lastSyncAt: StateFlow<Long> = settingsStore.lastSyncAt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val serverUrl: StateFlow<String> = settingsStore.serverUrl
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            com.example.yunzhangben.data.local.SettingsStore.DEFAULT_SERVER_URL
        )

    val userId: StateFlow<String> = sessionManager.sessionFlow
        .map { it?.userId?.ifBlank { "demo" } ?: "demo" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "demo")

    val categories: StateFlow<List<Category>> = categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budget: StateFlow<Long> = budgetRepository.observe(nowMonth())
        .map { it?.totalAmount ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun sync() {
        if (_syncing.value) return
        _syncing.value = true
        viewModelScope.launch {
            try {
                val result = syncEngine.syncAll()
                val text = if (result.remaining == 0) {
                    "同步完成：上传 " + result.uploaded + " 条，拉取 " + result.pulled + " 条"
                } else {
                    "部分完成：上传 " + result.uploaded + "，失败 " + result.failed + "，剩余 " + result.remaining
                }
                _messages.send(text)
            } catch (e: UnauthorizedException) {
                _messages.send("登录已过期，已退出")
            } catch (e: Exception) {
                _messages.send("同步失败：" + e.toServerMessage())
            } finally {
                _syncing.value = false
            }
        }
    }

    fun saveServerUrl(raw: String) {
        viewModelScope.launch {
            settingsStore.setServerUrl(raw)
            _messages.send("服务器地址已保存")
        }
    }

    fun clearLocalData() {
        viewModelScope.launch {
            billRepository.clearAll()
            budgetRepository.clearAll()
            _messages.send("已清空本地账单与预算（云端数据会在下次同步时重新拉取）")
        }
    }

    fun saveBudget(cents: Long) {
        viewModelScope.launch {
            budgetRepository.save(Budget(month = nowMonth(), totalAmount = cents))
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    companion object {
        fun factory(
            billRepository: BillRepository,
            budgetRepository: BudgetRepository,
            categoryRepository: CategoryRepository,
            settingsStore: SettingsStore,
            sessionManager: SessionManager,
            authRepository: AuthRepository,
            syncEngine: SyncEngine
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SyncViewModel(
                    billRepository, budgetRepository, categoryRepository,
                    settingsStore, sessionManager, authRepository, syncEngine
                )
            }
        }
    }
}
