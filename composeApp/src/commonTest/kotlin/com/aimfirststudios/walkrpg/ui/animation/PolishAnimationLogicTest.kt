package com.aimfirststudios.walkrpg.ui.animation

import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.presentation.KinhearthUiState
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.ui.sprites.AdventureSprites
import com.kinhearth.ui.sprites.SpriteRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PolishAnimationLogicTest {

    @Test
    fun petElementMapsToExpectedElementalBurstPalettes() {
        assertEquals(ElementalBurstPalette.GOLD_EMBER, PetElement.FLAME.toBurstPalette())
        assertEquals(ElementalBurstPalette.GOLD_EMBER, PetElement.STONE.toBurstPalette())
        assertEquals(ElementalBurstPalette.FROST_CYAN, PetElement.FROST.toBurstPalette())
        assertEquals(ElementalBurstPalette.EMERALD_LEAF, PetElement.MOSS.toBurstPalette())
        assertEquals(ElementalBurstPalette.STARLIGHT_PURPLE, PetElement.ASTRAL.toBurstPalette())

        PetElement.entries.forEach { element ->
            val palette = element.toBurstPalette()
            assertTrue(palette in ElementalBurstPalette.entries)
        }
    }

    @Test
    fun uiStateExposesFifoCelebrationAndBannerQueues() {
        val emptyState = KinhearthUiState()
        assertNull(emptyState.activeCelebration)
        assertNull(emptyState.activeBanner)

        val firstChest = MilestoneCelebrationEvent.DailySupplyChestOpened(
            eventId = 1L,
            rewards = listOf(
                LootStack(
                    itemKey = "sunberry",
                    displayName = "Sunberry",
                    quantity = 2,
                    spriteKey = "item_sunberry",
                )
            ),
            scoutingPoints = 500L,
        )
        val secondHeroLevel = MilestoneCelebrationEvent.HeroLevelUp(
            eventId = 2L,
            heroName = "Rowan",
            newLevel = 4,
            levelsGained = 1,
            heroSprite = AdventureSprites.HeroTrailblazer.act,
            heroAccentHex = "#E7A93D",
            statHighlights = listOf("+10 Max HP", "+2 Spirit"),
        )

        val firstBanner = AchievementQuestBannerEvent(
            bannerId = 10L,
            kind = BannerNotificationKind.ACHIEVEMENT,
            title = "Trailblazer (Bronze)",
            subtitle = "+1 AP",
            sprite = DailyChallengeCatalog.supplyChestSprite,
            fallbackBadge = "★",
        )
        val secondBanner = firstBanner.copy(
            bannerId = 11L,
            kind = BannerNotificationKind.DAILY_QUEST,
            title = "Brisk Trail Walk",
        )

        val populated = emptyState.copy(
            celebrationQueue = listOf(firstChest, secondHeroLevel),
            achievementBanners = listOf(firstBanner, secondBanner),
        )
        assertEquals(firstChest, populated.activeCelebration)
        assertEquals(firstBanner, populated.activeBanner)

        val afterPop = populated.copy(
            celebrationQueue = populated.celebrationQueue.drop(1),
            achievementBanners = populated.achievementBanners.drop(1),
        )
        assertEquals(secondHeroLevel, afterPop.activeCelebration)
        assertEquals(secondBanner, afterPop.activeBanner)
    }

    @Test
    fun milestoneEventsReferenceRegisteredCatalogSprites() {
        val chestSpec = DailyChallengeCatalog.supplyChestSprite
        val heroSpec = AdventureSprites.HeroTrailblazer.act
        val buildingSpec = BuildingCatalog.definitionFor(BuildingType.BLACKSMITH).spriteForTier("OUTPOST")
        val eggSpec = PetSpeciesCatalog.GlacierBear.spriteForStage(PetStage.EGG)
        val adultSpec = PetSpeciesCatalog.GlacierBear.spriteForStage(PetStage.ADULT)

        listOf(chestSpec, heroSpec, buildingSpec, eggSpec, adultSpec).forEach { spec ->
            assertTrue(
                SpriteRegistry.hasAsset(spec.resourceKey),
                "Expected ${spec.resourceKey} to be registered in SpriteRegistry",
            )
        }
    }
}
