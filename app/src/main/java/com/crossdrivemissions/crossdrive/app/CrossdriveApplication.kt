package com.crossdrivemissions.crossdrive.app

import android.app.Application

class CrossdriveApplication : Application() {
    private var _container: AppContainer? = null

    val container: AppContainer
        get() = checkNotNull(_container) { "AppContainer accessed before Application.onCreate" }

    override fun onCreate() {
        super.onCreate()
        _container = AppContainer(appContext = applicationContext)
    }
}
