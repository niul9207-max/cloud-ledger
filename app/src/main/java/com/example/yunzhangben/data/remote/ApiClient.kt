package com.example.yunzhangben.data.remote

import com.example.yunzhangben.BuildConfig
import okhttp3.Authenticator
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    fun create(
        tokenProvider: () -> String?,
        onUnauthorized: () -> Unit,
        serverUrlProvider: () -> String,
        authenticator: Authenticator? = null
    ): ApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(tokenProvider))
            .addInterceptor(DynamicBaseUrlInterceptor(serverUrlProvider))
            .addInterceptor(ErrorInterceptor(onUnauthorized))
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
                else HttpLoggingInterceptor.Level.NONE
            })
            .apply { if (authenticator != null) authenticator(authenticator) }
            .build()

        return Retrofit.Builder()
            .baseUrl("http://localhost/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
