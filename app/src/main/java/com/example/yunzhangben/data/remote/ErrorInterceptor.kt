package com.example.yunzhangben.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class UnauthorizedException : IOException("登录已过期，请重新登录")

/**
 * 统一拦截 401：清本地会话并抛出 UnauthorizedException。
 * 业务码（code != 0）在 [unwrap] 里处理。
 */
class ErrorInterceptor(
    private val onUnauthorized: () -> Unit
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == 401 || isBusinessUnauthorized(response)) {
            response.close()
            onUnauthorized()
            throw UnauthorizedException()
        }
        return response
    }

    private fun isBusinessUnauthorized(response: Response): Boolean {
        if (response.code != 200) return false
        val source = response.body?.source() ?: return false
        source.request(Long.MAX_VALUE)
        return source.buffer.clone().readUtf8().contains("\"code\":401")
    }
}
