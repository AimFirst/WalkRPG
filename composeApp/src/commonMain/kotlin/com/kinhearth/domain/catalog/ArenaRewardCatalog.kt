package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.SpriteSpec

sealed class ArenaRewardItem(
    override val id: String,
    override val displayName: String,
    override val description: String,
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

    data object Tier1MonsterTrophy : ArenaRewardItem(
        id = "monster_trophy_t1",
        displayName = "Tier 1 Monster Trophy",
        description = "Bronze hunting trophy claimed from Tier 1 Arena Bounties.",
        categoryLabel = "Arena Trophy",
        icon = "🏆",
    )

    data object Tier2MonsterTrophy : ArenaRewardItem(
        id = "monster_trophy_t2",
        displayName = "Tier 2 Monster Trophy",
        description = "Silver-forged trophy claimed from Tier 2 Arena Bounties.",
        categoryLabel = "Arena Trophy",
        icon = "🏆",
    )

    data object Tier3MonsterTrophy : ArenaRewardItem(
        id = "monster_trophy_t3",
        displayName = "Tier 3 Monster Trophy",
        description = "Gold-crested trophy claimed from Tier 3 Arena Bounties.",
        categoryLabel = "Arena Trophy",
        icon = "🏆",
    )

    data object HunterRenown : ArenaRewardItem(
        id = "hunter_renown",
        displayName = "Hunter Renown",
        description = "Emblem of Arena mastery earned from Bounty contracts and Apex Wardens.",
        categoryLabel = "Arena Reward",
        icon = "🎖️",
    )

    data object StarlightShard : ArenaRewardItem(
        id = "starlight_shard",
        displayName = "Starlight Shard",
        description = "Luminous celestial shard pried from defeated Apex Warden Chests.",
        categoryLabel = "Warden Relic",
        icon = "💎",
    )
}

object ArenaRewardCatalog {
    val all: List<ArenaRewardItem> = listOf(
        ArenaRewardItem.Tier1MonsterTrophy,
        ArenaRewardItem.Tier2MonsterTrophy,
        ArenaRewardItem.Tier3MonsterTrophy,
        ArenaRewardItem.HunterRenown,
        ArenaRewardItem.StarlightShard,
    )

    private val byIdMap: Map<String, ArenaRewardItem> = all.associateBy { it.id }

    fun byId(id: String): ArenaRewardItem? = byIdMap[id]

    fun trophyForTier(tier: Int): ArenaRewardItem = when {
        tier <= 1 -> ArenaRewardItem.Tier1MonsterTrophy
        tier == 2 -> ArenaRewardItem.Tier2MonsterTrophy
        else -> ArenaRewardItem.Tier3MonsterTrophy
    }
}
