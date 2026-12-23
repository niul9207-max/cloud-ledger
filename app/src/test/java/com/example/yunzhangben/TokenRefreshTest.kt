package com.example.yunzhangben

import com.example.yunzhangben.data.local.Session
import com.example.yunzhangben.data.remote.ApiService
import com.example.yunzhangben.data.remote.AuthInterceptor
import com.example.yunzhangben.data.remote.TokenAuthenticator
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TokenRefreshTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun refreshesTokenOn401AndRetriesRequest() = runBlocking {
        var session = Session("old-token", "refresh-1", "u", Long.MAX_VALUE)
        val base = server.url("/").toString()

        server.enqueue(MockResponse().setResponseCode(401).setBody("{\"code\":401,\"message\":\"expired\"}"))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                "{\"code\":0,\"message\":\"ok\",\"data\":{\"token\":\"new-token\",\"refreshToken\":\"refresh-2\",\"userId\":\"u\",\"expireAt\":9999999999999}}"
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody("{\"code\":0,\"message\":\"ok\",\"data\":[]}"))

        val authenticator = TokenAuthenticator(
            sessionProvider = { session },
            onRefreshed = { session = it },
            serverUrlProvider = { base }
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor { session.token })
            .authenticator(authenticator)
            .build()
        val api = Retrofit.Builder()
            .baseUrl(base)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)

        val result = api.pullBills()
        assertEquals(0, result.code)
        assertEquals("new-token", session.token)
        assertEquals("refresh-2", session.refreshToken)

        assertEquals("/bills?since=0", server.takeRequest().path)
        assertEquals("/auth/refresh", server.takeRequest().path)
        val retried = server.takeRequest()
        assertEquals("Bearer new-token", retried.getHeader("Authorization"))
    }
}
