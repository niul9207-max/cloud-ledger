package com.example.yunzhangben.data.remote

import com.example.yunzhangben.data.local.Session
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * 401 时用 refreshToken 换新 access token 并重放原请求。
 * 刷新失败返回 null，交给 ErrorInterceptor 清会话回登录页。
 */
class TokenAuthenticator(
    private val sessionProvider: () -> Session?,
    private val onRefreshed: (Session) -> Unit,
    private val serverUrlProvider: () -> String
) : Authenticator {

    private val refreshApi: ApiService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .addInterceptor(DynamicBaseUrlInterceptor(serverUrlProvider))
            .build()
        Retrofit.Builder()
            .baseUrl("http://localhost/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null
        val failedSession = sessionProvider() ?: return null
        if (failedSession.refreshToken.isBlank()) return null

        synchronized(this) {
            val latest = sessionProvider()
            if (latest != null && latest.token != failedSession.token) {
                return retryWith(response.request, latest.token)
            }
            val newSession = try {
                runBlocking {
                    val data = refreshApi.refresh(RefreshRequest(failedSession.refreshToken)).unwrap()
                    Session(
                        token = data.token,
                        refreshToken = data.refreshToken,
                        userId = data.userId,
                        expireAt = data.expireAt
                    )
                }
            } catch (_: Exception) {
                null
            } ?: return null
            onRefreshed(newSession)
            return retryWith(response.request, newSession.token)
        }
    }

    private fun retryWith(request: Request, token: String): Request =
        request.newBuilder().header("Authorization", "Bearer " + token).build()

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
