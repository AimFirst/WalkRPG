package com.aimfirststudios.walkrpg.ui.animation

import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.ui.sprites.SpriteSpec

/**
 * Major milestone events surfaced in [MilestoneCelebrationOverlay].
 */
sealed interface MilestoneCelebrationEvent {
    val eventId: Long
    val palette: ElementalBurstPalette

    data class ApexWardenDefeated(
        override val eventId: Long,
        val wardenName: String,
        val defeatedLevel: Int,
        val nextRespawnLevel: Int,
        val rewards: List<LootStack>,
        val xpGained: Long,
        override val palette: ElementalBurstPalette = ElementalBurstPalette.GOLD_EMBER,
    ) : MilestoneCelebrationEvent

    data class DailySupplyChestOpened(
        override val eventId: Long,
        val rewards: List<LootStack>,
        val scoutingPoints: Long,
        override val palette: ElementalBurstPalette = ElementalBurstPalette.GOLD_EMBER,
    ) : MilestoneCelebrationEvent

    data class PetHatchedOrEvolved(
        override val eventId: Long,
        val petName: String,
        val speciesDisplayName: String,
        val fromStage: PetStage,
        val toStage: PetStage,
        val fromSprite: SpriteSpec,
        val toSprite: SpriteSpec,
        val level: Int,
        val unlockedTraitName: String?,
        override val palette: ElementalBurstPalette,
    ) : MilestoneCelebrationEvent

    data class HeroLevelUp(
        override val eventId: Long,
        val heroName: String,
        val newLevel: Int,
        val levelsGained: Int,
        val heroSprite: SpriteSpec,
        val heroAccentHex: String,
        val statHighlights: List<String>,
        override val palette: ElementalBurstPalette = ElementalBurstPalette.GOLD_EMBER,
    ) : MilestoneCelebrationEvent

    data class TribeVillageLevelUp(
        override val eventId: Long,
        val tribeName: String,
        val newVillageLevel: Int,
        val upgradedBuildingName: String,
        val buildingNewLevel: Int,
        val buildingSprite: SpriteSpec,
        val perkSummary: String,
        override val palette: ElementalBurstPalette = ElementalBurstPalette.EMERALD_LEAF,
    ) : MilestoneCelebrationEvent
}

enum class BannerNotificationKind {
    ACHIEVEMENT,
    DAILY_QUEST,
    TRIBE_QUEST,
    TRAILBLAZER,
}

/**
 * Non-blocking top slide-down toast banner for achievements, daily quests, and Trailblazer steps.
 */
data class AchievementQuestBannerEvent(
    val bannerId: Long,
    val kind: BannerNotificationKind,
    val title: String,
    val subtitle: String,
    val sprite: SpriteSpec,
    val fallbackBadge: String,
)
