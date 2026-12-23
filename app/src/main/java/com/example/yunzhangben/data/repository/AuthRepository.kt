package com.example.yunzhangben.data.repository

import com.example.yunzhangben.data.local.Session
import com.example.yunzhangben.data.local.SessionManager
import com.example.yunzhangben.data.remote.ApiService
import com.example.yunzhangben.data.remote.ChangePasswordRequest
import com.example.yunzhangben.data.remote.LoginRequest
import com.example.yunzhangben.data.remote.requireOk
import com.example.yunzhangben.data.remote.unwrap

class AuthRepository(
    private val api: ApiService,
    private val sessionManager: SessionManager
) {

    suspend fun login(username: String, password: String): Result<Unit> = try {
        val data = api.login(LoginRequest(username.trim(), password)).unwrap()
        sessionManager.save(
            Session(
                token = data.token,
                refreshToken = data.refreshToken,
                userId = data.userId,
                expireAt = data.expireAt
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> = try {
        api.changePassword(ChangePasswordRequest(oldPassword, newPassword)).requireOk()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun logout() = sessionManager.clear()
}
