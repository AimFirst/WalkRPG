package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.HealingPotionItem
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.HomesteadFurnitureType
import com.kinhearth.domain.catalog.PetElement
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CombatGambitsAndGiftsTest {

    private fun basePlayer(gambit: CombatGambit = CombatGambit.DEFAULT) = Player(
        id = "player-1",
        userId = "user-1",
        displayName = "Rowan",
        level = 3,
        xp = 500L,
        lastStepSyncEpochMillis = 1_000L,
        combatGambit = gambit,
    )

    @Test
    fun tierTwoCombatConsumesBrewedPotionsAndAvoidsDefeatPenalties() {
        val tierThreeCavern = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate(2, 1),
            biome = HexBiome.CRYSTAL_CAVERN,
            tier = 3,
        )
        val playerWithPotionGambit = basePlayer(
            gambit = CombatGambit(
                healThresholdPercent = 75,
                prioritizeElementalAdvantage = true,
                autoDrinkPotion = true,
            )
        )
        val playerNoPotionGambit = basePlayer(
            gambit = CombatGambit(
                healThresholdPercent = 40,
                prioritizeElementalAdvantage = false,
                autoDrinkPotion = false,
            )
        )
        val potionsInventory = InventoryMap(
            mapOf(
                HealingPotionItem.HealingDraught.id to 8L,
                HealingPotionItem.GreaterElixir.id to 4L,
            )
        )

        val noPotionResult = StepResolver(random = Random(17)).resolve(
            stepDelta = 2_500L,
            hex = tierThreeCavern,
            player = playerNoPotionGambit,
            personalInventory = potionsInventory,
        )
        val potionResult = StepResolver(random = Random(17)).resolve(
            stepDelta = 2_500L,
            hex = tierThreeCavern,
            player = playerWithPotionGambit,
            personalInventory = potionsInventory,
        )

        assertTrue(noPotionResult.combatEncounters > 0)
        assertTrue(noPotionResult.defeatPenaltiesTriggered > 0)
        assertEquals(0, noPotionResult.potionsConsumed.values.sum().toInt())

        assertTrue(potionResult.potionsConsumed.values.sum() > 0L)
        assertTrue(potionResult.defeatPenaltiesAvoided > 0)
        assertTrue(potionResult.defeatPenaltiesTriggered <= noPotionResult.defeatPenaltiesTriggered)
        assertTrue(potionResult.monstersDefeated >= noPotionResult.monstersDefeated)
    }

    @Test
    fun elementalRuneAppliesAcrossAllFiveElementsAndStacksPartnerSynergy() {
        val elementCases = listOf(
            HexBiome.MISTY_BOG to Pair(PetElement.FLAME, "Emberpup"),
            HexBiome.WHISPERING_WOODS to Pair(PetElement.MOSS, "Mosskit"),
            HexBiome.MOSSY_QUARRY to Pair(PetElement.STONE, "Craglet"),
            HexBiome.FROSTPEAK_RIDGE to Pair(PetElement.FROST, "Frostling"),
            HexBiome.CRYSTAL_CAVERN to Pair(PetElement.ASTRAL, "Starwisp"),
        )

        elementCases.forEach { (biome, pair) ->
            val (expectedElement, speciesKey) = pair
            val partner = Pet(
                id = "pet-${expectedElement.dbKey}",
                originTribeId = "tribe-1",
                name = speciesKey,
                species = speciesKey,
                stage = PetStage.TEEN,
                bondXp = 1_800L,
                hatchStepsRemaining = 0,
            )

            val disabledEval = CombatGambitEvaluator.evaluateElementalBonus(
                gambit = CombatGambit(prioritizeElementalAdvantage = false),
                biome = biome,
                activePartnerPet = partner,
            )
            assertEquals(1.0, disabledEval.powerMultiplier, 0.0001)
            assertFalse(disabledEval.isAdvantageActive)

            val runeOnlyEval = CombatGambitEvaluator.evaluateElementalBonus(
                gambit = CombatGambit(prioritizeElementalAdvantage = true),
                biome = biome,
                activePartnerPet = null,
            )
            assertEquals(expectedElement, runeOnlyEval.activeElement)
            assertTrue(runeOnlyEval.isAdvantageActive)
            assertFalse(runeOnlyEval.hasPartnerSynergy)
            assertEquals(1.15, runeOnlyEval.powerMultiplier, 0.0001)

            val synergyEval = CombatGambitEvaluator.evaluateElementalBonus(
                gambit = CombatGambit(prioritizeElementalAdvantage = true),
                biome = biome,
                activePartnerPet = partner,
            )
            assertTrue(synergyEval.hasPartnerSynergy)
            assertEquals(1.30, synergyEval.powerMultiplier, 0.0001)
        }
    }

    @Test
    fun winRateSimulationReflectsTacticalGambitsAndPotionInventory() {
        val player = basePlayer()
        val stats = PlayerStatsCalculator.compute(
            player = player,
            skills = PlayerSkillsMap.defaultFor(player.id),
            loadout = PlayerLoadout.empty(),
            tribeBuildings = TribeBuildingsMap.defaultFor("tribe-1"),
        )
        val hexes = listOf(
            ExploredHex("tribe-1", HexCoordinate(1, 0), HexBiome.WHISPERING_WOODS, tier = 1),
            ExploredHex("tribe-1", HexCoordinate(2, 0), HexBiome.MISTY_BOG, tier = 2),
            ExploredHex("tribe-1", HexCoordinate(3, 0), HexBiome.FROSTPEAK_RIDGE, tier = 3),
        )

        val simWithoutPotions = CombatGambitEvaluator.simulateUnlockedTierWinRates(
            stats = stats,
            gambit = CombatGambit(healThresholdPercent = 65, prioritizeElementalAdvantage = false, autoDrinkPotion = true),
            personalInventory = InventoryMap(),
            activePartnerPet = null,
            exploredHexes = hexes,
        )
        val simWithTactics = CombatGambitEvaluator.simulateUnlockedTierWinRates(
            stats = stats,
            gambit = CombatGambit(healThresholdPercent = 65, prioritizeElementalAdvantage = true, autoDrinkPotion = true),
            personalInventory = InventoryMap(mapOf(HealingPotionItem.HealingDraught.id to 3L)),
            activePartnerPet = null,
            exploredHexes = hexes,
        )

        assertEquals(3, simWithTactics.size)
        val tier3Base = simWithoutPotions.first { it.tier == 3 }
        val tier3Tactical = simWithTactics.first { it.tier == 3 }
        assertTrue(tier3Tactical.potionSustained)
        assertTrue(tier3Tactical.tacticalWinRatePct > tier3Base.tacticalWinRatePct)
    }

    @Test
    fun tribeGiftMailboxLifecycleTransfersItemsSafelyBetweenTribeMembers() = runTest {
        val backend = InMemorySandboxBackend()

        // 1) Rowan signs up, founds a tribe, crafts/equips Sunfire Blade and brews Healing Draughts
        backend.signUpWithEmail("rowan@kinhearth.dev", "secret123")
        val rowanInit = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        val tribe = backend.createTribeWithStarterEgg(rowanInit.player, "Hearthkin")

        // Seed Rowan's inventory with a crafted Sunfire Blade and 3 Healing Draughts via crafting claim
        val swordJob = backend.startCraftingJob(
            playerId = rowanInit.player.id,
            recipeKey = EquipmentItem.SunfireBlade.id,
            updatedPersonalInventory = InventoryMap(),
            spentItemKeys = emptySet(),
            startedAtEpochMillis = 1_000L,
            finishesAtEpochMillis = 2_000L,
        )
        backend.claimCraftingJob(
            playerId = rowanInit.player.id,
            jobId = swordJob.id,
            outputItemId = EquipmentItem.SunfireBlade.id,
            updatedOutputQuantity = 1L,
            updatedCraftingSkill = rowanInit.playerSkills.skillOf(rowanInit.player.id, com.kinhearth.domain.catalog.SkillType.CRAFTING),
        )
        backend.equipItem(rowanInit.player.id, EquipmentSlot.WEAPON, EquipmentItem.SunfireBlade.id)

        // 2) Mia joins the same tribe
        backend.signUpWithEmail("mia@kinhearth.dev", "secret123")
        val miaInit = backend.loadSnapshot("sandbox-mia@kinhearth.dev", "Mia")
        backend.joinTribeByInviteCode(miaInit.player, tribe.inviteCode)

        // Switch back to Rowan and verify self-gift & over-quantity fail
        backend.signInWithEmail("rowan@kinhearth.dev", "secret123")
        assertFailsWith<IllegalArgumentException> {
            backend.sendTribeGift(tribe.id, rowanInit.player.id, EquipmentItem.SunfireBlade.id, 1L, "To self")
        }
        assertFailsWith<IllegalArgumentException> {
            backend.sendTribeGift(tribe.id, miaInit.player.id, EquipmentItem.SunfireBlade.id, 2L, "Too many")
        }

        // Rowan gifts her equipped Sunfire Blade to Mia -> inventory drops to 0 and weapon unequips
        val gift = backend.sendTribeGift(
            tribeId = tribe.id,
            recipientPlayerId = miaInit.player.id,
            itemKey = EquipmentItem.SunfireBlade.id,
            quantity = 1L,
            message = "For your Tier II dungeon run!",
        )
        assertFalse(gift.claimed)

        val rowanPostGift = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertEquals(0L, rowanPostGift.personalInventory.quantityOf(EquipmentItem.SunfireBlade.id))
        assertNull(rowanPostGift.playerLoadout.itemIn(EquipmentSlot.WEAPON))
        assertEquals(1, rowanPostGift.sentGifts.size)
        assertTrue(rowanPostGift.tribeActivityFeed.any { it.eventType == "gift_sent" })

        // Unauthorized claim by Rowan fails
        assertFailsWith<IllegalArgumentException> {
            backend.claimTribeGift(gift.id)
        }

        // Mia signs in, sees the gift in her mailbox, and claims it
        backend.signInWithEmail("mia@kinhearth.dev", "secret123")
        val miaMailbox = backend.loadSnapshot("sandbox-mia@kinhearth.dev", "Mia")
        assertEquals(1, miaMailbox.incomingGifts.size)
        val claimed = backend.claimTribeGift(gift.id)
        assertTrue(claimed.claimed)

        // Double claim fails
        assertFailsWith<IllegalArgumentException> {
            backend.claimTribeGift(gift.id)
        }

        val miaAfterClaim = backend.loadSnapshot("sandbox-mia@kinhearth.dev", "Mia")
        assertTrue(miaAfterClaim.incomingGifts.isEmpty())
        assertEquals(1L, miaAfterClaim.personalInventory.quantityOf(EquipmentItem.SunfireBlade.id))
    }

    @Test
    fun homesteadUpgradeAndFurniturePerksPersistAndShowInTribeRoster() = runTest {
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("elena@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-elena@kinhearth.dev", "Elena")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Pinecrest")

        val snap1 = backend.loadSnapshot("sandbox-elena@kinhearth.dev", "Elena")
        val homestead = assertNotNull(snap1.playerHomestead)
        assertEquals(1, homestead.cabinTier)
        assertEquals(1, homestead.cozyBedLevel)

        // Upgrade cabin to Tier 2, award AP, and upgrade Cozy Bed & Pet Cushion
        val upgraded = backend.upsertPlayerHomestead(
            homestead = PlayerHomestead(
                playerId = initSnap.player.id,
                cabinTier = 2,
                achievementPoints = 3,
            ),
        )
        assertEquals(2, upgraded.cabinTier)
        assertEquals(3, upgraded.achievementPoints)

        val newBedLevel = backend.upgradeHomesteadFurniture(
            playerId = initSnap.player.id,
            furnitureType = HomesteadFurnitureType.COZY_BED,
            pointCost = 1,
        )
        assertEquals(2, newBedLevel)

        // Add demo family neighbor and verify both cabins appear in tribeMembers
        val neighbor = backend.addSandboxTribeMember(tribe.id, "Willow")
        assertEquals("Willow", neighbor.displayName)
        assertEquals(2, neighbor.homestead.cabinTier)

        val snap2 = backend.loadSnapshot("sandbox-elena@kinhearth.dev", "Elena")
        assertEquals(2, snap2.tribeMembers.size)
        val elenaEntry = snap2.tribeMembers.first { it.playerId == initSnap.player.id }
        assertEquals(2, elenaEntry.homestead.cabinTier)
        assertEquals(2, elenaEntry.homestead.cozyBedLevel)
        assertEquals(2, elenaEntry.homestead.achievementPoints)
        assertEquals(setOf(ItemKey.OAK_WOOD, ItemKey.RIVER_STONE), HomesteadCatalog.upgradeCost(1)?.keys)
    }
}
