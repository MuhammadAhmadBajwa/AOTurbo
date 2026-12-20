package com.aoturbo.app

import android.app.Application
import com.aoturbo.app.di.AppContainer

class AOTurboApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
