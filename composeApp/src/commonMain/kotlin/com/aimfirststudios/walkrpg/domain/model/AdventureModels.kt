package com.aimfirststudios.walkrpg.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AdventureSource(val label: String) {
    @SerialName("auto_sync")
    AUTO_SYNC("Walking Sync"),

    @SerialName("auto_march")
    AUTO_MARCH("Couch Auto-March"),

    @SerialName("debug")
    DEBUG("Desk Simulation"),
}

@Serializable
data class AdventureSummary(
    val summaryId: String,
    val source: AdventureSource = AdventureSource.AUTO_SYNC,
    val hexQ: Int,
    val hexR: Int,
    val zoneName: String,
    val stepsWalked: Long,
    val actionsResolved: Int = 0,
    val xpGained: Long = 0L,
    val leveledUpTo: Int? = null,
    val skillXpGained: Map<String, Long> = emptyMap(),
    val leveledUpSkills: Map<String, Int> = emptyMap(),
    val itemsGathered: Map<String, Long> = emptyMap(),
    val monstersDefeated: Int = 0,
    val worldBossDamage: Long = 0L,
    val worldBossDefeated: Boolean = false,
    val masteryStarsGained: Int = 0,
    val hexMasteryStarsAfter: Int = 0,
    val workoutMinutesSynced: Int = 0,
    val overdriveStepsUsed: Int = 0,
    val bonusEggSpecies: String? = null,
    val petHeadline: String? = null,
    val createdAtEpochMillis: Long = 0L,
)

enum class AutoMarchOption(
    val durationMinutes: Int,
    val staminaCost: Int,
    val label: String,
) {
    SHORT_15M(
        durationMinutes = 15,
        staminaCost = 40,
        label = "15m Auto-March",
    ),
    LONG_30M(
        durationMinutes = 30,
        staminaCost = 80,
        label = "30m Auto-March",
    ),
}
