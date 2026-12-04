package com.kinhearth.domain

import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerArenaProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.kinhearth.domain.catalog.ArenaCatalog
import com.kinhearth.domain.catalog.ArenaProgressRules
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.combat.ArenaCombatResolver
import com.kinhearth.domain.combat.ArenaMode
import com.kinhearth.domain.combat.DamagePopupKind
import com.kinhearth.domain.combat.ElementalAffinityRules
import com.kinhearth.domain.combat.SkirmishOutcome
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ArenaCombatAndProgressionTest {

    private fun testPlayer(
        level: Int = 5,
        stamina: Int = 100,
        arenaProgress: PlayerArenaProgress = PlayerArenaProgress(),
        gambit: CombatGambit = CombatGambit.DEFAULT,
    ) = Player(
        id = "hero-arena-1",
        userId = "user-arena-1",
        displayName = "Rowan",
        level = level,
        xp = 2_000L,
        campfireStamina = stamina,
        arenaProgress = arenaProgress,
        combatGambit = gambit,
        lastStepSyncEpochMillis = 1_000L,
    )

    private fun loadoutOf(vararg items: EquipmentItem) = PlayerLoadout(
        equipped = items.associate { item ->
            item.slot to EquippedItem(
                playerId = "hero-arena-1",
                slot = item.slot,
                itemKey = item.id,
                enhanceLevel = 1,
            )
        }
    )

    @Test
    fun bountyContractsStartAtLevelOneUnlockSequentiallyAndAllowLowerLevelReplay() {
        val contract = ArenaCatalog.bountyContracts.first() // Woodland Pack Stalker (T1)
        val initialProgress = PlayerArenaProgress()

        assertTrue(ArenaProgressRules.canChallengeBountyLevel(initialProgress, contract.contractId, 1))
        assertFalse(ArenaProgressRules.canChallengeBountyLevel(initialProgress, contract.contractId, 2))

        val gearedHero = testPlayer(level = 6, arenaProgress = initialProgress)
        val lv1Res = ArenaCombatResolver.resolveBounty(
            contract = contract,
            selectedLevel = 1,
            player = gearedHero,
            playerSkills = PlayerSkillsMap(
                mapOf(SkillType.COMBAT to PlayerSkill(gearedHero.id, SkillType.COMBAT, level = 6, xp = 2_000L))
            ),
            playerLoadout = loadoutOf(EquipmentItem.SunfireBlade, EquipmentItem.StoneguardPlate),
            tribeBuildings = TribeBuildingsMap.defaultFor("tribe-1"),
            seed = 77L,
        )

        assertEquals(SkirmishOutcome.VICTORY, lv1Res.outcome)
        assertEquals(2, lv1Res.unlockedNextBountyLevel)
        assertEquals(2, lv1Res.updatedArenaProgress.maxUnlockedLevelFor(contract.contractId))
        assertEquals(1, lv1Res.updatedArenaProgress.totalBountiesWon)
        assertEquals(1L, lv1Res.rawItemDrops[ArenaRewardItem.Tier1MonsterTrophy.id])
        assertEquals(contract.renownRewardAtLevel(1), lv1Res.rawItemDrops[ArenaRewardItem.HunterRenown.id])

        // Replaying Lv.1 after unlocking Lv.2 works and preserves maxUnlockedLevel == 2
        val replayPlayer = gearedHero.copy(arenaProgress = lv1Res.updatedArenaProgress)
        val replayRes = ArenaCombatResolver.resolveBounty(
            contract = contract,
            selectedLevel = 1,
            player = replayPlayer,
            playerSkills = PlayerSkillsMap(
                mapOf(SkillType.COMBAT to PlayerSkill(gearedHero.id, SkillType.COMBAT, level = 6, xp = 2_000L))
            ),
            playerLoadout = loadoutOf(EquipmentItem.SunfireBlade, EquipmentItem.StoneguardPlate),
            tribeBuildings = TribeBuildingsMap.defaultFor("tribe-1"),
            seed = 78L,
        )
        assertEquals(SkirmishOutcome.VICTORY, replayRes.outcome)
        assertNull(replayRes.unlockedNextBountyLevel)
        assertEquals(2, replayRes.updatedArenaProgress.maxUnlockedLevelFor(contract.contractId))
        assertEquals(2, replayRes.updatedArenaProgress.totalBountiesWon)
    }

    @Test
    fun apexWardenUnlocksOnlyWhenMatchingTierNonCitadelHexReachesThreeStars() {
        val citadelT1ThreeStar = ExploredHex("t1", HexCoordinate(0, 0), HexBiome.CITADEL, tier = 1, stepsInvested = 20_000L)
        val t1TwoStar = ExploredHex("t1", HexCoordinate(1, 0), HexBiome.WHISPERING_WOODS, tier = 1, stepsInvested = 14_999L)
        val t2ThreeStar = ExploredHex("t1", HexCoordinate(2, 0), HexBiome.MOSSY_QUARRY, tier = 2, stepsInvested = 15_000L)

        // Citadel and 2-star T1 do NOT unlock Tier 1 Warden; T2 3-star unlocks T2 only
        val hexesBeforeT1Mastery = listOf(citadelT1ThreeStar, t1TwoStar, t2ThreeStar)
        assertFalse(ArenaProgressRules.isWardenUnlocked(1, hexesBeforeT1Mastery))
        assertTrue(ArenaProgressRules.isWardenUnlocked(2, hexesBeforeT1Mastery))
        assertEquals(2, ArenaProgressRules.bestMasteryStarsForTier(1, hexesBeforeT1Mastery))
        assertEquals(3, ArenaProgressRules.bestMasteryStarsForTier(2, hexesBeforeT1Mastery))

        val t1ThreeStar = t1TwoStar.copy(stepsInvested = 15_000L)
        assertTrue(ArenaProgressRules.isWardenUnlocked(1, listOf(t1ThreeStar)))
    }

    @Test
    fun apexWardenPersistsPartialHpAcrossSkirmishesDropsWardenChestAndRespawnsAtNextLevel() {
        val warden = ArenaCatalog.apexWardens.first() // Tier 1 Blightbark Treant (320 HP at Lv.1)
        val player = testPlayer(level = 3)
        val skills = PlayerSkillsMap.defaultFor(player.id)
        val buildings = TribeBuildingsMap.defaultFor("tribe-1")
        val loadout = loadoutOf(EquipmentItem.OakClub, EquipmentItem.BarkskinVest)

        // Skirmish 1: partial chip against Lv.1 Warden -> Hero starts at 100% HP, Warden HP persists
        val firstSkirmish = ArenaCombatResolver.resolveApexWarden(
            warden = warden,
            player = player,
            playerSkills = skills,
            playerLoadout = loadout,
            tribeBuildings = buildings,
            seed = 101L,
        )
        assertEquals(SkirmishOutcome.WARDEN_CHIP, firstSkirmish.outcome)
        assertEquals(warden.maxHpAtLevel(1), firstSkirmish.enemyStartingHp)
        assertTrue(firstSkirmish.enemyRemainingHp in 1 until warden.maxHpAtLevel(1))
        assertNull(firstSkirmish.wardenRespawnedAtLevel)
        assertNull(firstSkirmish.rawItemDrops[ArenaRewardItem.StarlightShard.id])

        // Skirmish 2: Hero restarts at full 100% HP while Warden starts at persisted lower HP
        val playerAfterChip = player.copy(arenaProgress = firstSkirmish.updatedArenaProgress)
        val finisherSkills = PlayerSkillsMap(
            mapOf(SkillType.COMBAT to PlayerSkill(player.id, SkillType.COMBAT, level = 15, xp = 25_000L))
        )
        val finisherLoadout = loadoutOf(EquipmentItem.SunfireBlade, EquipmentItem.StoneguardPlate)

        var currentPlayer = playerAfterChip
        var finalResolution = ArenaCombatResolver.resolveApexWarden(
            warden = warden,
            player = currentPlayer,
            playerSkills = finisherSkills,
            playerLoadout = finisherLoadout,
            tribeBuildings = buildings,
            seed = 102L,
        )
        assertEquals(firstSkirmish.enemyRemainingHp, finalResolution.enemyStartingHp)
        assertEquals(finalResolution.combatant.heroMaxHp, finalResolution.turns.first().heroHpAfter)

        // Ensure victory + chest rollover within at most a couple skirmishes
        var safety = 0
        while (finalResolution.outcome != SkirmishOutcome.VICTORY && safety < 5) {
            currentPlayer = currentPlayer.copy(arenaProgress = finalResolution.updatedArenaProgress)
            finalResolution = ArenaCombatResolver.resolveApexWarden(
                warden = warden,
                player = currentPlayer,
                playerSkills = finisherSkills,
                playerLoadout = finisherLoadout,
                tribeBuildings = buildings,
                seed = 103L + safety,
            )
            safety += 1
        }

        assertEquals(SkirmishOutcome.VICTORY, finalResolution.outcome)
        assertEquals(0, finalResolution.enemyRemainingHp)
        assertEquals(2, finalResolution.wardenRespawnedAtLevel)
        assertTrue((finalResolution.rawItemDrops[ArenaRewardItem.StarlightShard.id] ?: 0L) >= 2L)
        assertTrue((finalResolution.rawItemDrops[ArenaRewardItem.Tier1MonsterTrophy.id] ?: 0L) >= 2L)

        val respawnState = finalResolution.updatedArenaProgress.stateForWarden(warden)
        assertEquals(2, respawnState.level)
        assertEquals(warden.maxHpAtLevel(2), respawnState.maxHp)
        assertEquals(warden.maxHpAtLevel(2), respawnState.currentHp)
        assertTrue(respawnState.maxHp > warden.maxHpAtLevel(1))
        assertEquals(1, finalResolution.updatedArenaProgress.totalWardensDefeated)
    }

    @Test
    fun combatResolverIsDeterministicAndAppliesElementalCounterMightAndSpiritStats() {
        val t3Warden = ArenaCatalog.apexWardens[2] // Tier 3 Frostbound Leviathan (FROST -> countered by FLAME)
        assertEquals(PetElement.FROST, t3Warden.element)
        assertEquals(PetElement.FLAME, ElementalAffinityRules.counterFor(t3Warden.element))

        val noRuneGambit = CombatGambit(prioritizeElementalAdvantage = false)
        val runeGambit = CombatGambit(prioritizeElementalAdvantage = true, preferredRuneElement = null)

        val neutralPlayer = testPlayer(level = 5, gambit = noRuneGambit)
        val skills = PlayerSkillsMap.defaultFor(neutralPlayer.id)
        val buildings = TribeBuildingsMap.defaultFor("tribe-1")
        val loadout = loadoutOf(EquipmentItem.OakClub)

        val neutralRunA = ArenaCombatResolver.resolveApexWarden(
            warden = t3Warden,
            player = neutralPlayer,
            playerSkills = skills,
            playerLoadout = loadout,
            tribeBuildings = buildings,
            activePartnerPet = null,
            seed = 999L,
        )
        val neutralRunB = ArenaCombatResolver.resolveApexWarden(
            warden = t3Warden,
            player = neutralPlayer,
            playerSkills = skills,
            playerLoadout = loadout,
            tribeBuildings = buildings,
            activePartnerPet = null,
            seed = 999L,
        )
        assertEquals(neutralRunA, neutralRunB)
        assertEquals(0, neutralRunA.elementalBonusHits)

        val flamePartner = Pet(
            id = "pet-flame-1",
            originTribeId = "tribe-1",
            name = "Cinder",
            species = "ember_newt",
            stage = PetStage.ADULT,
            bondXp = 10_000L,
            hatchStepsRemaining = 0,
            level = 10,
        )
        val elementalRun = ArenaCombatResolver.resolveApexWarden(
            warden = t3Warden,
            player = neutralPlayer.copy(combatGambit = runeGambit),
            playerSkills = skills,
            playerLoadout = loadout,
            tribeBuildings = buildings,
            activePartnerPet = flamePartner,
            seed = 999L,
        )
        assertTrue(elementalRun.combatant.elementalMatchup.hasPetCounter)
        assertTrue(elementalRun.combatant.elementalMatchup.hasRuneFocus)
        assertEquals(40, elementalRun.combatant.elementalMatchup.bonusPercent)
        assertTrue(elementalRun.elementalBonusHits > 0)
        assertTrue(elementalRun.totalDamageDealt > neutralRunA.totalDamageDealt)
        assertTrue(
            elementalRun.turns.any {
                it.popupKind == DamagePopupKind.ELEMENTAL_BONUS || it.popupKind == DamagePopupKind.CRIT_GOLD
            }
        )

        // Higher Might + Spirit increases critChance, blockChance, and damage mitigation
        val strongRun = ArenaCombatResolver.resolveApexWarden(
            warden = t3Warden,
            player = neutralPlayer.copy(combatGambit = runeGambit),
            playerSkills = PlayerSkillsMap(
                mapOf(
                    SkillType.COMBAT to PlayerSkill(neutralPlayer.id, SkillType.COMBAT, level = 12, xp = 12_000L),
                    SkillType.BEAST_TAMING to PlayerSkill(neutralPlayer.id, SkillType.BEAST_TAMING, level = 12, xp = 12_000L),
                )
            ),
            playerLoadout = loadoutOf(EquipmentItem.SunfireBlade, EquipmentItem.StoneguardPlate),
            tribeBuildings = buildings,
            activePartnerPet = flamePartner,
            seed = 999L,
        )
        assertTrue(strongRun.combatant.critChance > neutralRunA.combatant.critChance)
        assertTrue(strongRun.combatant.blockChance > neutralRunA.combatant.blockChance)
        assertTrue(strongRun.totalDamageDealt > elementalRun.totalDamageDealt)
    }

    @Test
    fun sandboxBackendPersistsStepStaminaRechargeAndArenaSkirmishRewards() = runTest {
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("arena-e2e@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-arena-e2e@kinhearth.dev", "Kael")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Ironhearth")

        // Walk 1,875 steps in starter Whispering Woods -> recharges +25 stamina on top of step progress
        val snap1 = backend.loadSnapshot("sandbox-arena-e2e@kinhearth.dev", "Kael")
        val woodsHex = snap1.exploredHexes.first { it.coordinate == HexCoordinate.STARTER_WOODS }
        val stepRes = StepResolver(random = Random(21)).resolve(
            stepDelta = 15_000L,
            hex = woodsHex,
            player = snap1.player,
        )
        assertEquals(0, stepRes.combatEncounters)
        assertEquals(3, stepRes.hexMasteryStarsAfter)

        backend.persistStepResolution(
            player = snap1.player,
            tribeId = tribe.id,
            currentMembershipSteps = 0L,
            currentPersonalInventory = snap1.personalInventory,
            currentTribeInventory = snap1.tribeInventory,
            result = stepRes,
            resolvedHexCoordinate = woodsHex.coordinate,
        )

        val snapAfterWalk = backend.loadSnapshot("sandbox-arena-e2e@kinhearth.dev", "Kael")
        assertTrue(ArenaProgressRules.isWardenUnlocked(1, snapAfterWalk.exploredHexes))

        // Execute Bounty Skirmish -> spends 25 Stamina (100 -> 75) and persists Hunter Renown + Trophy
        val contract = ArenaCatalog.bountyContracts.first()
        val bountyRes = ArenaCombatResolver.resolveBounty(
            contract = contract,
            selectedLevel = 1,
            player = snapAfterWalk.player,
            playerSkills = snapAfterWalk.playerSkills,
            playerLoadout = snapAfterWalk.playerLoadout,
            tribeBuildings = snapAfterWalk.tribeBuildings,
            seed = 55L,
        )
        assertEquals(ArenaMode.BOUNTY, bountyRes.mode)
        val remainingStamina = backend.persistArenaSkirmish(
            player = snapAfterWalk.player,
            resolution = bountyRes,
            staminaCost = 25,
            maxStamina = 100,
            cozyBedLevel = 1,
            currentPersonalInventory = snapAfterWalk.personalInventory,
            updatedCombatSkill = snapAfterWalk.playerSkills.skillOf(snapAfterWalk.player.id, SkillType.COMBAT),
        )
        assertEquals(75, remainingStamina)

        val snapAfterArena = backend.loadSnapshot("sandbox-arena-e2e@kinhearth.dev", "Kael")
        assertEquals(75, snapAfterArena.player.campfireStamina)
        assertTrue((snapAfterArena.personalInventory.quantityOf(ArenaRewardItem.HunterRenown.id)) > 0L)

        // Insufficient stamina rejects skirmish cleanly
        assertFailsWith<IllegalArgumentException> {
            com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator.spendForSkirmish(
                storedStamina = 10,
                staminaUpdatedAtEpochMillis = snapAfterArena.player.staminaUpdatedAtEpochMillis,
                nowEpochMillis = snapAfterArena.player.staminaUpdatedAtEpochMillis,
                cost = 25,
            )
        }
    }
}
