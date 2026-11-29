package com.aimfirststudios.walkrpg.wear

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object WearSyncSignalBus {
    private val _syncRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val syncRequests: SharedFlow<Unit> = _syncRequests.asSharedFlow()

    fun notifyWatchSyncRequested() {
        _syncRequests.tryEmit(Unit)
    }
}
