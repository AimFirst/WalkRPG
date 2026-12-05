package com.kinhearth.domain

import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator
import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.kinhearth.domain.catalog.ArenaCatalog
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.CollectionLogCatalog
import com.kinhearth.domain.catalog.CraftRecipe
import com.kinhearth.domain.catalog.ElementalRuneItem
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.PetCatalog
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetFusionValidation
import com.kinhearth.domain.catalog.PetPrimaryStat
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTraitCatalog
import com.kinhearth.domain.catalog.ProgressionMaterialItem
import com.kinhearth.domain.catalog.ProgressionTierCatalog
import com.kinhearth.domain.catalog.RecipeCatalog
import com.kinhearth.domain.catalog.SkillCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.stats.HeroStatCalculator
import com.kinhearth.ui.sprites.SpriteRegistry
import kotlinx.coroutines.test.runTest
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class Tier5PetMatrixCodexAndSkillsTest {

    private fun testPlayer(level: Int = 12): Player = Player(
        id = "hero-t5",
        userId = "user-t5",
        displayName = "Astral Warden",
        level = level,
        xp = 5_000L,
        campfireStamina = 100,
        lastStepSyncEpochMillis = 0L,
    )

    @Test
    fun tiersFourAndFiveExtendProgressionBiomesGearRunesAndBounties() {
        assertEquals(5, ProgressionTierCatalog.all.size)
        val t4 = ProgressionTierCatalog.forTier(4)
        val t5 = ProgressionTierCatalog.forTier(5)
        assertEquals("Ember Caldera", t4.title)
        assertEquals("Astral Sanctum", t5.title)
        assertTrue(HexBiome.EMBER_CALDERA in t4.hexBiomes)
        assertTrue(HexBiome.ASTRAL_SANCTUM in t5.hexBiomes)
        assertEquals(ProgressionMaterialItem.Tier4Essence.id, t4.essenceItemId)
        assertEquals(ProgressionMaterialItem.Tier5Essence.id, t5.essenceItemId)
        assertEquals(ArenaRewardItem.Tier4MonsterTrophy.id, t4.monsterTrophyItemId)
        assertEquals(ArenaRewardItem.Tier5MonsterTrophy.id, t5.monsterTrophyItemId)

        assertEquals(5, ArenaCatalog.bountyContracts.size)
        assertTrue(ArenaCatalog.bountyContracts.any { it.tier == 4 })
        assertTrue(ArenaCatalog.bountyContracts.any { it.tier == 5 })
        assertTrue(ArenaCatalog.apexWardens.any { it.tier == 4 })
        assertTrue(ArenaCatalog.apexWardens.any { it.tier == 5 })

        val blacksmithT5 = EquipmentCatalog.all.filter { it.tier == 5 }
        assertEquals(4, blacksmithT5.size)
        assertTrue(RecipeCatalog.all.any { it is CraftRecipe.TreatRecipe && it.requiredBuildingLevel == 5 })
        assertEquals(5, RecipeCatalog.all.count { it is CraftRecipe.RuneRecipe })

        val masteredHexes = (1..5).map { tier ->
            ExploredHex(
                tribeId = "t-1",
                coordinate = HexCoordinate(tier, 0),
                biome = ProgressionTierCatalog.forTier(tier).hexBiomes.first(),
                tier = tier,
                stepsInvested = 500_000L,
            )
        }
        val masteryBonuses = ProgressionTierCatalog.aggregateMasteryPerks(masteredHexes)
        assertEquals(0.22, masteryBonuses.mightBonusPct, 0.0001)
        assertEquals(42, masteryBonuses.maxStaminaFlatBonus)
        assertTrue(masteryBonuses.strideReductionPct > 0.10)
    }

    @Test
    fun runeSocketsApplyTierCapacitiesAndAddStatsToCalculator() {
        assertEquals(0, EquipmentItem.FlintDagger.runeSocketCount)
        assertEquals(0, EquipmentItem.SunfireBlade.runeSocketCount)
        assertEquals(1, EquipmentItem.StarfrostBlade.runeSocketCount)
        assertEquals(1, EquipmentItem.CalderaGreatsword.runeSocketCount)
        assertEquals(2, EquipmentItem.AstralSovereignBlade.runeSocketCount)

        val player = testPlayer()
        val defaultSkills = PlayerSkillsMap.defaultFor(player.id)
        val defaultBuildings = TribeBuildingsMap.defaultFor("t-1")
        val bareLoadout = PlayerLoadout(
            mapOf(
                EquipmentSlot.WEAPON to EquippedItem(
                    playerId = player.id,
                    slot = EquipmentSlot.WEAPON,
                    itemKey = EquipmentItem.AstralSovereignBlade.id,
                )
            )
        )
        val socketedLoadout = bareLoadout
            .withSocketedRune(EquipmentSlot.WEAPON, 0, ElementalRuneItem.EmberfuryRune.id)
            .withSocketedRune(EquipmentSlot.WEAPON, 1, ElementalRuneItem.AstralSovereignRune.id)

        assertEquals(2, socketedLoadout.socketedRunesIn(EquipmentSlot.WEAPON).size)

        val bareStats = HeroStatCalculator.compute(
            player = player,
            skills = defaultSkills,
            loadout = bareLoadout,
            tribeBuildings = defaultBuildings,
        )
        val runeStats = HeroStatCalculator.compute(
            player = player,
            skills = defaultSkills,
            loadout = socketedLoadout,
            tribeBuildings = defaultBuildings,
        )
        assertTrue(runeStats.might.totalValue > bareStats.might.totalValue)
        assertTrue(runeStats.effectiveStats.critRareDropChance > bareStats.effectiveStats.critRareDropChance)
    }

    @Test
    fun fullSixtyEntryPetMatrixCoversOrderedDualFusionMythicsAndAscension() = runTest {
        assertEquals(5, PetElement.entries.size)
        assertEquals(30, PetCatalog.allSpecies.size)
        assertEquals(5, PetCatalog.baseSpecies.size)
        assertEquals(25, PetCatalog.hybridSpecies.size)
        assertEquals(60, PetCatalog.TOTAL_CODEX_ENTRIES)
        assertEquals(20, PetFusionCatalog.rareRecipes.size)
        assertEquals(5, PetFusionCatalog.mythicRecipes.size)
        assertEquals(25, PetFusionCatalog.allRecipes.size)

        // Verify all 20 ordered dual combinations (A+B != B+A) produce unique species
        val dualResults = mutableSetOf<String>()
        for (a in PetElement.entries) {
            for (b in PetElement.entries) {
                if (a != b) {
                    val recipeAB = assertNotNull(PetFusionCatalog.resolveRecipe(a, b))
                    val recipeBA = assertNotNull(PetFusionCatalog.resolveRecipe(b, a))
                    assertNotEquals(
                        recipeAB.resultSpecies.speciesKey,
                        recipeBA.resultSpecies.speciesKey,
                        "Expected ordered dual fusion $a+$b != $b+$a",
                    )
                    dualResults += recipeAB.resultSpecies.speciesKey
                }
            }
        }
        assertEquals(20, dualResults.size)

        // Verify Tri-Element Apex Mythics resolve via dual-element Adult parents
        val drake = Pet("m-1", "t-1", "Drake", PetSpeciesCatalog.MagmaDrake.speciesKey, PetStage.ADULT, 45_000L, 0, 22, PetRarity.MYTHIC)
        val treant = Pet("m-2", "t-1", "Treant", PetSpeciesCatalog.ElderwoodTreant.speciesKey, PetStage.ADULT, 45_000L, 0, 22, PetRarity.MYTHIC)
        val mythicValidation = assertIs<PetFusionValidation.Valid>(
            PetFusionCatalog.validateFusion(
                TribePetWithCustody(drake, PetCustody(drake.id, "t-1", null, PetCustodyRole.SANCTUARY)),
                TribePetWithCustody(treant, PetCustody(treant.id, "t-1", null, PetCustodyRole.SANCTUARY)),
            )
        )
        assertEquals(PetSpeciesCatalog.SovereignChimera, mythicValidation.recipe.resultSpecies)
        assertEquals(3, PetSpeciesCatalog.SovereignChimera.elements.size)

        // Verify Ascension requirements, +50% primary stat, 4th trait, & SpriteRegistry registration
        val preMaxPet = drake.copy(level = 49, bondXp = PetProgression.totalBondXpForLevel(49))
        assertFalse(PetProgression.canAscend(preMaxPet))
        val maxBondPet = drake.copy(
            level = 50,
            bondXp = PetProgression.totalBondXpForLevel(50),
            traits = listOf("solar_mantle", "forage_instinct"),
        )
        assertTrue(PetProgression.canAscend(maxBondPet))
        val ascended = PetProgression.ascend(maxBondPet)
        assertTrue(ascended.isAscended)

        val beforeStats = maxBondPet.currentStats
        val afterStats = ascended.currentStats
        when (maxBondPet.speciesInfo.primaryStat) {
            PetPrimaryStat.MIGHT -> assertEquals((beforeStats.might * 1.5).roundToInt(), afterStats.might)
            PetPrimaryStat.FORAGING -> assertEquals((beforeStats.foraging * 1.5).roundToInt(), afterStats.foraging)
            PetPrimaryStat.SPIRIT -> assertEquals((beforeStats.spirit * 1.5).roundToInt(), afterStats.spirit)
        }
        val unlocked = PetTraitCatalog.unlockedTraitsFor(ascended)
        assertEquals(4, unlocked.size)
        assertEquals(ascended.speciesInfo.ascendedTrait, unlocked.last())

        PetCatalog.allSpecies.forEach { species ->
            assertTrue(species.ascendedVariantKey in SpriteRegistry.registeredAscendedKeys)
        }

        // Sandbox end-to-end Ascension persistence updates Codex & Bonding XP
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("ascend@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-ascend@kinhearth.dev", "Ascender")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Astralia")
        val tribeSnap = backend.loadSnapshot("sandbox-ascend@kinhearth.dev", "Ascender")
        val adultStarter = tribeSnap.tribePets.single().pet.copy(
            stage = PetStage.ADULT,
            level = 50,
            bondXp = PetProgression.totalBondXpForLevel(50),
            hatchStepsRemaining = 0,
        )
        backend.updateIncubatorPets(listOf(adultStarter))
        val cost = PetProgression.ascensionCost(adultStarter.speciesInfo)
        backend.grantPersonalRewards(
            playerId = tribeSnap.player.id,
            tribeId = tribe.id,
            rewardItems = cost,
            currentPersonalInventory = tribeSnap.personalInventory,
            scoutingPoints = 0L,
            currentTribeInventory = tribeSnap.tribeInventory,
        )
        val essenceEntry = cost.entries.first { it.key != ArenaRewardItem.StarlightShard.id }
        val bondingBefore = tribeSnap.playerSkills.skillOf(tribeSnap.player.id, SkillType.BONDING)
        val updatedBonding = bondingBefore.copy(xp = bondingBefore.xp + 250L, level = SkillCatalog.levelForTotalXp(bondingBefore.xp + 250L))
        backend.ascendTribePet(
            playerId = initSnap.player.id,
            tribeId = tribe.id,
            petId = adultStarter.id,
            essenceKey = essenceEntry.key,
            essenceCost = essenceEntry.value.toInt(),
            shardCost = (cost[ArenaRewardItem.StarlightShard.id] ?: 0L).toInt(),
            updatedPet = PetProgression.ascend(adultStarter),
            updatedBondingSkill = updatedBonding,
        )
        val afterSnap = backend.loadSnapshot("sandbox-ascend@kinhearth.dev", "Ascender")
        assertTrue(afterSnap.tribePets.single { it.pet.id == adultStarter.id }.pet.isAscended)
        assertTrue(afterSnap.fusionCodex.any { it.ascendedDiscovered })
    }

    @Test
    fun collectionLogAndFourHeroSkillMasteriesFeedHeroStats() {
        assertEquals(4, SkillType.entries.size)
        assertEquals(SkillType.FORAGING, SkillType.fromDbKey("woodcutting"))
        assertEquals(SkillType.SLAYING, SkillType.fromDbKey("combat"))
        assertEquals(SkillType.FORGING, SkillType.fromDbKey("crafting"))
        assertEquals(SkillType.BONDING, SkillType.fromDbKey("beast_taming"))

        assertEquals(0, SkillCatalog.masteryTier(4))
        assertEquals(1, SkillCatalog.masteryTier(5))
        assertEquals(0.0, SkillCatalog.foragingRareDropBonusPct(4), 0.0001)
        assertEquals(0.02, SkillCatalog.foragingRareDropBonusPct(5), 0.0001)
        assertEquals(5, SkillCatalog.slayingMaxHpMasteryBonus(5))
        assertEquals(2, SkillCatalog.forgingSpiritMasteryBonus(5))

        val hexes = (1..4).map { tier ->
            ExploredHex(
                tribeId = "t-1",
                coordinate = HexCoordinate(tier, 0),
                biome = ProgressionTierCatalog.forTier(tier).hexBiomes.first(),
                tier = tier,
                stepsInvested = 500_000L,
            )
        }
        val armoryInventory = InventoryMap(
            EquipmentCatalog.all.filter { it.tier in 1..2 }.associate { it.id to 1L }
        )
        val codexEntries = PetSpeciesCatalog.allSpecies.take(10).mapIndexed { idx, species ->
            TribeFusionCodexEntry(
                tribeId = "t-1",
                resultSpecies = species.speciesKey,
                parentASpecies = species.speciesKey,
                parentBSpecies = species.speciesKey,
                discoveredByPlayerId = null,
                ascendedDiscovered = idx < 5,
            )
        }
        val snapshot = CollectionLogCatalog.evaluate(
            exploredHexes = hexes,
            personalInventory = armoryInventory,
            fusionCodex = codexEntries,
        )
        assertEquals(4, snapshot.hexMastery.completedCount)
        assertEquals(2, snapshot.armorySets.completedCount)
        assertEquals(10, snapshot.standardPets.completedCount)
        assertEquals(5, snapshot.ascendedPets.completedCount)
        assertTrue(snapshot.totalBonuses.mightBonusPct > 0.0)
        assertTrue(snapshot.totalBonuses.resourceYieldBonusPct > 0.0)
        assertTrue(snapshot.totalBonuses.maxStaminaFlatBonus > 0)

        val player = testPlayer()
        val emptyLoadout = PlayerLoadout.empty()
        val defaultBuildings = TribeBuildingsMap.defaultFor("t-1")
        val lv4Skills = PlayerSkillsMap(
            SkillType.entries.associateWith { PlayerSkill(player.id, it, level = 4, xp = 600L) }
        )
        val lv5Skills = PlayerSkillsMap(
            SkillType.entries.associateWith { PlayerSkill(player.id, it, level = 5, xp = 1_000L) }
        )
        val baseHero = HeroStatCalculator.compute(
            player = player,
            skills = lv4Skills,
            loadout = emptyLoadout,
            tribeBuildings = defaultBuildings,
        )
        val boostedHero = HeroStatCalculator.compute(
            player = player,
            skills = lv5Skills,
            loadout = emptyLoadout,
            tribeBuildings = defaultBuildings,
            collectionBonuses = snapshot.totalBonuses,
        )
        assertTrue(boostedHero.might.totalValue > baseHero.might.totalValue)
        assertTrue(boostedHero.spirit.totalValue > baseHero.spirit.totalValue)
        assertTrue(boostedHero.might.modifiers.any { it.sourceName.contains("Codex:") })
        assertTrue(boostedHero.spirit.modifiers.any { it.sourceName.contains("Forging Mastery Tier 1") })
        assertEquals(
            baseHero.maxCampfireStamina.totalValue + snapshot.totalBonuses.maxStaminaFlatBonus,
            boostedHero.maxCampfireStamina.totalValue,
        )

        val playerStats = PlayerStatsCalculator.compute(
            player = player,
            skills = lv5Skills,
            loadout = emptyLoadout,
            tribeBuildings = defaultBuildings,
            collectionBonuses = snapshot.totalBonuses,
        )
        assertTrue(playerStats.woodYieldMultiplier > 1.0)
        val staminaSnap = StaminaCalculator.computeCurrentStamina(
            storedStamina = player.campfireStamina,
            staminaUpdatedAtEpochMillis = 0L,
            nowEpochMillis = 0L,
            bonusMaxStamina = snapshot.totalBonuses.maxStaminaFlatBonus,
        )
        assertEquals(
            StaminaCalculator.BASE_MAX_STAMINA + snapshot.totalBonuses.maxStaminaFlatBonus,
            staminaSnap.maxStamina,
        )
    }
}
