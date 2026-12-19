package com.example.yunzhangben

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.yunzhangben.data.local.Session
import kotlinx.coroutines.runBlocking

/**
 * 仅 Debug 包可用：把当前会话的过期时间改到过去，用于验收「冷启动跳登录」。
 * adb shell am broadcast -a com.example.yunzhangben.DEBUG_EXPIRE -p com.example.yunzhangben
 */
class DebugExpireReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val container = (context.applicationContext as YunZhangBenApp).container
        runBlocking {
            val session = container.sessionManager.current() ?: return@runBlocking
            container.sessionManager.save(
                Session(
                    token = session.token,
                    refreshToken = session.refreshToken,
                    userId = session.userId,
                    expireAt = System.currentTimeMillis() - 1000
                )
            )
        }
    }

    companion object {
        const val ACTION = "com.example.yunzhangben.DEBUG_EXPIRE"
    }
}
