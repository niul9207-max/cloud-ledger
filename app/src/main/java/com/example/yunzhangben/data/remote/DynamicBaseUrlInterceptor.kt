package com.example.yunzhangben.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 运行时把请求改写到用户配置的服务器地址：
 * 模拟器默认 http://10.0.2.2:3000/，真机/云服务器填局域网 IP 或 https 域名。
 */
class DynamicBaseUrlInterceptor(
    private val serverUrlProvider: () -> String
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val base = serverUrlProvider().trim().toHttpUrlOrNull()
            ?: return chain.proceed(original)

        val prefix = base.encodedPath.trimEnd('/')
        val path = prefix + original.url.encodedPath
        val newUrl = original.url.newBuilder()
            .scheme(base.scheme)
            .host(base.host)
            .port(base.port)
            .encodedPath(path)
            .build()

        return chain.proceed(original.newBuilder().url(newUrl).build())
    }
}
