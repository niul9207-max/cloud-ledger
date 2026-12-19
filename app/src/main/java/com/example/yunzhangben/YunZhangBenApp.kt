package com.example.yunzhangben

import android.app.Application
import com.example.yunzhangben.di.AppContainer

class YunZhangBenApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
