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
        stage: PetStage = PetStage.HATCHLING,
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
        val mossPet = hatchedPet("Mosskit")
        val flamePet = hatchedPet("Emberpup")
        val stonePet = hatchedPet("Craglet")
        val frostPet = hatchedPet("Frostling")
        val astralPet = hatchedPet("Starwisp")

        assertEquals(PetElement.MOSS, mossPet.element)
        assertEquals(PetElement.FLAME, flamePet.element)
        assertEquals(PetElement.STONE, stonePet.element)
        assertEquals(PetElement.FROST, frostPet.element)
        assertEquals(PetElement.ASTRAL, astralPet.element)

        assertTrue(ExpeditionResolver.isElementMatched(mossPet.element, HexBiome.WHISPERING_WOODS))
        assertTrue(ExpeditionResolver.isElementMatched(stonePet.element, HexBiome.MOSSY_QUARRY))
        assertTrue(ExpeditionResolver.isElementMatched(flamePet.element, HexBiome.MISTY_BOG))
        assertTrue(ExpeditionResolver.isElementMatched(astralPet.element, HexBiome.CRYSTAL_CAVERN))
        assertTrue(ExpeditionResolver.isElementMatched(frostPet.element, HexBiome.FROSTPEAK_RIDGE))
        assertFalse(ExpeditionResolver.isElementMatched(flamePet.element, HexBiome.WHISPERING_WOODS))

        val woodsHex = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate(2, 0),
            biome = HexBiome.WHISPERING_WOODS,
            tier = 2,
        )

        val matchedReward = ExpeditionResolver.resolveReward(
            pet = mossPet,
            targetHex = woodsHex,
            durationHours = 4,
            sanctuaryLevel = 1,
            random = Random(123),
        )
        val mismatchedReward = ExpeditionResolver.resolveReward(
            pet = flamePet,
            targetHex = woodsHex,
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
        val pet = hatchedPet("Craglet", stage = PetStage.JUVENILE, bondXp = 1_100L)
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
