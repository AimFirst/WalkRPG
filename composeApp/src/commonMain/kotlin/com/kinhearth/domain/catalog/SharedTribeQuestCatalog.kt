package com.kinhearth.domain.catalog

import com.kinhearth.ui.sprites.HasSprite
import com.kinhearth.ui.sprites.SpriteSpec

enum class SharedTribeQuestMetric {
    TRIBE_STEPS_WALKED,
    TRIBE_BOUNTIES_WON,
}

data class SharedTribeQuestDefinition(
    val key: String,
    val slotNumber: Int,
    val title: String,
    val description: String,
    val metric: SharedTribeQuestMetric,
    val target: Long,
    val rewardItems: Map<String, Long>,
    val rewardSummary: String,
    val badgeIcon: String,
) : HasSprite {
    override val sprite: SpriteSpec
        get() = SpriteSpec(
            resourceKey = "quest_tribe_$key",
            frameCount = 1,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 1,
        )
}

object SharedTribeQuestCatalog {
    val TribeStepsQuest = SharedTribeQuestDefinition(
        key = "tribe_walk_10000_steps",
        slotNumber = 1,
        title = "Tribe March",
        description = "Tribe walks 10,000 combined steps today.",
        metric = SharedTribeQuestMetric.TRIBE_STEPS_WALKED,
        target = 10_000L,
        rewardItems = mapOf(
            ArenaRewardItem.StarlightShard.id to 2L,
            PetTreatItem.SunberryTart.id to 2L,
        ),
        rewardSummary = "2x Starlight Shard & 2x Sunberry Tart",
        badgeIcon = "🥾",
    )

    val TribeBountiesQuest = SharedTribeQuestDefinition(
        key = "tribe_win_6_bounties",
        slotNumber = 2,
        title = "Bounty Vanguard",
        description = "Tribe wins 6 Arena Bounty skirmishes today.",
        metric = SharedTribeQuestMetric.TRIBE_BOUNTIES_WON,
        target = 6L,
        rewardItems = mapOf(
            ArenaRewardItem.StarlightShard.id to 2L,
            PetTreatItem.AmberNectarTreat.id to 2L,
        ),
        rewardSummary = "2x Starlight Shard & 2x Amber Nectar Treat",
        badgeIcon = "⚔️",
    )

    val all: List<SharedTribeQuestDefinition> = listOf(
        TribeStepsQuest,
        TribeBountiesQuest,
    )

    private val byKeyMap: Map<String, SharedTribeQuestDefinition> = all.associateBy { it.key }

    fun byKey(key: String): SharedTribeQuestDefinition? = byKeyMap[key]
}
