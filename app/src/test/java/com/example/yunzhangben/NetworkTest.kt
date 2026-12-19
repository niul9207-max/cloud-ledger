package com.example.yunzhangben

import com.example.yunzhangben.data.remote.ApiClient
import com.example.yunzhangben.data.remote.ApiException
import com.example.yunzhangben.data.remote.ApiService
import com.example.yunzhangben.data.remote.unwrap
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.atomic.AtomicBoolean

class NetworkTest {

    private lateinit var server: MockWebServer
    private val cleared = AtomicBoolean(false)

    private fun api(token: String? = "unit-token"): ApiService {
        val client = okhttp3.OkHttpClient.Builder()
            .addInterceptor(com.example.yunzhangben.data.remote.AuthInterceptor { token })
            .addInterceptor(
                com.example.yunzhangben.data.remote.ErrorInterceptor { cleared.set(true) }
            )
            .build()
        return Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        cleared.set(false)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun requestCarriesAuthorizationHeader() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"code":0,"message":"ok","data":[]}""")
        )
        api().pullBills()
        val recorded = server.takeRequest()
        assertEquals("Bearer unit-token", recorded.getHeader("Authorization"))
    }

    @Test
    fun unauthorizedClearsSession() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(401)
                .setBody("""{"code":401,"message":"expired"}""")
        )
        try {
            api().pullBills()
            fail("should throw")
        } catch (e: Exception) {
            assertTrue(e.message!!.contains("expired") || e.message!!.contains("登录"))
        }
        assertTrue(cleared.get())
    }

    @Test
    fun businessErrorThrowsApiException() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"code":1002,"message":"账号或密码错误"}""")
        )
        try {
            api().pullBills().unwrap()
            fail("should throw")
        } catch (e: ApiException) {
            assertEquals(1002, e.code)
        }
    }
}
