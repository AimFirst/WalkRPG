package com.aimfirststudios.walkrpg.wear

import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.steps.HealthConnectStepSource
import com.aimfirststudios.walkrpg.wear.contract.WearSyncPaths
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PhoneWearListenerService : WearableListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != WearSyncPaths.SYNC_REQUEST_MESSAGE_PATH) {
            super.onMessageReceived(messageEvent)
            return
        }

        // Trigger active ViewModel cash-in if MainActivity is running
        WearSyncSignalBus.notifyWatchSyncRequested()

        // Also run a lightweight Health Connect read and push an updated snapshot to the watch
        serviceScope.launch {
            runCatching {
                val bridge = PhoneWearSyncBridge(applicationContext)
                val cached = bridge.lastCachedSnapshot()
                val healthConnect = HealthConnectStepSource(applicationContext)
                val sinceMillis = cached.updatedAtEpochMillis
                val newSteps = healthConnect.getNewStepsSince(sinceMillis)
                val workoutMinutes = healthConnect.getWorkoutMinutesSince(sinceMillis)
                val grantedOverdrive = workoutMinutes * StepResolver.OVERDRIVE_STEPS_PER_WORKOUT_MINUTE

                val refreshed = cached.copy(
                    todaySyncedSteps = cached.todaySyncedSteps + newSteps,
                    overdriveRemaining = (cached.overdriveRemaining + grantedOverdrive).coerceAtLeast(0),
                    updatedAtEpochMillis = System.currentTimeMillis(),
                )
                bridge.pushStateSnapshot(refreshed)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
