package com.example.yunzhangben.data.remote

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

fun Throwable.toServerMessage(): String = when (this) {
    is UnauthorizedException -> "登录已过期，请重新登录"
    is UnknownHostException -> "无法解析服务器地址，请检查地址是否正确"
    is ConnectException -> "无法连接服务器，请检查电脑端服务是否已启动"
    is SocketTimeoutException -> "连接服务器超时，请检查网络"
    is IOException -> message ?: "网络异常，请稍后重试"
    else -> message ?: "操作失败，请重试"
}
