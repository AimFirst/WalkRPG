package com.aimfirststudios.walkrpg.steps

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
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
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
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
        val client = readyClientWithPermission(STEPS_PERMISSION) ?: return 0L
        val timeRange = buildTimeRange(lastSyncEpochMillis) ?: return 0L

        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = timeRange,
            )
        )
        return (response[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)
    }

    override suspend fun getWorkoutMinutesSince(lastSyncEpochMillis: Long): Int {
        val client = readyClientWithPermission(EXERCISE_PERMISSION) ?: return 0
        val timeRange = buildTimeRange(lastSyncEpochMillis) ?: return 0

        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL),
                timeRangeFilter = timeRange,
            )
        )
        val totalDuration = response[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL] ?: return 0
        return totalDuration.toMinutes().toInt().coerceAtLeast(0)
    }

    private suspend fun readyClientWithPermission(permission: String): HealthConnectClient? {
        val sdkStatus = HealthConnectClient.getSdkStatus(context)
        if (sdkStatus != HealthConnectClient.SDK_AVAILABLE) {
            _sensorState.value = HealthSensorState.NOT_INSTALLED
            return null
        }

        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        _sensorState.value = if (granted.containsAll(requiredPermissions)) {
            HealthSensorState.READY
        } else {
            HealthSensorState.PERMISSION_REQUIRED
        }
        if (!granted.contains(permission)) {
            return null
        }
        return client
    }

    private fun buildTimeRange(lastSyncEpochMillis: Long): TimeRangeFilter? {
        val nowMillis = System.currentTimeMillis()
        val safeStartMillis = if (lastSyncEpochMillis <= 0L) {
            nowMillis - DEFAULT_INITIAL_LOOKBACK_MILLIS
        } else {
            lastSyncEpochMillis
        }
        if (nowMillis <= safeStartMillis) return null
        return TimeRangeFilter.between(
            Instant.ofEpochMilli(safeStartMillis),
            Instant.ofEpochMilli(nowMillis),
        )
    }

    companion object {
        private const val DEFAULT_INITIAL_LOOKBACK_MILLIS: Long = 15L * 60L * 1000L
        private val STEPS_PERMISSION: String =
            HealthPermission.getReadPermission(StepsRecord::class)
        private val EXERCISE_PERMISSION: String =
            HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    }
}
