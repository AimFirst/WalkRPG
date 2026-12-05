package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.ArenaRewardCatalog
import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.ProgressionMaterialCatalog
import com.kinhearth.domain.catalog.RuneCatalog
import com.kinhearth.ui.sprites.SpriteSpec

data class TribeGift(
    val id: String,
    val tribeId: String,
    val senderPlayerId: String,
    val recipientPlayerId: String,
    val itemKey: String,
    val quantity: Long,
    val message: String,
    val claimed: Boolean,
    val createdAtEpochMillis: Long,
)

data class ItemDisplayInfo(
    val itemKey: String,
    val displayName: String,
    val categoryLabel: String,
    val icon: String,
    val sprite: SpriteSpec? = null,
)

object ItemDisplayResolver {
    fun resolve(itemKey: String): ItemDisplayInfo {
        ItemKey.fromDbKey(itemKey)?.let { resource ->
            val icon = when (resource) {
                ItemKey.OAK_WOOD -> "🪵"
                ItemKey.RIVER_STONE -> "🪨"
                ItemKey.IRON_ORE -> "⛏️"
                ItemKey.SUNBERRY -> "🍓"
                ItemKey.SCOUTING_POINTS -> "🧭"
            }
            return ItemDisplayInfo(
                itemKey = itemKey,
                displayName = resource.displayName,
                categoryLabel = "Material",
                icon = icon,
                sprite = resource.sprite,
            )
        }

        ProgressionMaterialCatalog.byId(itemKey)?.let { catalyst ->
            return ItemDisplayInfo(
                itemKey = itemKey,
                displayName = catalyst.displayName,
                categoryLabel = catalyst.categoryLabel,
                icon = catalyst.icon,
                sprite = catalyst.sprite,
            )
        }

        EquipmentCatalog.byId(itemKey)?.let { gear ->
            return ItemDisplayInfo(
                itemKey = itemKey,
                displayName = gear.displayName,
                categoryLabel = "Tier ${gear.tier} ${gear.slot.displayName}",
                icon = gear.slot.icon,
                sprite = gear.sprite,
            )
        }

        ConsumableCatalog.byId(itemKey)?.let { treat ->
            return ItemDisplayInfo(
                itemKey = itemKey,
                displayName = treat.displayName,
                categoryLabel = "Pet Treat",
                icon = "🍪",
                sprite = treat.sprite,
            )
        }

        ConsumableCatalog.staminaConsumableById(itemKey)?.let { meal ->
            return ItemDisplayInfo(
                itemKey = itemKey,
                displayName = meal.displayName,
                categoryLabel = "Campfire Meal",
                icon = "🍲",
                sprite = meal.sprite,
            )
        }

        ArenaRewardCatalog.byId(itemKey)?.let { reward ->
            return ItemDisplayInfo(
                itemKey = itemKey,
                displayName = reward.displayName,
                categoryLabel = reward.categoryLabel,
                icon = reward.icon,
                sprite = reward.sprite,
            )
        }

        RuneCatalog.byId(itemKey)?.let { rune ->
            return ItemDisplayInfo(
                itemKey = itemKey,
                displayName = rune.displayName,
                categoryLabel = "${rune.element.displayName} Rune",
                icon = rune.element.icon,
                sprite = rune.sprite,
            )
        }

        val fallbackName = itemKey.split('_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.uppercaseChar() }
            }
            .ifBlank { itemKey }

        return ItemDisplayInfo(
            itemKey = itemKey,
            displayName = fallbackName,
            categoryLabel = "Item",
            icon = "🎁",
        )
    }
}
