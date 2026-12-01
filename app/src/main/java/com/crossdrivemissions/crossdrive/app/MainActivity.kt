package com.crossdrivemissions.crossdrive.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.crossdrivemissions.crossdrive.core.AppEnvironment
import com.crossdrivemissions.crossdrive.core.LaunchOverrides

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as CrossdriveApplication
        val overrides = LaunchOverrides.fromIntent(intent)
        val activeContainer =
            if (overrides != null) {
                AppContainer(
                    appContext = applicationContext,
                    environment = AppEnvironment.fromBuildConfig(overrides),
                )
            } else {
                app.container
            }
        activeContainer.coordinator.start()

        setContent {
            RootScreen(coordinator = activeContainer.coordinator)
        }
    }
}
