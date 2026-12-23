package com.example.yunzhangben.data.remote

data class ApiResponse<T>(
    val code: Int,
    val message: String = "",
    val data: T? = null
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val refreshToken: String,
    val userId: String,
    val expireAt: Long
)

data class RefreshRequest(val refreshToken: String)

data class ChangePasswordRequest(
    val oldPassword: String,
    val newPassword: String
)

data class BillDto(
    val cloudId: String? = null,
    val opId: String,
    val amount: Long,
    val categoryId: Long,
    val date: String,
    val note: String = "",
    val updateTime: Long,
    val deleted: Boolean = false
)

data class UploadResult(
    val cloudId: String,
    val opId: String
)

class ApiException(val code: Int, override val message: String) : Exception(message)

fun <T> ApiResponse<T>.requireOk() {
    if (code != 0) throw ApiException(code, message)
}

fun <T> ApiResponse<T>.unwrap(): T {
    requireOk()
    return data ?: throw ApiException(code, "empty data")
}
