package com.aimfirststudios.walkrpg.data.local

import com.aimfirststudios.walkrpg.domain.engine.ExpeditionResolver
import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.ExpeditionDuration
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.CraftRecipe
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.WorldBossCatalog
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

        // Walk enough steps to hatch egg (2,000) and raise to Adult stage under Milestone 2 pacing
        val stepsToAdult = 2_000L + com.aimfirststudios.walkrpg.domain.engine.PetProgression.totalBondXpForLevel(20)
        val walkResult = resolver.resolve(
            stepDelta = stepsToAdult,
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
        assertEquals(PetStage.ADULT, hatchedPartner.stage)
        assertEquals(stepsToAdult, postWalk.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS))
        assertTrue(postWalk.playerSkills.xpOf(SkillType.FORAGING) > 0L)
        assertTrue(postWalk.playerSkills.xpOf(SkillType.BONDING) > 0L)

        // Start a real-time craft for Swiftleaf Boots, then claim it
        val recipe = CraftRecipe.CraftSwiftleafBoots
        assertTrue(postWalk.personalInventory.canAffordItems(recipe.allItemCosts))
        val updatedInvAfterCraftStart = postWalk.personalInventory.withSpentItems(recipe.allItemCosts)
        val job = backend.startCraftingJob(
            playerId = postWalk.player.id,
            recipeKey = recipe.id,
            updatedPersonalInventory = updatedInvAfterCraftStart,
            spentItemIds = recipe.allItemCosts.keys,
            startedAtEpochMillis = 1_000L,
            finishesAtEpochMillis = 31_000L,
        )
        assertEquals(1, backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan").activeCraftingJobs.size)

        val updatedCraftingSkill = postWalk.playerSkills.withAddedXp(
            playerId = postWalk.player.id,
            skill = SkillType.FORGING,
            xpDelta = recipe.craftingXpReward,
        ).skillOf(postWalk.player.id, SkillType.FORGING)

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
        assertEquals(recipe.craftingXpReward, postClaim.playerSkills.xpOf(SkillType.FORGING))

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
        assertTrue(postQuarry.playerSkills.xpOf(SkillType.FORAGING) > postWalk.playerSkills.xpOf(SkillType.FORAGING))

        // Donate gathered resources to Tribe and upgrade Watchtower
        val cost = BuildingCatalog.upgradeCost(BuildingType.WATCHTOWER, currentLevel = 1)
        backend.grantPersonalRewards(
            playerId = postQuarry.player.id,
            tribeId = createdTribe.id,
            rewardItems = cost.allItemCosts,
            currentPersonalInventory = postQuarry.personalInventory,
            scoutingPoints = 0L,
            currentTribeInventory = postQuarry.tribeInventory,
        )
        backend.donateToTribe(createdTribe.id, ItemKey.OAK_WOOD, cost.oakWood)
        backend.donateToTribe(createdTribe.id, ItemKey.RIVER_STONE, cost.riverStone)
        if (cost.ironOre > 0L) {
            backend.donateToTribe(createdTribe.id, ItemKey.IRON_ORE, cost.ironOre)
        }
        backend.donateToTribe(createdTribe.id, ItemKey.SUNBERRY, cost.sunberry)

        val newWatchtowerLevel = backend.upgradeTribeBuilding(
            tribeId = createdTribe.id,
            buildingType = BuildingType.WATCHTOWER,
            woodCost = cost.oakWood,
            stoneCost = cost.riverStone,
            oreCost = cost.ironOre,
            berryCost = cost.sunberry,
            starlightShardCost = cost.starlightShards,
        )
        assertEquals(2, newWatchtowerLevel)
        val postUpgrade = backend.loadSnapshot("sandbox-rowan@kinhearth.dev", "Rowan")
        assertEquals(2, postUpgrade.tribeBuildings.levelOf(BuildingType.WATCHTOWER))
    }

    @Test
    fun fullPhase2BLoopHexUnlockSanctuaryExpeditionAndActivityLog() = runTest {
        val backend = InMemorySandboxBackend()
        val resolver = StepResolver(random = Random(77))

        backend.signUpWithEmail("aria@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-aria@kinhearth.dev", "Aria")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Starhearth")

        val snap1 = backend.loadSnapshot("sandbox-aria@kinhearth.dev", "Aria")
        assertEquals(3, snap1.exploredHexes.size)
        val starterWoods = snap1.exploredHexes.first { it.coordinate == HexCoordinate.STARTER_WOODS }

        // Equip starter Mosskit egg & walk 5,000 steps to hatch + earn 5,000 Scouting Points
        val starterEgg = snap1.tribePets.single().pet
        backend.equipPartnerPet(tribe.id, starterEgg.id)
        val walk1 = resolver.resolve(
            stepDelta = 5_000L,
            hex = starterWoods,
            player = snap1.player,
            playerSkills = snap1.playerSkills,
            loadout = snap1.playerLoadout,
            tribeBuildings = snap1.tribeBuildings,
            activePartnerPet = starterEgg,
        )
        backend.persistStepResolution(
            player = snap1.player,
            tribeId = tribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = snap1.personalInventory,
            currentTribeInventory = snap1.tribeInventory,
            result = walk1,
        )

        val snap2 = backend.loadSnapshot("sandbox-aria@kinhearth.dev", "Aria")
        assertEquals(5_000L, snap2.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS))

        // Unlock a Tier 2 adjacent frontier hex (cost = 4,000 Scouting Points)
        val frontier = WorldMapGenerator.frontierHexes(tribe.id, snap2.exploredHexes)
        val tierTwoTarget = frontier.first { it.tier == 2 }
        backend.unlockTribeHex(
            tribeId = tribe.id,
            coordinate = tierTwoTarget.coordinate,
            biome = tierTwoTarget.biome,
            tier = tierTwoTarget.tier,
            scoutingCost = tierTwoTarget.scoutingCost,
        )

        val snap3 = backend.loadSnapshot("sandbox-aria@kinhearth.dev", "Aria")
        assertEquals(4, snap3.exploredHexes.size)
        assertEquals(1_000L, snap3.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS))
        assertTrue(snap3.tribeActivityFeed.any { it.eventType == "hex_unlocked" })

        // Return Mosskit to Sanctuary, rename it, dispatch onto a 2-hour expedition, then claim
        val partnerPet = assertNotNull(snap3.activePartnerPet)
        backend.renamePet(partnerPet.id, "Bramblefoot")
        backend.returnPartnerPetToSanctuary(tribe.id, partnerPet.id)

        val startedAt = 10_000L
        val finishesAt = startedAt + ExpeditionDuration.TWO_HOURS.durationMillis
        val expedition = backend.dispatchPetExpedition(
            tribeId = tribe.id,
            petId = partnerPet.id,
            dispatchedByPlayerId = snap3.player.id,
            targetCoordinate = HexCoordinate.STARTER_WOODS,
            startedAtEpochMillis = startedAt,
            finishesAtEpochMillis = finishesAt,
        )

        // Verify pet on expedition cannot be equipped as active partner
        assertFailsWith<IllegalArgumentException> {
            backend.equipPartnerPet(tribe.id, partnerPet.id)
        }

        val snap4 = backend.loadSnapshot("sandbox-aria@kinhearth.dev", "Aria")
        val petEntry = snap4.tribePets.first { it.pet.id == partnerPet.id }
        assertEquals("Bramblefoot", petEntry.pet.name)
        assertEquals(PetCustodyRole.EXPEDITION, petEntry.custody.role)
        assertEquals(1, snap4.activeExpeditions.size)

        // Claim expedition (Mosskit on Whispering Woods gets +30% element match)
        val reward = ExpeditionResolver.resolveReward(
            pet = petEntry.pet,
            targetHex = starterWoods,
            durationHours = expedition.durationHours,
            sanctuaryLevel = snap4.tribeBuildings.levelOf(BuildingType.PET_SANCTUARY),
            random = Random(17),
        )
        assertTrue(reward.elementMatched)
        val updatedSkill = snap4.playerSkills
            .withAddedXp(snap4.player.id, SkillType.BONDING, reward.beastTamingXpGained)
            .skillOf(snap4.player.id, SkillType.BONDING)

        backend.claimPetExpedition(
            playerId = snap4.player.id,
            tribeId = tribe.id,
            expeditionId = expedition.id,
            updatedPet = reward.updatedPet,
            resourceDrops = reward.resourceDrops,
            currentPersonalInventory = snap4.personalInventory,
            updatedBeastTamingSkill = updatedSkill,
        )
        backend.logTribeActivity(
            tribeId = tribe.id,
            actorPlayerId = snap4.player.id,
            eventType = "expedition_claimed",
            summary = "Aria claimed Bramblefoot's expedition from Whispering Woods!",
        )

        val snap5 = backend.loadSnapshot("sandbox-aria@kinhearth.dev", "Aria")
        assertTrue(snap5.activeExpeditions.isEmpty())
        assertEquals(PetCustodyRole.SANCTUARY, snap5.tribePets.first().custody.role)
        assertTrue(snap5.tribeActivityFeed.any { it.eventType == "expedition_claimed" })
    }

    @Test
    fun overdriveStepsPersistAndDecrementAcrossSandboxSyncs() = runTest {
        val backend = InMemorySandboxBackend()
        val resolver = StepResolver(random = Random(15))

        backend.signUpWithEmail("leo@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-leo@kinhearth.dev", "Leo")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Ironhearth")
        val snap1 = backend.loadSnapshot("sandbox-leo@kinhearth.dev", "Leo")

        // 1) Sync a 30m workout with 0 steps -> grants 1,500 Overdrive Steps
        val workoutSync = resolver.resolve(
            stepDelta = 0L,
            zone = StarterZone.WHISPERING_WOODS,
            player = snap1.player,
            workoutMinutes = 30,
        )
        backend.persistStepResolution(
            player = snap1.player,
            tribeId = tribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = snap1.personalInventory,
            currentTribeInventory = snap1.tribeInventory,
            result = workoutSync,
        )
        val afterWorkout = backend.loadSnapshot("sandbox-leo@kinhearth.dev", "Leo")
        assertEquals(1_500, afterWorkout.player.overdriveStepsRemaining)

        // 2) Walk 500 steps -> consumes 500 Overdrive Steps, leaving 1,000
        val walkSync = resolver.resolve(
            stepDelta = 500L,
            zone = StarterZone.WHISPERING_WOODS,
            player = afterWorkout.player,
            playerSkills = afterWorkout.playerSkills,
            loadout = afterWorkout.playerLoadout,
            tribeBuildings = afterWorkout.tribeBuildings,
        )
        backend.persistStepResolution(
            player = afterWorkout.player,
            tribeId = tribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = afterWorkout.personalInventory,
            currentTribeInventory = afterWorkout.tribeInventory,
            result = walkSync,
        )
        val afterWalk = backend.loadSnapshot("sandbox-leo@kinhearth.dev", "Leo")
        assertEquals(1_000, afterWalk.player.overdriveStepsRemaining)
    }

    @Test
    fun fullWorldBossLoopDealDamageDefeatLogVictoryAndClaimChestOnce() = runTest {
        val backend = InMemorySandboxBackend()
        val resolver = StepResolver(random = Random(31))

        backend.signUpWithEmail("kaelen@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-kaelen@kinhearth.dev", "Kaelen")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Dawnwatch")
        val snap1 = backend.loadSnapshot("sandbox-kaelen@kinhearth.dev", "Kaelen")

        val boss = assertNotNull(snap1.activeWorldBoss)
        assertEquals(1, boss.tier)
        assertEquals(boss.maxHp, boss.currentHp)

        val woods = snap1.exploredHexes.first { it.coordinate == HexCoordinate.STARTER_WOODS }
        val walk = resolver.resolve(
            stepDelta = 1_500L,
            hex = woods,
            player = snap1.player,
            playerSkills = snap1.playerSkills,
            loadout = snap1.playerLoadout,
            tribeBuildings = snap1.tribeBuildings,
        )
        assertTrue(walk.worldBossDamage > 0L)

        val damaged = backend.dealWorldBossDamage(boss.id, walk.worldBossDamage)
        assertEquals(boss.maxHp - walk.worldBossDamage, damaged.currentHp)
        assertEquals(false, damaged.defeated)

        // Deal overwhelming damage to defeat the boss and clamp HP at 0
        val defeatedBoss = backend.dealWorldBossDamage(boss.id, boss.maxHp * 2L)
        assertEquals(0L, defeatedBoss.currentHp)
        assertTrue(defeatedBoss.defeated)

        val snapAfterDefeat = backend.loadSnapshot("sandbox-kaelen@kinhearth.dev", "Kaelen")
        assertTrue(snapAfterDefeat.tribeActivityFeed.any { it.eventType == "boss_defeated" })

        val reward = WorldBossCatalog.chestRewardFor(defeatedBoss)
        val claimedBoss = backend.claimWorldBossReward(
            playerId = snapAfterDefeat.player.id,
            tribeId = tribe.id,
            bossId = boss.id,
            reward = reward,
            currentPersonalInventory = snapAfterDefeat.personalInventory,
            updatedPlayer = snapAfterDefeat.player.copy(xp = snapAfterDefeat.player.xp + reward.xpBonus),
        )
        assertTrue(claimedBoss.hasClaimedReward(snapAfterDefeat.player.id))

        val postClaim = backend.loadSnapshot("sandbox-kaelen@kinhearth.dev", "Kaelen")
        assertTrue(postClaim.personalInventory.quantityOf(ItemKey.OAK_WOOD) >= reward.materials.getValue(ItemKey.OAK_WOOD))
        assertEquals(2, postClaim.tribePets.size)
        assertTrue(postClaim.tribePets.any { it.pet.isEgg && it.pet.species == reward.bonusEggSpeciesKey })

        // Double claim must fail
        assertFailsWith<IllegalArgumentException> {
            backend.claimWorldBossReward(
                playerId = postClaim.player.id,
                tribeId = tribe.id,
                bossId = boss.id,
                reward = reward,
                currentPersonalInventory = postClaim.personalInventory,
                updatedPlayer = postClaim.player,
            )
        }
    }

    @Test
    fun fullPetFusionLoopFusesTwoSanctuaryAdultsIntoHybridEggAndUpdatesCodex() = runTest {
        val backend = InMemorySandboxBackend()
        val resolver = StepResolver(random = Random(53))

        backend.signUpWithEmail("mira@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-mira@kinhearth.dev", "Mira")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Emberglen")

        // Adopt two extra eggs: Bramble Pup (Terra) and Ember Newt (Ember)
        val brambleEgg = backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, "bramble_pup", 0L)
        val emberEgg = backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, "ember_newt", 0L)

        // Walk enough steps to hatch and raise both Sanctuary eggs to Adult stage (Lv. 20+)
        val snapBeforeWalk = backend.loadSnapshot("sandbox-mira@kinhearth.dev", "Mira")
        val woods = snapBeforeWalk.exploredHexes.first { it.coordinate == HexCoordinate.STARTER_WOODS }
        val stepsToAdult = 2_000L + com.aimfirststudios.walkrpg.domain.engine.PetProgression.totalBondXpForLevel(20)
        val bigWalk = resolver.resolve(
            stepDelta = stepsToAdult,
            hex = woods,
            player = snapBeforeWalk.player,
            playerSkills = snapBeforeWalk.playerSkills,
        )
        val raisedEmber = com.aimfirststudios.walkrpg.domain.engine.PetProgression.applyWalkSteps(
            pet = emberEgg,
            stepDelta = stepsToAdult,
        ).updatedPet
        val raisedPebble = com.aimfirststudios.walkrpg.domain.engine.PetProgression.applyWalkSteps(
            pet = brambleEgg,
            stepDelta = stepsToAdult,
        ).updatedPet
        assertEquals(PetStage.ADULT, raisedEmber.stage)
        assertEquals(PetStage.ADULT, raisedPebble.stage)

        backend.persistStepResolution(
            player = snapBeforeWalk.player,
            tribeId = tribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = snapBeforeWalk.personalInventory,
            currentTribeInventory = snapBeforeWalk.tribeInventory,
            result = bigWalk,
        )
        backend.updateIncubatorPets(listOf(raisedEmber, raisedPebble))

        val preFusion = backend.loadSnapshot("sandbox-mira@kinhearth.dev", "Mira")
        val brambleEntry = preFusion.tribePets.first { it.pet.id == brambleEgg.id }
        val emberEntry = preFusion.tribePets.first { it.pet.id == emberEgg.id }
        val recipe = assertNotNull(PetFusionCatalog.resolveRecipe(brambleEntry.pet, emberEntry.pet))
        assertEquals(PetSpeciesCatalog.MagmaDrake, recipe.resultSpecies)
        val inheritedTraits = PetFusionCatalog.inheritTraits(brambleEntry.pet, emberEntry.pet)
        backend.grantPersonalRewards(
            playerId = preFusion.player.id,
            tribeId = tribe.id,
            rewardItems = PetFusionCatalog.fusionCost(recipe.resultSpecies.rarity),
            currentPersonalInventory = preFusion.personalInventory,
            scoutingPoints = 0L,
            currentTribeInventory = preFusion.tribeInventory,
        )

        val hybridEgg = backend.fuseTribePets(
            tribeId = tribe.id,
            petAId = brambleEntry.pet.id,
            petBId = emberEntry.pet.id,
            newName = "Pyroclast",
            resultSpecies = recipe.resultSpecies.speciesKey,
            resultRarity = recipe.resultSpecies.rarity,
            inheritedTraits = inheritedTraits,
        )
        assertEquals(PetStage.EGG, hybridEgg.stage)
        assertEquals(3_500, hybridEgg.hatchStepsRemaining)
        assertEquals(PetSpeciesCatalog.MagmaDrake.speciesKey, hybridEgg.species)
        assertEquals(inheritedTraits, hybridEgg.traits)

        val postFusion = backend.loadSnapshot("sandbox-mira@kinhearth.dev", "Mira")
        assertTrue(postFusion.tribePets.none { it.pet.id == brambleEgg.id || it.pet.id == emberEgg.id })
        val fusedEntry = postFusion.tribePets.first { it.pet.id == hybridEgg.id }
        assertEquals(PetCustodyRole.SANCTUARY, fusedEntry.custody.role)
        assertTrue(postFusion.tribeActivityFeed.any { it.eventType == "pet_fused" })
        assertTrue(postFusion.fusionCodex.any { it.resultSpecies == PetSpeciesCatalog.MagmaDrake.speciesKey })

        // Walk 3,500 steps to hatch the hybrid Magma Drake
        val hatchedHybrid = com.aimfirststudios.walkrpg.domain.engine.PetProgression.applyWalkSteps(
            pet = fusedEntry.pet,
            stepDelta = 3_500L,
        ).updatedPet
        backend.updateIncubatorPets(listOf(hatchedHybrid))

        val postHatch = backend.loadSnapshot("sandbox-mira@kinhearth.dev", "Mira")
        val drake = postHatch.tribePets.first { it.pet.id == hybridEgg.id }.pet
        assertEquals(PetStage.ADOLESCENT, drake.stage)
        assertEquals("Pyroclast", drake.name)
        assertEquals(PetSpeciesCatalog.MagmaDrake, drake.speciesInfo)
    }
}
