package com.aimfirststudios.walkrpg.steps

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.domain.steps.PlatformStepBridge
import com.aimfirststudios.walkrpg.domain.steps.StepSource
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HealthConnectStepSource(
    private val context: Context,
    private val onRequestPermissions: ((Set<String>) -> Unit)? = null,
) : StepSource, PlatformStepBridge {

    private val _sensorState = MutableStateFlow(HealthSensorState.PERMISSION_REQUIRED)
    override val sensorState: StateFlow<HealthSensorState> = _sensorState.asStateFlow()

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
    )

    override suspend fun refreshStatus() {
        val sdkStatus = HealthConnectClient.getSdkStatus(context)
        if (sdkStatus != HealthConnectClient.SDK_AVAILABLE) {
            _sensorState.value = HealthSensorState.NOT_INSTALLED
            return
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        _sensorState.value = if (granted.containsAll(requiredPermissions)) {
            HealthSensorState.READY
        } else {
            HealthSensorState.PERMISSION_REQUIRED
        }
    }

    override fun requestPermissions() {
        onRequestPermissions?.invoke(requiredPermissions)
    }

    override suspend fun getNewStepsSince(lastSyncEpochMillis: Long): Long {
        val sdkStatus = HealthConnectClient.getSdkStatus(context)
        if (sdkStatus != HealthConnectClient.SDK_AVAILABLE) {
            _sensorState.value = HealthSensorState.NOT_INSTALLED
            return 0L
        }

        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.containsAll(requiredPermissions)) {
            _sensorState.value = HealthSensorState.PERMISSION_REQUIRED
            return 0L
        }
        _sensorState.value = HealthSensorState.READY

        val nowMillis = System.currentTimeMillis()
        val safeStartMillis = if (lastSyncEpochMillis <= 0L) {
            nowMillis - DEFAULT_INITIAL_LOOKBACK_MILLIS
        } else {
            lastSyncEpochMillis
        }

        if (nowMillis <= safeStartMillis) return 0L

        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(
                    Instant.ofEpochMilli(safeStartMillis),
                    Instant.ofEpochMilli(nowMillis),
                ),
            )
        )
        return (response[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)
    }

    companion object {
        private const val DEFAULT_INITIAL_LOOKBACK_MILLIS: Long = 15L * 60L * 1000L
    }
}
