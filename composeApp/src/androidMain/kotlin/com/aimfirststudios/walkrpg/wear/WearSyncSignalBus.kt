package com.aimfirststudios.walkrpg.wear

import com.aimfirststudios.walkrpg.domain.wear.WearCommand
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object WearSyncSignalBus {
    private val _commands = MutableSharedFlow<WearCommand>(extraBufferCapacity = 8)
    val commands: SharedFlow<WearCommand> = _commands.asSharedFlow()

    fun notifyWatchSyncRequested() {
        _commands.tryEmit(WearCommand.SyncSteps)
    }
}
