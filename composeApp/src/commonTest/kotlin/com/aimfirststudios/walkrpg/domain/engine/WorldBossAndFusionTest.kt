package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.kinhearth.domain.catalog.EquipmentItem
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetFusionValidation
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.WorldBossCatalog
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WorldBossAndFusionTest {

    private fun basePlayer() = Player(
        id = "player-1",
        userId = "user-1",
        displayName = "Rowan",
        level = 1,
        xp = 0L,
        lastStepSyncEpochMillis = 1_000L,
    )

    private fun sanctuaryPet(
        id: String,
        species: String,
        stage: PetStage = PetStage.ADULT,
        role: PetCustodyRole = PetCustodyRole.SANCTUARY,
        custodianPlayerId: String? = null,
    ) = TribePetWithCustody(
        pet = Pet(
            id = id,
            originTribeId = "tribe-1",
            name = "$species-$id",
            species = species,
            stage = stage,
            level = if (stage == PetStage.ADULT) 20 else 1,
            bondXp = if (stage == PetStage.ADULT) PetProgression.totalBondXpForLevel(20) else 0L,
            hatchStepsRemaining = if (stage == PetStage.EGG) 2_000 else 0,
        ),
        custody = PetCustody(
            petId = id,
            tribeId = "tribe-1",
            custodianPlayerId = custodianPlayerId,
            role = role,
        ),
    )

    @Test
    fun weeklyBossWindowSpansSevenDaysAndRotatesDeterministically() {
        val sampleMillis = 1_760_000_000_000L
        val (weekStart, weekEnd) = WorldBossCatalog.currentWeekWindow(sampleMillis)
        assertEquals(WorldBossCatalog.WEEK_DURATION_MILLIS, weekEnd - weekStart)
        assertTrue(sampleMillis in weekStart until weekEnd)

        val baseWeekIndex = WorldBossCatalog.weekIndexFor(weekStart)
        val seenKeys = (0L until 5L).map { offset ->
            WorldBossCatalog.templateForWeek(baseWeekIndex + offset).bossKey
        }.toSet()
        assertEquals(WorldBossCatalog.allBosses.size, seenKeys.size)
        assertEquals(
            WorldBossCatalog.templateForWeek(baseWeekIndex).bossKey,
            WorldBossCatalog.templateForWeek(baseWeekIndex + 5L).bossKey,
        )
    }

    @Test
    fun worldBossTierAndHpScaleWithHighestNonCitadelHexTier() {
        val hexes = listOf(
            ExploredHex("tribe-1", HexCoordinate(0, 0), HexBiome.CITADEL, tier = 99),
            ExploredHex("tribe-1", HexCoordinate(1, 0), HexBiome.WHISPERING_WOODS, tier = 1),
            ExploredHex("tribe-1", HexCoordinate(2, 0), HexBiome.CRYSTAL_CAVERN, tier = 3),
        )
        val highestTier = WorldBossCatalog.highestUnlockedTier(hexes)
        assertEquals(3, highestTier)

        val tier1Hp = WorldBossCatalog.scaledMaxHp(WorldBossCatalog.BlightbarkTreant, tier = 1)
        val tier3Hp = WorldBossCatalog.scaledMaxHp(WorldBossCatalog.BlightbarkTreant, tier = highestTier)
        assertEquals(12_000L, tier1Hp)
        assertTrue(tier3Hp > tier1Hp)
    }

    @Test
    fun stepResolverComputesBossDamageFromStepsCombatPowerAndOverdrive() {
        val resolver = StepResolver(random = Random(42))
        val player = basePlayer()
        val hex = ExploredHex("tribe-1", HexCoordinate(1, 0), HexBiome.WHISPERING_WOODS, tier = 1)

        val zeroSteps = resolver.resolve(stepDelta = 0L, hex = hex, player = player)
        assertEquals(0L, zeroSteps.worldBossDamage)

        val unarmed = resolver.resolve(stepDelta = 1_000L, hex = hex, player = player)
        val armed = resolver.resolve(
            stepDelta = 1_000L,
            hex = hex,
            player = player,
            loadout = PlayerLoadout(
                mapOf(
                    EquipmentItem.SunfireBlade.slot to EquippedItem(
                        playerId = player.id,
                        slot = EquipmentItem.SunfireBlade.slot,
                        itemKey = EquipmentItem.SunfireBlade.id,
                    )
                )
            ),
        )
        val overdrive = resolver.resolve(
            stepDelta = 1_000L,
            hex = hex,
            player = player.copy(overdriveStepsRemaining = 1_000),
            loadout = PlayerLoadout(
                mapOf(
                    EquipmentItem.SunfireBlade.slot to EquippedItem(
                        playerId = player.id,
                        slot = EquipmentItem.SunfireBlade.slot,
                        itemKey = EquipmentItem.SunfireBlade.id,
                    )
                )
            ),
        )

        assertTrue(unarmed.worldBossDamage > 1_000L)
        assertTrue(armed.worldBossDamage > unarmed.worldBossDamage)
        assertTrue(overdrive.worldBossDamage > armed.worldBossDamage)
    }

    @Test
    fun petFusionCatalogMapsOrderedPairsAndMythicCrownRecipes() {
        val cinderStag = PetFusionCatalog.resolveRecipe(PetElement.EMBER, PetElement.TERRA)
        val magmaDrake = PetFusionCatalog.resolveRecipe(PetElement.TERRA, PetElement.EMBER)
        assertEquals(PetSpeciesCatalog.CinderStag, cinderStag?.resultSpecies)
        assertEquals(PetSpeciesCatalog.MagmaDrake, magmaDrake?.resultSpecies)

        val permafrost = PetFusionCatalog.resolveRecipe(PetElement.FROST, PetElement.TERRA)
        assertEquals(PetSpeciesCatalog.PermafrostStag, permafrost?.resultSpecies)

        val sameEmber = PetFusionCatalog.resolveRecipe(PetElement.EMBER, PetElement.EMBER)
        assertEquals(null, sameEmber)

        assertEquals(25, PetFusionCatalog.allRecipes.size)
        PetFusionCatalog.allRecipes.forEach { recipe ->
            assertTrue(recipe.resultSpecies.isHybrid)
            assertTrue(recipe.resultSpecies.elements.size >= 2)
        }
    }

    @Test
    fun validateFusionRequiresTwoDistinctSanctuaryAdults() {
        val emberAdult = sanctuaryPet("p1", "ember_newt", PetStage.ADULT)
        val brambleAdult = sanctuaryPet("p2", "bramble_pup", PetStage.ADULT)
        val teen = sanctuaryPet("p3", "zephyr_lynx", PetStage.TEEN)
        val equipped = sanctuaryPet("p4", "rime_fox", PetStage.ADULT, PetCustodyRole.ACTIVE_PARTNER, "player-1")
        val onExp = sanctuaryPet("p5", "wisp_owl", PetStage.ADULT, PetCustodyRole.EXPEDITION, null)

        val valid = PetFusionCatalog.validateFusion(emberAdult, brambleAdult)
        val validResult = assertIs<PetFusionValidation.Valid>(valid)
        assertEquals(PetSpeciesCatalog.CinderStag, validResult.recipe.resultSpecies)

        assertIs<PetFusionValidation.Invalid>(PetFusionCatalog.validateFusion(emberAdult, emberAdult))
        assertIs<PetFusionValidation.Invalid>(PetFusionCatalog.validateFusion(emberAdult, teen))
        assertIs<PetFusionValidation.Invalid>(PetFusionCatalog.validateFusion(emberAdult, equipped))
        assertIs<PetFusionValidation.Invalid>(PetFusionCatalog.validateFusion(emberAdult, onExp))
    }

    @Test
    fun hybridPetMatchesBothElementalBiomesAndHatchesInThreeThousandFiveHundredSteps() {
        val magmaEgg = Pet(
            id = "hybrid-1",
            originTribeId = "tribe-1",
            name = "Magma Drake Egg",
            species = PetSpeciesCatalog.MagmaDrake.speciesKey,
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = PetProgression.RARE_EGG_HATCH_STEPS,
        )
        assertEquals(3_500, PetProgression.eggHatchTargetSteps(magmaEgg))
        assertTrue(ExpeditionResolver.isElementMatched(magmaEgg, HexBiome.EMBER_CALDERA))
        assertTrue(ExpeditionResolver.isElementMatched(magmaEgg, HexBiome.MOSSY_QUARRY))
        assertFalse(ExpeditionResolver.isElementMatched(magmaEgg, HexBiome.FROSTPEAK_RIDGE))

        val halfWalk = PetProgression.applyWalkSteps(magmaEgg, stepDelta = 1_750L)
        assertFalse(halfWalk.didHatch)
        assertEquals(1_750, halfWalk.updatedPet.hatchStepsRemaining)

        val fullWalk = PetProgression.applyWalkSteps(halfWalk.updatedPet, stepDelta = 1_750L)
        assertTrue(fullWalk.didHatch)
        assertEquals(PetStage.ADOLESCENT, fullWalk.updatedPet.stage)
        assertEquals(PetSpeciesCatalog.MagmaDrake.defaultHatchedName, fullWalk.updatedPet.name)
    }
}
