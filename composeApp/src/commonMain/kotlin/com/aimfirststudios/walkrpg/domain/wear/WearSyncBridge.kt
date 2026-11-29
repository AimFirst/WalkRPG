package com.aimfirststudios.walkrpg.domain.wear

import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot

interface WearSyncBridge {
    fun pushStateSnapshot(snapshot: WearStateSnapshot)
}

object NoOpWearSyncBridge : WearSyncBridge {
    override fun pushStateSnapshot(snapshot: WearStateSnapshot) = Unit
}
