package com.aimfirststudios.walkrpg.wear

import android.content.Intent
import com.aimfirststudios.walkrpg.MainActivity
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
        when (messageEvent.path) {
            WearSyncPaths.SYNC_REQUEST_MESSAGE_PATH -> handleSyncRequest()
            WearSyncPaths.TRIGGER_AUTO_MARCH_MESSAGE_PATH -> handleTriggerAutoMarch()
            WearSyncPaths.OPEN_PHONE_APP_MESSAGE_PATH -> handleOpenPhoneApp()
            else -> super.onMessageReceived(messageEvent)
        }
    }

    private fun handleSyncRequest() {
        WearSyncSignalBus.notifyWatchSyncRequested()

        serviceScope.launch {
            runCatching {
                val publisher = WearSyncPublisher(applicationContext)
                val cached = publisher.lastCachedSnapshot()
                val healthConnect = HealthConnectStepSource(applicationContext)
                val sinceMillis = cached.updatedAtEpochMillis
                val newSteps = healthConnect.getNewStepsSince(sinceMillis)
                val workoutMinutes = healthConnect.getWorkoutMinutesSince(sinceMillis)
                val grantedOverdrive = workoutMinutes * StepResolver.OVERDRIVE_STEPS_PER_WORKOUT_MINUTE

                val refreshed = cached.copy(
                    todaySteps = (cached.todaySteps + newSteps.toInt()).coerceAtLeast(0),
                    overdriveRemaining = (cached.overdriveRemaining + grantedOverdrive).coerceAtLeast(0),
                    updatedAtEpochMillis = System.currentTimeMillis(),
                )
                publisher.pushStateSnapshot(refreshed)
            }
        }
    }

    private fun handleTriggerAutoMarch() {
        WearSyncSignalBus.notifyAutoMarchRequested()

        serviceScope.launch {
            runCatching {
                val publisher = WearSyncPublisher(applicationContext)
                val cached = publisher.lastCachedSnapshot()
                publisher.pushStateSnapshot(
                    cached.copy(updatedAtEpochMillis = System.currentTimeMillis())
                )
            }
        }
    }

    private fun handleOpenPhoneApp() {
        runCatching {
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
