package com.aimfirststudios.walkrpg.wear.contract

import kotlinx.serialization.Serializable

@Serializable
data class WearStateSnapshot(
    val partnerPetName: String = "No Partner",
    val partnerPetSpecies: String = "Mosskit",
    val partnerPetStage: String = "Sanctuary",
    val currentHexName: String = "Whispering Woods",
    val overdriveRemaining: Int = 0,
    val todaySyncedSteps: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    val hasActiveOverdrive: Boolean
        get() = overdriveRemaining > 0
}
