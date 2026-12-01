package com.aimfirststudios.walkrpg.wear

import com.aimfirststudios.walkrpg.domain.wear.WearCommand
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.atomic.AtomicBoolean

object WearSyncSignalBus {
    private val _commands = MutableSharedFlow<WearCommand>(extraBufferCapacity = 8)
    val commands: SharedFlow<WearCommand> = _commands.asSharedFlow()

    private val pendingAutoMarch = AtomicBoolean(false)

    fun notifyWatchSyncRequested() {
        _commands.tryEmit(WearCommand.SyncSteps)
    }

    fun notifyAutoMarchRequested() {
        val deliveredToCollector = _commands.subscriptionCount.value > 0 &&
            _commands.tryEmit(WearCommand.TriggerAutoMarch)
        if (!deliveredToCollector) {
            pendingAutoMarch.set(true)
        }
    }

    fun hasPendingAutoMarchRequest(): Boolean = pendingAutoMarch.get()

    fun consumePendingAutoMarchRequest(): Boolean = pendingAutoMarch.getAndSet(false)
}
