package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.HomesteadFurnitureType

data class PlayerHomestead(
    val playerId: String,
    val cabinTier: Int = 1,
    val achievementPoints: Int = 0,
    val cozyBedLevel: Int = 1,
    val alchemistShelfLevel: Int = 1,
    val explorersDeskLevel: Int = 1,
    val petCushionLevel: Int = 1,
    val updatedAtEpochMillis: Long = 0L,
) {
    fun furnitureLevel(type: HomesteadFurnitureType): Int = when (type) {
        HomesteadFurnitureType.COZY_BED -> cozyBedLevel
        HomesteadFurnitureType.ALCHEMIST_SHELF -> alchemistShelfLevel
        HomesteadFurnitureType.EXPLORERS_DESK -> explorersDeskLevel
        HomesteadFurnitureType.PET_CUSHION -> petCushionLevel
    }

    fun withFurnitureLevel(type: HomesteadFurnitureType, level: Int): PlayerHomestead {
        val clamped = level.coerceAtLeast(1)
        return when (type) {
            HomesteadFurnitureType.COZY_BED -> copy(cozyBedLevel = clamped)
            HomesteadFurnitureType.ALCHEMIST_SHELF -> copy(alchemistShelfLevel = clamped)
            HomesteadFurnitureType.EXPLORERS_DESK -> copy(explorersDeskLevel = clamped)
            HomesteadFurnitureType.PET_CUSHION -> copy(petCushionLevel = clamped)
        }
    }

    val totalFurnitureLevel: Int
        get() = cozyBedLevel + alchemistShelfLevel + explorersDeskLevel + petCushionLevel
}

data class TribeMemberProfile(
    val playerId: String,
    val displayName: String,
    val level: Int,
    val role: TribeMemberRole,
    val contributedScoutingSteps: Long,
    val homestead: PlayerHomestead,
)
