package com.geekhub.peekscope

import android.app.Application

/** 进程级单例，供特殊权限状态检查使用。 */
class PeekScopeApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        @Volatile
        lateinit var instance: PeekScopeApp
            private set
    }
}
