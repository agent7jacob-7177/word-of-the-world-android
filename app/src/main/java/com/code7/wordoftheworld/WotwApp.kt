package com.code7.wordoftheworld

import android.app.Application

class WotwApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
