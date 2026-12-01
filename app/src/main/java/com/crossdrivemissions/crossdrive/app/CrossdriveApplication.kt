package com.crossdrivemissions.crossdrive.app

import android.app.Application
import com.crossdrivemissions.crossdrive.BuildConfig
import com.crossdrivemissions.crossdrive.core.AppEnvironment
import com.crossdrivemissions.crossdrive.core.BuildFlavor
import com.crossdrivemissions.crossdrive.core.LaunchOverrides

class CrossdriveApplication : Application() {
    private var _container: AppContainer? = null
    private var overrideKey: LaunchOverrides? = null
    private var overrideContainer: AppContainer? = null

    val container: AppContainer
        get() = checkNotNull(_container) { "AppContainer accessed before Application.onCreate" }

    override fun onCreate() {
        super.onCreate()
        _container = AppContainer(appContext = applicationContext)
    }

    fun containerFor(overrides: LaunchOverrides?): AppContainer {
        val isRelease = BuildFlavor.fromName(BuildConfig.BUILD_FLAVOR) == BuildFlavor.Release
        val existing = overrideContainer
        return when {
            isRelease || overrides == null || overrides.isEmpty -> container
            overrides == overrideKey && existing != null -> existing
            else ->
                AppContainer(
                    appContext = applicationContext,
                    environment = AppEnvironment.fromBuildConfig(overrides),
                ).also { created ->
                    overrideKey = overrides
                    overrideContainer = created
                }
        }
    }
}
