package com.aimfirststudios.walkrpg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.lifecycleScope
import com.aimfirststudios.walkrpg.steps.HealthConnectStepSource
import com.aimfirststudios.walkrpg.wear.PhoneWearSyncBridge
import com.aimfirststudios.walkrpg.wear.WearSyncSignalBus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var healthConnectStepSource: HealthConnectStepSource
    private val foregroundResumeSignals = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    private val requestHealthPermissionsLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) {
        if (::healthConnectStepSource.isInitialized) {
            lifecycleScope.launch {
                healthConnectStepSource.refreshStatus()
                foregroundResumeSignals.tryEmit(Unit)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        healthConnectStepSource = HealthConnectStepSource(
            context = applicationContext,
            onRequestPermissions = { permissions ->
                requestHealthPermissionsLauncher.launch(permissions)
            },
        )

        val wearSyncBridge = PhoneWearSyncBridge(applicationContext)

        setContent {
            App(
                platformStepSource = healthConnectStepSource,
                wearSyncBridge = wearSyncBridge,
                externalSyncTrigger = merge(WearSyncSignalBus.syncRequests, foregroundResumeSignals),
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (::healthConnectStepSource.isInitialized) {
            lifecycleScope.launch {
                healthConnectStepSource.refreshStatus()
                foregroundResumeSignals.tryEmit(Unit)
            }
        }
    }
}
