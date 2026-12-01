package com.crossdrivemissions.crossdrive.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.crossdrivemissions.crossdrive.core.LaunchOverrides

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as CrossdriveApplication
        val activeContainer = app.containerFor(LaunchOverrides.fromIntent(intent))
        activeContainer.coordinator.start()

        setContent {
            RootScreen(container = activeContainer)
        }
    }
}
