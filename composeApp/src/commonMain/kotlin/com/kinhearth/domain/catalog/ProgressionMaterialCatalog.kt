package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.SpriteSpec

sealed class ProgressionMaterialItem(
    override val id: String,
    override val displayName: String,
    override val description: String,
    val tier: Int,
    val categoryLabel: String,
    val icon: String,
) : ItemDefinition {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "item_$id",
            frameCount = 2,
            frameWidthPx = 24,
            frameHeightPx = 24,
            fps = 2,
        )

    data object Tier2Essence : ProgressionMaterialItem(
        id = "tier_2_essence",
        displayName = "Tier 2 Essence",
        description = "Crystalline frontier essence harvested on Tier 2 hex adventures to forge mid-tier gear and potent treats.",
        tier = 2,
        categoryLabel = "Tier Catalyst",
        icon = "✨",
    )

    data object Tier3Essence : ProgressionMaterialItem(
        id = "tier_3_essence",
        displayName = "Tier 3 Essence",
        description = "Radiant frost-crystal essence gathered from Tier 3 hexes for masterwork gear, runes, and Mythic pet fusions.",
        tier = 3,
        categoryLabel = "Tier Catalyst",
        icon = "🌟",
    )

    data object Tier4Essence : ProgressionMaterialItem(
        id = "tier_4_essence",
        displayName = "Tier 4 Essence",
        description = "Volatile volcanic essence harvested from Ember Caldera hexes to forge Tier 4 gear, runes, and Rare Ascensions.",
        tier = 4,
        categoryLabel = "Tier Catalyst",
        icon = "🔥",
    )

    data object Tier5Essence : ProgressionMaterialItem(
        id = "tier_5_essence",
        displayName = "Tier 5 Essence",
        description = "Celestial starlight essence gathered from Astral Sanctum hexes for Tier 5 relics and Mythic Ascensions.",
        tier = 5,
        categoryLabel = "Tier Catalyst",
        icon = "🌌",
    )

    data object EggShard : ProgressionMaterialItem(
        id = "egg_shard",
        displayName = "Egg Shard",
        description = "Fossilized shell fragment gathered by Camp Foraging pets; combine 10 to incubate a Mystery Egg.",
        tier = 1,
        categoryLabel = "Sanctuary Shard",
        icon = "🥚",
    )
}

object ProgressionMaterialCatalog {
    val all: List<ProgressionMaterialItem> = listOf(
        ProgressionMaterialItem.Tier2Essence,
        ProgressionMaterialItem.Tier3Essence,
        ProgressionMaterialItem.Tier4Essence,
        ProgressionMaterialItem.Tier5Essence,
        ProgressionMaterialItem.EggShard,
    )

    private val byIdMap: Map<String, ProgressionMaterialItem> = all.associateBy { it.id }

    fun byId(id: String): ProgressionMaterialItem? = byIdMap[id]

    fun essenceForTier(tier: Int): ProgressionMaterialItem? = when {
        tier == 2 -> ProgressionMaterialItem.Tier2Essence
        tier == 3 -> ProgressionMaterialItem.Tier3Essence
        tier == 4 -> ProgressionMaterialItem.Tier4Essence
        tier >= 5 -> ProgressionMaterialItem.Tier5Essence
        else -> null
    }
}
