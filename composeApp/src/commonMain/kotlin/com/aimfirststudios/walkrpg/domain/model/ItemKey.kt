package com.aimfirststudios.walkrpg.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ItemKey(
    val dbKey: String,
    val displayName: String,
    val description: String,
) {
    @SerialName("oak_wood")
    OAK_WOOD(
        dbKey = "oak_wood",
        displayName = "Oak Wood",
        description = "Sturdy timber harvested from ancient woodland groves.",
    ),

    @SerialName("river_stone")
    RIVER_STONE(
        dbKey = "river_stone",
        displayName = "River Stone",
        description = "Smooth, dense stone pried from mossy quarry veins.",
    ),

    @SerialName("sunberry")
    SUNBERRY(
        dbKey = "sunberry",
        displayName = "Sunberry",
        description = "Warm golden berries prized by companions as bonding treats.",
    ),

    @SerialName("scouting_points")
    SCOUTING_POINTS(
        dbKey = "scouting_points",
        displayName = "Scouting Points",
        description = "Shared trail knowledge used by the Tribe to chart new territory.",
    );

    companion object {
        val personalResources: List<ItemKey> = listOf(OAK_WOOD, RIVER_STONE, SUNBERRY)
        val storehouseResources: List<ItemKey> = listOf(OAK_WOOD, RIVER_STONE, SUNBERRY, SCOUTING_POINTS)

        fun fromDbKey(raw: String): ItemKey? = entries.firstOrNull { it.dbKey == raw }
    }
}

data class InventoryMap(
    val quantities: Map<ItemKey, Long> = emptyMap(),
) {
    fun quantityOf(key: ItemKey): Long = quantities[key] ?: 0L

    fun withDelta(key: ItemKey, delta: Long): InventoryMap {
        val updated = (quantityOf(key) + delta).coerceAtLeast(0L)
        return copy(quantities = quantities + (key to updated))
    }

    fun canAfford(costs: Map<ItemKey, Long>): Boolean =
        costs.all { (key, required) -> quantityOf(key) >= required }
}
