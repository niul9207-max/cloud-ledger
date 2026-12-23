package com.example.yunzhangben.di

import android.content.Context
import com.example.yunzhangben.data.db.AppDatabase
import com.example.yunzhangben.data.local.SessionManager
import com.example.yunzhangben.data.local.SettingsStore
import com.example.yunzhangben.data.remote.ApiClient
import com.example.yunzhangben.data.remote.ApiService
import com.example.yunzhangben.data.remote.TokenAuthenticator
import com.example.yunzhangben.data.repository.AuthRepository
import com.example.yunzhangben.data.repository.BillRepository
import com.example.yunzhangben.data.repository.BudgetRepository
import com.example.yunzhangben.data.repository.CategoryRepository
import com.example.yunzhangben.data.sync.SyncEngine

/**
 * 轻量手动依赖容器（等价 Hilt Module 的作用，省掉注解处理链路）。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    val database: AppDatabase = AppDatabase.build(appContext)
    val sessionManager = SessionManager(appContext)
    val settingsStore = SettingsStore(appContext)

    private val tokenAuthenticator = TokenAuthenticator(
        sessionProvider = { sessionManager.currentBlocking() },
        onRefreshed = { sessionManager.saveBlocking(it) },
        serverUrlProvider = { settingsStore.serverUrlBlocking() }
    )

    val api: ApiService = ApiClient.create(
        tokenProvider = { sessionManager.currentTokenBlocking() },
        onUnauthorized = { sessionManager.clearBlocking() },
        serverUrlProvider = { settingsStore.serverUrlBlocking() },
        authenticator = tokenAuthenticator
    )

    val authRepository = AuthRepository(api, sessionManager)
    val billRepository = BillRepository(database.billDao())
    val syncEngine = SyncEngine(
        billRepository = billRepository,
        api = api,
        settingsStore = settingsStore
    )
    val categoryRepository = CategoryRepository(database.categoryDao(), database.billDao())
    val budgetRepository = BudgetRepository(database.budgetDao())
}
