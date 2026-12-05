package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExpeditionResolverTest {

    private fun hatchedPet(
        species: String,
        stage: PetStage = PetStage.ADOLESCENT,
        bondXp: Long = 0L,
    ) = Pet(
        id = "pet-$species",
        originTribeId = "tribe-1",
        name = PetSpeciesCatalog.infoFor(species).defaultHatchedName,
        species = species,
        stage = stage,
        bondXp = bondXp,
        hatchStepsRemaining = 0,
    )

    @Test
    fun elementalAffinitiesMatchExpectedBiomesAndGrantThirtyPercentBonusLoot() {
        val terraPet = hatchedPet("bramble_pup")
        val emberPet = hatchedPet("ember_newt")
        val galePet = hatchedPet("zephyr_lynx")
        val frostPet = hatchedPet("rime_fox")
        val astralPet = hatchedPet("wisp_owl")

        assertEquals(PetElement.TERRA, terraPet.element)
        assertEquals(PetElement.EMBER, emberPet.element)
        assertEquals(PetElement.GALE, galePet.element)
        assertEquals(PetElement.FROST, frostPet.element)
        assertEquals(PetElement.ASTRAL, astralPet.element)

        assertTrue(ExpeditionResolver.isElementMatched(terraPet.element, HexBiome.WHISPERING_WOODS))
        assertTrue(ExpeditionResolver.isElementMatched(terraPet.element, HexBiome.MOSSY_QUARRY))
        assertTrue(ExpeditionResolver.isElementMatched(galePet.element, HexBiome.MISTY_BOG))
        assertTrue(ExpeditionResolver.isElementMatched(astralPet.element, HexBiome.CRYSTAL_CAVERN))
        assertTrue(ExpeditionResolver.isElementMatched(frostPet.element, HexBiome.FROSTPEAK_RIDGE))
        assertTrue(ExpeditionResolver.isElementMatched(emberPet.element, HexBiome.EMBER_CALDERA))
        assertTrue(ExpeditionResolver.isElementMatched(astralPet.element, HexBiome.ASTRAL_SANCTUM))
        assertFalse(ExpeditionResolver.isElementMatched(emberPet.element, HexBiome.WHISPERING_WOODS))

        val woodsHex = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate(2, 0),
            biome = HexBiome.WHISPERING_WOODS,
            tier = 2,
        )
        val quarryHex = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate(0, 2),
            biome = HexBiome.FROSTPEAK_RIDGE,
            tier = 2,
        )

        val matchedReward = ExpeditionResolver.resolveReward(
            pet = terraPet,
            targetHex = woodsHex,
            durationHours = 4,
            sanctuaryLevel = 1,
            random = Random(123),
        )
        val mismatchedReward = ExpeditionResolver.resolveReward(
            pet = terraPet,
            targetHex = quarryHex,
            durationHours = 4,
            sanctuaryLevel = 1,
            random = Random(123),
        )

        assertTrue(matchedReward.elementMatched)
        assertFalse(mismatchedReward.elementMatched)
        assertTrue(matchedReward.totalLootCount > mismatchedReward.totalLootCount)
        assertTrue(matchedReward.bondXpGained > mismatchedReward.bondXpGained)
        val ratio = matchedReward.totalLootCount.toDouble() / mismatchedReward.totalLootCount.toDouble()
        assertTrue(ratio >= 1.29 && ratio <= 1.35, "Expected ~1.30x loot ratio, got $ratio")
    }

    @Test
    fun longerDurationAndHigherTierYieldMoreRewards() {
        val pet = hatchedPet("zephyr_lynx", stage = PetStage.TEEN, bondXp = 1_800L)
        val tierOneQuarry = ExploredHex("t1", HexCoordinate(0, 1), HexBiome.MOSSY_QUARRY, tier = 1)
        val tierThreeQuarry = ExploredHex("t1", HexCoordinate(2, 1), HexBiome.MOSSY_QUARRY, tier = 3)

        val twoHr = ExpeditionResolver.resolveReward(pet, tierOneQuarry, durationHours = 2, random = Random(5))
        val fourHr = ExpeditionResolver.resolveReward(pet, tierOneQuarry, durationHours = 4, random = Random(5))
        val tierThree = ExpeditionResolver.resolveReward(pet, tierThreeQuarry, durationHours = 4, random = Random(5))

        assertTrue(fourHr.totalLootCount > twoHr.totalLootCount)
        assertTrue(fourHr.bondXpGained > twoHr.bondXpGained)
        assertTrue(tierThree.totalLootCount > fourHr.totalLootCount)
        assertTrue(tierThree.beastTamingXpGained > fourHr.beastTamingXpGained)
    }

    @Test
    fun rejectsEggsAndCitadelHexes() {
        val egg = Pet(
            id = "egg-1",
            originTribeId = "t1",
            name = "Mystery Egg",
            species = "Mosskit",
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = 1500,
        )
        val woods = ExploredHex("t1", HexCoordinate(1, 0), HexBiome.WHISPERING_WOODS, tier = 1)
        val citadel = ExploredHex("t1", HexCoordinate(0, 0), HexBiome.CITADEL, tier = 1)

        assertFailsWith<IllegalArgumentException> {
            ExpeditionResolver.resolveReward(egg, woods, durationHours = 2)
        }
        assertFailsWith<IllegalArgumentException> {
            ExpeditionResolver.resolveReward(hatchedPet("Mosskit"), citadel, durationHours = 2)
        }
    }
}
