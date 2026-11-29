package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.domain.model.AdventureSource
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.AutoMarchOption
import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.ExpeditionDuration
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.StaminaConsumableItem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class PassBAutoAdventureAndMasteryTest {

    @Test
    fun hexMasteryStarThresholdsYieldBonusesExpeditionSpeedAndRareEggs() {
        assertEquals(0, HexMasteryRules.starsForSteps(0L))
        assertEquals(0, HexMasteryRules.starsForSteps(999L))
        assertEquals(1, HexMasteryRules.starsForSteps(1_000L))
        assertEquals(1, HexMasteryRules.starsForSteps(4_999L))
        assertEquals(2, HexMasteryRules.starsForSteps(5_000L))
        assertEquals(2, HexMasteryRules.starsForSteps(14_999L))
        assertEquals(3, HexMasteryRules.starsForSteps(15_000L))

        assertEquals(0.0, HexMasteryRules.resourceYieldBonusPct(0), 1e-6)
        assertEquals(0.15, HexMasteryRules.resourceYieldBonusPct(1), 1e-6)
        assertEquals(0.30, HexMasteryRules.resourceYieldBonusPct(2), 1e-6)
        assertEquals(0.50, HexMasteryRules.resourceYieldBonusPct(3), 1e-6)

        assertEquals(0.0, HexMasteryRules.expeditionSpeedBonusPct(1), 1e-6)
        assertEquals(0.15, HexMasteryRules.expeditionSpeedBonusPct(2), 1e-6)
        assertEquals(0.15, HexMasteryRules.expeditionSpeedBonusPct(3), 1e-6)

        assertFalse(HexMasteryRules.unlocksRareElementalEggs(2))
        assertTrue(HexMasteryRules.unlocksRareElementalEggs(3))

        // Verify rare elemental egg species match each biome's favored element
        HexBiome.wildBiomes.forEach { biome ->
            val species = HexMasteryRules.rareEggSpeciesForBiome(biome, rollSeed = 0)
            assertEquals(PetRarity.RARE, species.rarity)
            val favored = assertNotNull(biome.favoredElement)
            assertTrue(favored in species.elements, "Expected ${species.displayName} to have $favored for ${biome.displayName}")
        }

        // Verify 3-Star mastery increases StepResolver resource drops and tracks mastery star gain
        val player = Player("p1", "u1", "Rowan", level = 1, xp = 0L, lastStepSyncEpochMillis = 0L)
        val unmasteredHex = ExploredHex("t1", HexCoordinate.STARTER_WOODS, HexBiome.WHISPERING_WOODS, tier = 1, stepsInvested = 0L)
        val masteredHex = ExploredHex("t1", HexCoordinate.STARTER_WOODS, HexBiome.WHISPERING_WOODS, tier = 1, stepsInvested = 15_000L)

        val res0 = StepResolver(random = Random(42)).resolve(stepDelta = 2_000L, hex = unmasteredHex, player = player)
        val res3 = StepResolver(random = Random(42)).resolve(stepDelta = 2_000L, hex = masteredHex, player = player)

        assertEquals(2_000L, res0.hexStepsAfter)
        assertEquals(0, res0.hexMasteryStarsBefore)
        assertEquals(1, res0.hexMasteryStarsAfter)
        assertEquals(1, res0.masteryStarsGained)
        assertFalse(res0.rareElementalEggDropEligible)

        assertEquals(3, res3.hexMasteryStarsBefore)
        assertEquals(3, res3.hexMasteryStarsAfter)
        assertEquals(0, res3.masteryStarsGained)
        assertTrue(res3.rareElementalEggDropEligible)
        assertTrue(res3.resourceDrops.values.sum() > res0.resourceDrops.values.sum())

        // Verify 2-Star mastery speeds up Sanctuary Expeditions by 15%
        val partner = Pet("pet1", "t1", "Bramble", "bramble_pup", PetStage.ADOLESCENT, 0L, 0, level = 1)
        val baseDuration = ExpeditionResolver.effectiveDurationMillis(partner, ExpeditionDuration.FOUR_HOURS, targetHexMasteryStars = 0)
        val masteredDuration = ExpeditionResolver.effectiveDurationMillis(partner, ExpeditionDuration.FOUR_HOURS, targetHexMasteryStars = 2)
        assertTrue(masteredDuration < baseDuration)
    }

    @Test
    fun campfireStaminaRegenScalesWithCozyBedAndAutoMarchGeneratesVirtualSteps() {
        assertEquals(100, CampfireStaminaEngine.maxStaminaForCozyBed(1))
        assertEquals(150, CampfireStaminaEngine.maxStaminaForCozyBed(3))
        assertEquals(200, CampfireStaminaEngine.maxStaminaForCozyBed(5))

        // At Bed Lv.1 (360s per point), 1 hour (3,600s) regenerates 10 points
        val bed1 = CampfireStaminaEngine.computeCurrentStamina(
            storedStamina = 20,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 3_600_000L,
            cozyBedLevel = 1,
        )
        assertEquals(30, bed1.currentStamina)
        assertEquals(100, bed1.maxStamina)

        // At Bed Lv.5 (+40% regen speed), 1 hour regenerates 14 points, capped at 200
        val bed5 = CampfireStaminaEngine.computeCurrentStamina(
            storedStamina = 20,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 3_600_000L,
            cozyBedLevel = 5,
        )
        assertEquals(34, bed5.currentStamina)
        assertEquals(200, bed5.maxStamina)

        val capped = CampfireStaminaEngine.computeCurrentStamina(
            storedStamina = 195,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 36_000_000L,
            cozyBedLevel = 5,
        )
        assertEquals(200, capped.currentStamina)
        assertNull(capped.secondsUntilNextPoint)

        // Virtual steps/min scale with Boots & Pet Spirit
        val basePace = CampfireStaminaEngine.virtualStepsPerMinute()
        assertEquals(60, basePace)

        val bootsLoadout = PlayerLoadout(
            equipped = mapOf(
                EquipmentSlot.BOOTS to EquippedItem("p1", EquipmentSlot.BOOTS, EquipmentItem.WindstriderSandals.id),
            )
        )
        val highSpiritPet = Pet("pet2", "t1", "Luma", "wisp_owl", PetStage.ADULT, 5_000L, 0, level = 20)
        val boostedPace = CampfireStaminaEngine.virtualStepsPerMinute(
            loadout = bootsLoadout,
            activePartnerPet = highSpiritPet,
        )
        assertTrue(boostedPace > basePace)

        // 15-minute completed Auto-March generates 15 * pace virtual steps
        val marchStart = 1_000_000L
        val marchEnd = marchStart + 15 * 60_000L
        val batch = CampfireStaminaEngine.computeAutoMarchSteps(
            lastSyncEpochMillis = marchStart,
            autoMarchEndsAtEpochMillis = marchEnd,
            nowEpochMillis = marchEnd + 120_000L,
            loadout = PlayerLoadout.empty(),
            activePartnerPet = null,
        )
        assertTrue(batch.isCompleted)
        assertEquals(900L, batch.virtualSteps)
        assertEquals(0L, batch.remainingMillis)
    }

    @Test
    fun sandboxBackendPersistsMasteryAutoMarchStewAndLootScroll() = runTest {
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("passb@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-passb@kinhearth.dev", "Aria")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Emberwatch")

        // Upgrade Cozy Bed to Lv.3 (150 max stamina) and grant 1 Trailblazer's Stew
        backend.upsertPlayerHomestead(PlayerHomestead(playerId = initSnap.player.id, cozyBedLevel = 3))
        val snap1 = backend.loadSnapshot("sandbox-passb@kinhearth.dev", "Aria")
        backend.grantPersonalRewards(
            playerId = snap1.player.id,
            tribeId = tribe.id,
            rewardItems = mapOf(StaminaConsumableItem.TrailblazersStew.id to 1L),
            currentPersonalInventory = snap1.personalInventory,
            scoutingPoints = 0L,
            currentTribeInventory = snap1.tribeInventory,
        )

        // Start 15m Auto-March (40 stamina) -> leaves 60 stamina and sets autoMarchEndsAt
        val marchEnd = backend.startCouchAutoMarch(
            playerId = snap1.player.id,
            staminaCost = AutoMarchOption.SHORT_15M.staminaCost,
            durationMinutes = AutoMarchOption.SHORT_15M.durationMinutes,
            maxStamina = 150,
            cozyBedLevel = 3,
        )
        assertTrue(marchEnd > 0L)

        // Reject starting a second concurrent Auto-March
        assertFailsWith<IllegalArgumentException> {
            backend.startCouchAutoMarch(
                playerId = snap1.player.id,
                staminaCost = 40,
                durationMinutes = 15,
                maxStamina = 150,
                cozyBedLevel = 3,
            )
        }

        // Consume Trailblazer's Stew (+50 stamina -> 110)
        val restored = backend.consumeTrailblazersStew(snap1.player.id, cozyBedLevel = 3)
        assertEquals(110, restored)

        val snapAfterStew = backend.loadSnapshot("sandbox-passb@kinhearth.dev", "Aria")
        assertEquals(0L, snapAfterStew.personalInventory.quantityOf(StaminaConsumableItem.TrailblazersStew.id))
        assertEquals(110, snapAfterStew.player.campfireStamina)

        // Switch active hex to Mossy Quarry (0, 1) and persist 1,200 steps + AdventureSummary
        backend.updateActiveAdventureHex(snapAfterStew.player.id, HexCoordinate.STARTER_QUARRY)
        val quarryHex = snapAfterStew.exploredHexes.first { it.coordinate == HexCoordinate.STARTER_QUARRY }
        val resolution = StepResolver(random = Random(12)).resolve(
            stepDelta = 1_200L,
            hex = quarryHex,
            player = snapAfterStew.player,
        )
        val summary = AdventureSummary(
            summaryId = "sum-1",
            source = AdventureSource.AUTO_MARCH,
            hexQ = quarryHex.coordinate.q,
            hexR = quarryHex.coordinate.r,
            zoneName = quarryHex.displayTitle,
            stepsWalked = resolution.stepsProcessed,
            actionsResolved = resolution.actionsResolved,
            xpGained = resolution.xpGained,
            itemsGathered = resolution.resourceDrops.mapKeys { it.key.dbKey },
            masteryStarsGained = resolution.masteryStarsGained,
            hexMasteryStarsAfter = resolution.hexMasteryStarsAfter,
        )
        backend.persistStepResolution(
            player = snapAfterStew.player,
            tribeId = tribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = snapAfterStew.personalInventory,
            currentTribeInventory = snapAfterStew.tribeInventory,
            result = resolution,
            resolvedHexCoordinate = quarryHex.coordinate,
            adventureSummary = summary,
            clearAutoMarchEndsAt = true,
        )

        val snapAfterSync = backend.loadSnapshot("sandbox-passb@kinhearth.dev", "Aria")
        assertEquals(HexCoordinate.STARTER_QUARRY, snapAfterSync.player.activeHexCoordinate)
        assertNull(snapAfterSync.player.autoMarchEndsAtEpochMillis)
        val savedSummary = assertNotNull(snapAfterSync.player.lastAdventureSummary)
        assertEquals(1_200L, savedSummary.stepsWalked)
        val updatedQuarry = snapAfterSync.exploredHexes.first { it.coordinate == HexCoordinate.STARTER_QUARRY }
        assertEquals(1_200L, updatedQuarry.stepsInvested)
        assertEquals(1, updatedQuarry.masteryStars)

        // Dismiss "While You Were Out" Loot Scroll
        backend.dismissAdventureSummary(snapAfterSync.player.id)
        val snapAfterDismiss = backend.loadSnapshot("sandbox-passb@kinhearth.dev", "Aria")
        assertNull(snapAfterDismiss.player.lastAdventureSummary)
    }
}
