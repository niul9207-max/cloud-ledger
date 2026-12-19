package com.example.yunzhangben.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.yunzhangben.YunZhangBenApp
import com.example.yunzhangben.data.remote.UnauthorizedException

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as YunZhangBenApp).container
        return try {
            val result = container.syncEngine.syncAll()
            if (result.failed > 0 || result.remaining > 0) Result.retry() else Result.success()
        } catch (e: UnauthorizedException) {
            // 会话已清，UI 会回登录页，不需要无限重试
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
