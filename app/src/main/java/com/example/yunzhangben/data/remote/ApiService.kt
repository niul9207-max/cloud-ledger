package com.example.yunzhangben.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<LoginResponse>

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): ApiResponse<LoginResponse>

    @POST("auth/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): ApiResponse<Unit>

    @GET("bills")
    suspend fun pullBills(@Query("since") since: Long = 0): ApiResponse<List<BillDto>>

    @POST("bills")
    suspend fun uploadBill(@Body body: BillDto): ApiResponse<UploadResult>

    @DELETE("bills/{cloudId}")
    suspend fun deleteBill(@Path("cloudId") cloudId: String): ApiResponse<Unit>
}
