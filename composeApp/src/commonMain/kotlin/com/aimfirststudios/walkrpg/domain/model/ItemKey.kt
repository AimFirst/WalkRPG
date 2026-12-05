package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.ElementalRuneItem
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.ItemDefinition
import com.kinhearth.domain.catalog.PetTreatItem
import com.kinhearth.domain.catalog.RuneCatalog
import com.kinhearth.ui.sprites.SpriteSpec
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ItemKey(
    val dbKey: String,
    override val displayName: String,
    override val description: String,
) : ItemDefinition {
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

    @SerialName("iron_ore")
    IRON_ORE(
        dbKey = "iron_ore",
        displayName = "Iron Ore",
        description = "Dense metallic ore veined through deep quarries and alpine crags.",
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

    override val id: String
        get() = dbKey

    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "item_$dbKey",
            frameCount = 2,
            frameWidthPx = 24,
            frameHeightPx = 24,
            fps = 2,
        )

    companion object {
        val personalResources: List<ItemKey> = listOf(OAK_WOOD, RIVER_STONE, IRON_ORE, SUNBERRY)
        val storehouseResources: List<ItemKey> = listOf(OAK_WOOD, RIVER_STONE, IRON_ORE, SUNBERRY, SCOUTING_POINTS)

        fun fromDbKey(raw: String): ItemKey? = entries.firstOrNull { it.dbKey == raw }
    }
}

data class InventoryMap(
    val quantities: Map<String, Long> = emptyMap(),
) {
    fun quantityOf(itemId: String): Long = quantities[itemId] ?: 0L

    fun quantityOf(key: ItemKey): Long = quantityOf(key.dbKey)

    fun withDelta(itemId: String, delta: Long): InventoryMap {
        val updated = (quantityOf(itemId) + delta).coerceAtLeast(0L)
        return copy(quantities = quantities + (itemId to updated))
    }

    fun withDelta(key: ItemKey, delta: Long): InventoryMap =
        withDelta(key.dbKey, delta)

    fun canAfford(costs: Map<ItemKey, Long>): Boolean =
        costs.all { (key, required) -> quantityOf(key) >= required }

    fun canAffordItems(costs: Map<String, Long>): Boolean =
        costs.all { (itemId, required) -> quantityOf(itemId) >= required }

    fun withSpentItems(costs: Map<String, Long>): InventoryMap =
        costs.entries.fold(this) { acc, (itemId, cost) ->
            acc.withDelta(itemId, -cost)
        }

    fun ownedEquipmentForSlot(slot: EquipmentSlot): List<EquipmentItem> =
        EquipmentCatalog.bySlot(slot).filter { quantityOf(it.id) > 0L }

    fun ownedEquipment(): List<Pair<EquipmentItem, Long>> =
        EquipmentCatalog.all.mapNotNull { item ->
            val qty = quantityOf(item.id)
            if (qty > 0L) item to qty else null
        }

    fun ownedTreats(): List<PetTreatItem> =
        ConsumableCatalog.allTreats.filter { quantityOf(it.id) > 0L }

    fun ownedRunes(): List<Pair<ElementalRuneItem, Long>> =
        RuneCatalog.all.mapNotNull { rune ->
            val qty = quantityOf(rune.id)
            if (qty > 0L) rune to qty else null
        }

    // Direct player-to-player item trading is disabled to preserve progression pacing.
    fun giftableItems(): List<Pair<String, Long>> = emptyList()
}
