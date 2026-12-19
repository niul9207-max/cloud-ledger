package com.example.yunzhangben

import com.example.yunzhangben.data.remote.ApiService
import com.example.yunzhangben.data.remote.BillDto
import com.example.yunzhangben.data.remote.MockServerInterceptor
import com.example.yunzhangben.data.remote.unwrap
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class IdempotencyTest {

    private fun api(): ApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor(com.example.yunzhangben.data.remote.AuthInterceptor { "test-token" })
            .addInterceptor(MockServerInterceptor(networkCheck = { true }))
            .build()
        return Retrofit.Builder()
            .baseUrl("https://mock.yunzhangben.local/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    @Test
    fun sameOpIdReturnsSameCloudId() = runBlocking {
        val service = api()
        val dto = BillDto(
            opId = "op-fixed-001",
            amount = 1234,
            categoryId = 1,
            date = "2026-12-02",
            updateTime = 1L
        )
        val first = service.uploadBill(dto).unwrap()
        val second = service.uploadBill(dto).unwrap()
        assertEquals(first.cloudId, second.cloudId)
    }

    @Test
    fun differentOpIdReturnsDifferentCloudId() = runBlocking {
        val service = api()
        val a = service.uploadBill(
            BillDto(opId = "op-a", amount = 1, categoryId = 1, date = "2026-12-02", updateTime = 1)
        ).unwrap()
        val b = service.uploadBill(
            BillDto(opId = "op-b", amount = 1, categoryId = 1, date = "2026-12-02", updateTime = 1)
        ).unwrap()
        assertNotEquals(a.cloudId, b.cloudId)
    }
}
