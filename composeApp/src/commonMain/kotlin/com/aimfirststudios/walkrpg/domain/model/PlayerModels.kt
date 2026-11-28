package com.aimfirststudios.walkrpg.domain.model

data class Player(
    val id: String,
    val userId: String,
    val displayName: String,
    val level: Int,
    val xp: Long,
    val lastStepSyncEpochMillis: Long,
    val bootsTier: Int,
    val weaponTier: Int,
)

enum class GearSlot(val displayName: String) {
    BOOTS("Trailblazer Boots"),
    WEAPON("Warden Weapon"),
}

data class GearUpgradeCost(
    val slot: GearSlot,
    val fromTier: Int,
    val toTier: Int,
    val costs: Map<ItemKey, Long>,
    val effectSummary: String,
) {
    val oakWoodCost: Long get() = costs[ItemKey.OAK_WOOD] ?: 0L
    val riverStoneCost: Long get() = costs[ItemKey.RIVER_STONE] ?: 0L
}
