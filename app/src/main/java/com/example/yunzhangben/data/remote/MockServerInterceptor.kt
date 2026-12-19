package com.example.yunzhangben.data.remote

import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * 本地假服务端：让 App 完全离线也能演示完整链路。
 * 真实项目里换成真实 baseUrl 即可，拦截器逻辑不变。
 */
class MockServerInterceptor(
    private val networkCheck: () -> Boolean = { true },
    private val gson: Gson = Gson()
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!networkCheck()) throw IOException("当前无网络连接")
        Thread.sleep(120)
        val path = request.url.encodedPath
        val auth = request.header("Authorization")

        val json = when {
            path == "/auth/login" && request.method == "POST" -> login(request)
            !path.startsWith("/auth/") && !isAuthorized(auth) -> envelope(
                401, "登录已过期", null
            )
            path == "/bills" && request.method == "GET" -> envelope(
                0, "ok", gson.toJson(MockDb.bills)
            )
            path == "/bills" && request.method == "POST" -> {
                val body = request.bodyString()
                val dto = gson.fromJson(body, BillDto::class.java)
                // 幂等：同一个 opId 永远返回同一个 cloudId，不产生重复账单
                val cloudId = MockDb.cloudByOpId.getOrPut(dto.opId) { "cloud-" + dto.opId }
                envelope(0, "ok", gson.toJson(UploadResult(cloudId, dto.opId)))
            }
            path.startsWith("/bills/") && request.method == "DELETE" -> envelope(0, "ok", null)
            else -> envelope(404, "not found", null)
        }
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(if (json.contains("\"code\":200")) 200 else 200)
            .message("OK")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun login(request: Request): String {
        val req = gson.fromJson(request.bodyString(), LoginRequest::class.java)
        if (req.username.isBlank() || req.password.length < 6) {
            return envelope(1001, "账号或密码格式不正确", null)
        }
        if (req.password != "123456") {
            return envelope(1002, "账号或密码错误", null)
        }
        val token = "mock-token-" + UUID.randomUUID().toString().take(8)
        return envelope(
            0, "ok", gson.toJson(
                LoginResponse(
                    token = token,
                    refreshToken = "refresh-" + token,
                    userId = req.username,
                    expireAt = System.currentTimeMillis() + 7L * 24 * 3600 * 1000
                )
            )
        )
    }

    private fun isAuthorized(auth: String?): Boolean =
        !auth.isNullOrBlank() && auth != "Bearer null" && auth.startsWith("Bearer ")

    private fun envelope(code: Int, message: String, data: String?): String =
        if (data == null) "{\"code\":$code,\"message\":\"$message\"}"
        else "{\"code\":$code,\"message\":\"$message\",\"data\":$data}"

    private fun Request.bodyString(): String =
        body?.let { Buffer().also { buffer -> it.writeTo(buffer) }.readUtf8() } ?: ""
}

object MockDb {
    val bills: List<BillDto> = emptyList()
    val cloudByOpId = ConcurrentHashMap<String, String>()
}
