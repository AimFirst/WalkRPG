package com.aimfirststudios.walkrpg.domain.steps

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface StepSource {
    suspend fun getNewStepsSince(lastSyncEpochMillis: Long): Long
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

class MockStepSource : StepSource {
    private val _pendingSteps = MutableStateFlow(0L)
    val pendingSteps: StateFlow<Long> = _pendingSteps.asStateFlow()

    fun addDebugSteps(amount: Long = DEFAULT_DEBUG_STEP_BATCH) {
        if (amount <= 0L) return
        _pendingSteps.update { current -> current + amount }
    }

    fun restoreSteps(amount: Long) {
        if (amount <= 0L) return
        _pendingSteps.update { current -> current + amount }
    }

    override suspend fun getNewStepsSince(lastSyncEpochMillis: Long): Long {
        val snapshot = _pendingSteps.value
        _pendingSteps.value = 0L
        return snapshot
    }

    companion object {
        const val DEFAULT_DEBUG_STEP_BATCH: Long = 500L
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
}
