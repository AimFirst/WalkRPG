package com.aimfirststudios.walkrpg.data.local

import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.CraftRecipe
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.SkillType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class KinhearthGameLoopTest {

    @Test
    fun fullPhase2ALoopWalkCraftClaimEquipDonateAndUpgradeBuilding() = runTest {
        val backend = InMemorySandboxBackend()
        val resolver = StepResolver(random = Random(99))

        backend.signUpWithEmail("rowan@kinhearth.dev", "secret123")
        val initialSnapshot = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertNull(initialSnapshot.activeTribe)
        assertEquals(SkillType.entries.size, initialSnapshot.playerSkills.skills.size)
        SkillType.entries.forEach { skill ->
            assertEquals(1, initialSnapshot.playerSkills.levelOf(skill))
        }

        val createdTribe = backend.createTribeWithStarterEgg(initialSnapshot.player, "Oakhaven")
        assertTrue(createdTribe.inviteCode.startsWith("KH-"))

        val afterTribe = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertEquals(1, afterTribe.tribePets.size)
        BuildingType.entries.forEach { building ->
            assertEquals(1, afterTribe.tribeBuildings.levelOf(building))
        }

        val starterEgg = afterTribe.tribePets.single().pet
        backend.equipPartnerPet(createdTribe.id, starterEgg.id)
        val equippedSnapshot = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertNotNull(equippedSnapshot.activePartnerPet)

        // Walk 5,000 steps to hatch egg, gather resources, and earn usage-based skill XP
        val walkResult = resolver.resolve(
            stepDelta = 5_000L,
            zone = StarterZone.WHISPERING_WOODS,
            player = equippedSnapshot.player,
            playerSkills = equippedSnapshot.playerSkills,
            loadout = equippedSnapshot.playerLoadout,
            tribeBuildings = equippedSnapshot.tribeBuildings,
            activePartnerPet = equippedSnapshot.activePartnerPet,
        )
        backend.persistStepResolution(
            player = equippedSnapshot.player,
            tribeId = createdTribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = equippedSnapshot.personalInventory,
            currentTribeInventory = equippedSnapshot.tribeInventory,
            result = walkResult,
        )

        val postWalk = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        val hatchedPartner = assertNotNull(postWalk.activePartnerPet)
        assertEquals(PetStage.GUARDIAN, hatchedPartner.stage)
        assertEquals(5_000L, postWalk.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS))
        assertTrue(postWalk.playerSkills.xpOf(SkillType.WOODCUTTING) > 0L)
        assertTrue(postWalk.playerSkills.xpOf(SkillType.BEAST_TAMING) > 0L)

        // Start a real-time craft for Swiftleaf Boots, then claim it
        val recipe = CraftRecipe.CraftSwiftleafBoots
        assertTrue(postWalk.personalInventory.canAfford(recipe.materialCosts))
        val updatedInvAfterCraftStart = recipe.materialCosts.entries.fold(postWalk.personalInventory) { inv, (key, cost) ->
            inv.withDelta(key, -cost)
        }
        val job = backend.startCraftingJob(
            playerId = postWalk.player.id,
            recipeKey = recipe.id,
            updatedPersonalInventory = updatedInvAfterCraftStart,
            spentItemKeys = recipe.materialCosts.keys,
            startedAtEpochMillis = 1_000L,
            finishesAtEpochMillis = 31_000L,
        )
        assertEquals(1, backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan").activeCraftingJobs.size)

        val updatedCraftingSkill = postWalk.playerSkills.withAddedXp(
            playerId = postWalk.player.id,
            skill = SkillType.CRAFTING,
            xpDelta = recipe.craftingXpReward,
        ).skillOf(postWalk.player.id, SkillType.CRAFTING)

        backend.claimCraftingJob(
            playerId = postWalk.player.id,
            jobId = job.id,
            outputItemId = recipe.outputItemId,
            updatedOutputQuantity = postWalk.personalInventory.quantityOf(recipe.outputItemId) + recipe.outputQuantity,
            updatedCraftingSkill = updatedCraftingSkill,
        )

        val postClaim = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertTrue(postClaim.activeCraftingJobs.isEmpty())
        assertEquals(1L, postClaim.personalInventory.quantityOf(EquipmentItem.SwiftleafBoots.id))
        assertEquals(recipe.craftingXpReward, postClaim.playerSkills.xpOf(SkillType.CRAFTING))

        // Equip Swiftleaf Boots into player_equipment
        backend.equipItem(postClaim.player.id, EquipmentSlot.BOOTS, EquipmentItem.SwiftleafBoots.id)
        val postEquip = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertEquals(EquipmentItem.SwiftleafBoots, postEquip.playerLoadout.itemIn(EquipmentSlot.BOOTS))

        // Walk 2,500 steps in Mossy Quarry with Swiftleaf Boots to gather River Stone & Mining XP
        val quarryWalkResult = resolver.resolve(
            stepDelta = 2_500L,
            zone = StarterZone.MOSSY_QUARRY,
            player = postEquip.player,
            playerSkills = postEquip.playerSkills,
            loadout = postEquip.playerLoadout,
            tribeBuildings = postEquip.tribeBuildings,
            activePartnerPet = postEquip.activePartnerPet,
        )
        backend.persistStepResolution(
            player = postEquip.player,
            tribeId = createdTribe.id,
            currentMembershipSteps = postEquip.activeMembership?.contributedScoutingSteps ?: 0L,
            currentPersonalInventory = postEquip.personalInventory,
            currentTribeInventory = postEquip.tribeInventory,
            result = quarryWalkResult,
        )

        val postQuarry = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertTrue(postQuarry.playerSkills.xpOf(SkillType.MINING) > 0L)

        // Donate gathered resources to Tribe and upgrade Watchtower (18 wood, 14 stone, 4 berries)
        val cost = BuildingCatalog.upgradeCost(BuildingType.WATCHTOWER, currentLevel = 1)
        backend.donateToTribe(createdTribe.id, ItemKey.OAK_WOOD, cost.oakWood)
        backend.donateToTribe(createdTribe.id, ItemKey.RIVER_STONE, cost.riverStone)
        backend.donateToTribe(createdTribe.id, ItemKey.SUNBERRY, cost.sunberry)

        val newWatchtowerLevel = backend.upgradeTribeBuilding(
            tribeId = createdTribe.id,
            buildingType = BuildingType.WATCHTOWER,
            woodCost = cost.oakWood,
            stoneCost = cost.riverStone,
            berryCost = cost.sunberry,
        )
        assertEquals(2, newWatchtowerLevel)
        val postUpgrade = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertEquals(2, postUpgrade.tribeBuildings.levelOf(BuildingType.WATCHTOWER))
    }
}
