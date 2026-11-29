package com.aimfirststudios.walkrpg.domain.steps

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface StepSource {
    suspend fun getNewStepsSince(lastSyncEpochMillis: Long): Long
    suspend fun getWorkoutMinutesSince(lastSyncEpochMillis: Long): Int
}

enum class HealthSensorState {
    NOT_APPLICABLE,
    NOT_INSTALLED,
    PERMISSION_REQUIRED,
    READY,
}

interface PlatformStepBridge : StepSource {
    val sensorState: StateFlow<HealthSensorState>
    suspend fun refreshStatus()
    fun requestPermissions()
}

class NoOpStepSource : StepSource {
    override suspend fun getNewStepsSince(lastSyncEpochMillis: Long): Long = 0L

    override suspend fun getWorkoutMinutesSince(lastSyncEpochMillis: Long): Int = 0
}

class MockStepSource : StepSource {
    private val _pendingSteps = MutableStateFlow(0L)
    val pendingSteps: StateFlow<Long> = _pendingSteps.asStateFlow()

    private val _pendingWorkoutMinutes = MutableStateFlow(0)
    val pendingWorkoutMinutes: StateFlow<Int> = _pendingWorkoutMinutes.asStateFlow()

    fun addDebugSteps(amount: Long = DEFAULT_DEBUG_STEP_BATCH) {
        if (amount <= 0L) return
        _pendingSteps.update { current -> current + amount }
    }

    fun restoreSteps(amount: Long) {
        if (amount <= 0L) return
        _pendingSteps.update { current -> current + amount }
    }

    fun addDebugWorkoutMinutes(minutes: Int = DEFAULT_DEBUG_WORKOUT_MINUTES) {
        if (minutes <= 0) return
        _pendingWorkoutMinutes.update { current -> current + minutes }
    }

    fun restoreWorkoutMinutes(minutes: Int) {
        if (minutes <= 0) return
        _pendingWorkoutMinutes.update { current -> current + minutes }
    }

    override suspend fun getNewStepsSince(lastSyncEpochMillis: Long): Long {
        val snapshot = _pendingSteps.value
        _pendingSteps.value = 0L
        return snapshot
    }

    override suspend fun getWorkoutMinutesSince(lastSyncEpochMillis: Long): Int {
        val snapshot = _pendingWorkoutMinutes.value
        _pendingWorkoutMinutes.value = 0
        return snapshot
    }

    companion object {
        const val DEFAULT_DEBUG_STEP_BATCH: Long = 500L
        const val DEFAULT_DEBUG_WORKOUT_MINUTES: Int = 30
    }
}

class CompositeStepSource(
    private val platformStepSource: StepSource,
    private val mockStepSource: MockStepSource,
) : StepSource {
    override suspend fun getNewStepsSince(lastSyncEpochMillis: Long): Long {
        val realSteps = runCatching { platformStepSource.getNewStepsSince(lastSyncEpochMillis) }
            .getOrDefault(0L)
            .coerceAtLeast(0L)
        val debugSteps = mockStepSource.getNewStepsSince(lastSyncEpochMillis)
            .coerceAtLeast(0L)
        return realSteps + debugSteps
    }

    override suspend fun getWorkoutMinutesSince(lastSyncEpochMillis: Long): Int {
        val realMinutes = runCatching { platformStepSource.getWorkoutMinutesSince(lastSyncEpochMillis) }
            .getOrDefault(0)
            .coerceAtLeast(0)
        val debugMinutes = mockStepSource.getWorkoutMinutesSince(lastSyncEpochMillis)
            .coerceAtLeast(0)
        return realMinutes + debugMinutes
    }
}
