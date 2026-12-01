package com.aimfirststudios.walkrpg.domain.wear

import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot

sealed interface WearCommand {
    data object SyncSteps : WearCommand
    data object TriggerAutoMarch : WearCommand
}

interface WearSyncBridge {
    fun pushStateSnapshot(snapshot: WearStateSnapshot)
}

object NoOpWearSyncBridge : WearSyncBridge {
    override fun pushStateSnapshot(snapshot: WearStateSnapshot) = Unit
}
