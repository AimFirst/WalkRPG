package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.ExpeditionDuration
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.kinhearth.domain.catalog.PetElement
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetFusionValidation
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTraitCatalog
import com.kinhearth.domain.catalog.PetTreatItem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class PetExpansionAndCodexTest {

    private fun basePlayer() = Player(
        id = "player-1",
        userId = "user-1",
        displayName = "Rowan",
        level = 5,
        xp = 1_000L,
        lastStepSyncEpochMillis = 1_000L,
    )

    private fun adultSanctuaryPet(
        id: String,
        speciesKey: String,
        traits: List<String> = listOf(PetTraitCatalog.KeenEyed.key, PetTraitCatalog.Brawler.key),
    ): TribePetWithCustody = TribePetWithCustody(
        pet = Pet(
            id = id,
            originTribeId = "tribe-1",
            name = PetSpeciesCatalog.infoFor(speciesKey).defaultHatchedName,
            species = speciesKey,
            stage = PetStage.ADULT,
            bondXp = PetProgression.totalBondXpForLevel(20),
            hatchStepsRemaining = 0,
            level = 20,
            rarity = PetSpeciesCatalog.infoFor(speciesKey).rarity,
            traits = traits,
        ),
        custody = PetCustody(
            petId = id,
            tribeId = "tribe-1",
            custodianPlayerId = null,
            role = PetCustodyRole.SANCTUARY,
        ),
    )

    @Test
    fun catalogDefinesFourteenSpeciesWithRarityScaledStatsAndFavoriteTreats() {
        assertEquals(5, PetSpeciesCatalog.commonSpecies.size)
        assertEquals(7, PetSpeciesCatalog.rareSpecies.size)
        assertEquals(2, PetSpeciesCatalog.mythicSpecies.size)
        assertEquals(14, PetSpeciesCatalog.allSpecies.size)

        PetSpeciesCatalog.allSpecies.forEach { species ->
            assertEquals(species.rarity.totalStatGrowthPerLevel, species.statGrowthPerLevel.total)
            val lv1 = species.statsAtLevel(1)
            val lv20 = species.statsAtLevel(20)
            assertEquals(
                lv1.total + 19 * species.rarity.totalStatGrowthPerLevel,
                lv20.total,
                "Expected Lv.20 total stats to scale linearly for ${species.displayName}",
            )
            assertNotNull(species.favoriteTreat)
            assertTrue(species.signatureTrait.isSignature)
        }
    }

    @Test
    fun growthStagesUnlockTraitSlotsAndFavoriteTreatGrantsDoubleBondXp() {
        val egg = Pet(
            id = "pet-ember",
            originTribeId = "tribe-1",
            name = "Mystery Egg",
            species = PetSpeciesCatalog.EmberNewt.speciesKey,
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = 2_000,
            level = 1,
            rarity = PetRarity.COMMON,
            traits = listOf(PetTraitCatalog.Brawler.key, PetTraitCatalog.KeenEyed.key),
        )
        assertTrue(egg.unlockedTraits.isEmpty())

        val hatched = PetProgression.applyWalkSteps(egg, stepDelta = 2_000L).updatedPet
        assertEquals(PetStage.ADOLESCENT, hatched.stage)
        assertEquals(1, hatched.level)
        assertEquals(1, hatched.unlockedTraits.size)
        assertEquals(PetTraitCatalog.Brawler, hatched.unlockedTraits[0])

        // Feed non-favorite treat (SunberryTart: 600 base Bond XP)
        val nonFavFeed = PetProgression.feedTreat(hatched, PetTreatItem.SunberryTart)
        assertFalse(nonFavFeed.isFavoriteTreat)
        assertEquals(600L, nonFavFeed.bondXpGained)

        // Feed favorite treat (EmberSpiceBiscuit: 650 * 2 = 1300 Bond XP)
        val favFeed = PetProgression.feedTreat(nonFavFeed.updatedPet, PetTreatItem.EmberSpiceBiscuit)
        assertTrue(favFeed.isFavoriteTreat)
        assertEquals(1_300L, favFeed.bondXpGained)

        // Raise to Lv. 10 (Teen -> 2 trait slots) and Lv. 20 (Adult -> 3 trait slots incl. signature)
        val teenSteps = PetProgression.totalBondXpForLevel(10) - hatched.bondXp
        val teen = PetProgression.applyWalkSteps(hatched, stepDelta = teenSteps).updatedPet
        assertEquals(PetStage.TEEN, teen.stage)
        assertEquals(10, teen.level)
        assertEquals(2, teen.unlockedTraits.size)

        val adultSteps = PetProgression.totalBondXpForLevel(20) - teen.bondXp
        val adult = PetProgression.applyWalkSteps(teen, stepDelta = adultSteps).updatedPet
        assertEquals(PetStage.ADULT, adult.stage)
        assertEquals(20, adult.level)
        assertEquals(3, adult.unlockedTraits.size)
        assertEquals(PetSpeciesCatalog.EmberNewt.signatureTrait, adult.unlockedTraits.last())
    }

    @Test
    fun fusionCatalogResolvesAllSevenRareAndTwoMythicPairsAndInheritsTraits() {
        val expectedRarePairs = listOf(
            Triple("ember_newt", "pebble_tortoise", PetSpeciesCatalog.MagmaDrake),
            Triple("ember_newt", "bramble_pup", PetSpeciesCatalog.CinderStag),
            Triple("ember_newt", "rime_fox", PetSpeciesCatalog.SteamOtter),
            Triple("ember_newt", "wisp_owl", PetSpeciesCatalog.StarfirePhoenix),
            Triple("rime_fox", "pebble_tortoise", PetSpeciesCatalog.GlacierBear),
            Triple("bramble_pup", "pebble_tortoise", PetSpeciesCatalog.ElderwoodTreant),
            Triple("bramble_pup", "wisp_owl", PetSpeciesCatalog.MoonlightMoth),
        )
        expectedRarePairs.forEach { (a, b, expected) ->
            val parentA = adultSanctuaryPet("a-$a", a, listOf(PetTraitCatalog.Lucky.key, PetTraitCatalog.Brawler.key))
            val parentB = adultSanctuaryPet("b-$b", b, listOf(PetTraitCatalog.Prospector.key, PetTraitCatalog.SwiftFooted.key))
            val valid = assertIs<PetFusionValidation.Valid>(PetFusionCatalog.validateFusion(parentA, parentB))
            assertEquals(expected, valid.recipe.resultSpecies)

            val inherited = PetFusionCatalog.inheritTraits(parentA.pet, parentB.pet)
            assertEquals(listOf(PetTraitCatalog.Lucky.key, PetTraitCatalog.Prospector.key), inherited)
        }

        // 2 Mythic Crown Hybrids
        val prismValidation = assertIs<PetFusionValidation.Valid>(
            PetFusionCatalog.validateFusion(
                adultSanctuaryPet("rare-1", PetSpeciesCatalog.SteamOtter.speciesKey),
                adultSanctuaryPet("rare-2", PetSpeciesCatalog.MoonlightMoth.speciesKey),
            )
        )
        assertEquals(PetSpeciesCatalog.PrismLeviathan, prismValidation.recipe.resultSpecies)
        assertEquals(PetRarity.MYTHIC, prismValidation.recipe.resultSpecies.rarity)

        val chimeraValidation = assertIs<PetFusionValidation.Valid>(
            PetFusionCatalog.validateFusion(
                adultSanctuaryPet("rare-3", PetSpeciesCatalog.MagmaDrake.speciesKey),
                adultSanctuaryPet("rare-4", PetSpeciesCatalog.ElderwoodTreant.speciesKey),
            )
        )
        assertEquals(PetSpeciesCatalog.SovereignChimera, chimeraValidation.recipe.resultSpecies)
        assertEquals(PetRarity.MYTHIC, chimeraValidation.recipe.resultSpecies.rarity)

        // Same-element common pair cannot fuse
        val invalidSame = PetFusionCatalog.validateFusion(
            adultSanctuaryPet("f1", PetSpeciesCatalog.EmberNewt.speciesKey),
            adultSanctuaryPet("f2", PetSpeciesCatalog.EmberNewt.speciesKey),
        )
        assertIs<PetFusionValidation.Invalid>(invalidSame)
    }

    @Test
    fun stepResolverAppliesHexElementPreferenceYieldAndBondBonusesAndPetStats() {
        val player = basePlayer()
        val woodsHex = ExploredHex("tribe-1", HexCoordinate(1, 0), HexBiome.WHISPERING_WOODS, tier = 1)
        assertEquals(PetElement.MOSS, woodsHex.biome.preferredElement)

        val mismatchedPet = Pet(
            id = "p-flame",
            originTribeId = "tribe-1",
            name = "Cinder",
            species = PetSpeciesCatalog.EmberNewt.speciesKey,
            stage = PetStage.ADULT,
            bondXp = PetProgression.totalBondXpForLevel(20),
            hatchStepsRemaining = 0,
            level = 20,
            rarity = PetRarity.COMMON,
            traits = listOf(PetTraitCatalog.Brawler.key, PetTraitCatalog.Steadfast.key),
        )
        val singleMatchPet = Pet(
            id = "p-moss",
            originTribeId = "tribe-1",
            name = "Bramble",
            species = PetSpeciesCatalog.BramblePup.speciesKey,
            stage = PetStage.ADULT,
            bondXp = PetProgression.totalBondXpForLevel(20),
            hatchStepsRemaining = 0,
            level = 20,
            rarity = PetRarity.COMMON,
            traits = listOf(PetTraitCatalog.ForagersHeart.key, PetTraitCatalog.Lucky.key),
        )
        val dualMatchHybrid = Pet(
            id = "p-treant",
            originTribeId = "tribe-1",
            name = "Oakheart",
            species = PetSpeciesCatalog.ElderwoodTreant.speciesKey,
            stage = PetStage.ADULT,
            bondXp = PetProgression.totalBondXpForLevel(20),
            hatchStepsRemaining = 0,
            level = 20,
            rarity = PetRarity.RARE,
            traits = listOf(PetTraitCatalog.SwiftFooted.key, PetTraitCatalog.Lucky.key),
        )

        val singleMods = PetActiveModifiers.from(singleMatchPet, woodsHex.biome)
        assertTrue(singleMods.elementMatched)
        assertEquals(0.25, singleMods.elementYieldBonusPct, 0.0001)
        assertEquals(0.20, singleMods.elementBondBonusPct, 0.0001)

        val dualMods = PetActiveModifiers.from(dualMatchHybrid, woodsHex.biome)
        assertTrue(dualMods.elementMatched)
        assertTrue(dualMods.isDualElementMatch)
        assertEquals(0.35, dualMods.elementYieldBonusPct, 0.0001)
        assertEquals(0.20, dualMods.elementBondBonusPct, 0.0001)

        val mismatchResult = StepResolver(Random(17)).resolve(
            stepDelta = 2_000L,
            hex = woodsHex,
            player = player,
            activePartnerPet = mismatchedPet,
        )
        val matchResult = StepResolver(Random(17)).resolve(
            stepDelta = 2_000L,
            hex = woodsHex,
            player = player,
            activePartnerPet = singleMatchPet,
        )
        val dualResult = StepResolver(Random(17)).resolve(
            stepDelta = 2_000L,
            hex = woodsHex,
            player = player,
            activePartnerPet = dualMatchHybrid,
        )

        assertFalse(mismatchResult.partnerElementMatched)
        assertEquals(0, mismatchResult.partnerElementYieldBonusPct)
        assertTrue(matchResult.partnerElementMatched)
        assertEquals(25, matchResult.partnerElementYieldBonusPct)
        assertEquals(20, matchResult.partnerBondBonusPct)
        assertEquals(35, dualResult.partnerElementYieldBonusPct)

        // Bond XP (+20% on match)
        assertEquals(2_400L, matchResult.petUpdate?.bondXpGained)
        assertEquals(2_000L, mismatchResult.petUpdate?.bondXpGained)

        // Foraging + Element Match yield > mismatched yield
        assertTrue(matchResult.resourceDrops.values.sum() > mismatchResult.resourceDrops.values.sum())

        // High Might Brawler Ember Newt deals more World Boss damage than low-Might pet
        assertTrue(mismatchResult.worldBossDamage > matchResult.worldBossDamage)

        // High Spirit + Swift-Footed reduces stepsPerAction (< 50)
        assertTrue(dualResult.stepsPerAction < 50)
        assertNull(PetFusionCatalog.resolveRecipe(PetElement.ASTRAL, PetElement.ASTRAL))
    }

    @Test
    fun expeditionResolverAppliesSpiritDurationReductionAndInMemoryCodexTracksRepeatFusions() = runTest {
        val swiftPet = adultSanctuaryPet(
            id = "p-swift",
            speciesKey = PetSpeciesCatalog.PrismLeviathan.speciesKey,
            traits = listOf(PetTraitCatalog.SwiftFooted.key, PetTraitCatalog.Prospector.key),
        ).pet
        val effectiveMillis = ExpeditionResolver.effectiveDurationMillis(swiftPet, ExpeditionDuration.FOUR_HOURS)
        assertTrue(effectiveMillis < ExpeditionDuration.FOUR_HOURS.durationMillis)

        // Sandbox backend records codex entry once per discovered species
        val backend = InMemorySandboxBackend()
        backend.signUpWithEmail("codex@kinhearth.dev", "secret123")
        val initSnap = backend.loadSnapshot("sandbox-codex@kinhearth.dev", "Codex")
        val tribe = backend.createTribeWithStarterEgg(initSnap.player, "Codexia")

        val emberEgg = backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, PetSpeciesCatalog.EmberNewt.speciesKey, 0L)
        val pebbleEgg = backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, PetSpeciesCatalog.PebbleTortoise.speciesKey, 0L)
        val stepsToAdult = 2_000L + PetProgression.totalBondXpForLevel(20)
        val adultA = PetProgression.applyWalkSteps(emberEgg, stepsToAdult).updatedPet
        val adultB = PetProgression.applyWalkSteps(pebbleEgg, stepsToAdult).updatedPet
        backend.updateIncubatorPets(listOf(adultA, adultB))
        val rareFusionCosts = PetFusionCatalog.fusionCost(PetRarity.RARE)
        backend.grantPersonalRewards(
            playerId = initSnap.player.id,
            tribeId = tribe.id,
            rewardItems = rareFusionCosts.mapValues { (_, qty) -> qty * 2L },
            currentPersonalInventory = initSnap.personalInventory,
            scoutingPoints = 0L,
            currentTribeInventory = initSnap.tribeInventory,
        )

        backend.fuseTribePets(
            tribeId = tribe.id,
            petAId = adultA.id,
            petBId = adultB.id,
            newName = "Mystery Egg",
            resultSpecies = PetSpeciesCatalog.MagmaDrake.speciesKey,
            resultRarity = PetRarity.RARE,
            inheritedTraits = PetFusionCatalog.inheritTraits(adultA, adultB),
        )
        val snapAfterFirst = backend.loadSnapshot("sandbox-codex@kinhearth.dev", "Codex")
        assertEquals(1, snapAfterFirst.fusionCodex.size)
        assertEquals(PetSpeciesCatalog.MagmaDrake.speciesKey, snapAfterFirst.fusionCodex.single().resultSpecies)

        // Second fusion of same species should not duplicate codex row
        val ember2 = backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, PetSpeciesCatalog.EmberNewt.speciesKey, 0L)
        val pebble2 = backend.adoptSanctuaryEgg(initSnap.player.id, tribe.id, PetSpeciesCatalog.PebbleTortoise.speciesKey, 0L)
        val adultA2 = PetProgression.applyWalkSteps(ember2, stepsToAdult).updatedPet
        val adultB2 = PetProgression.applyWalkSteps(pebble2, stepsToAdult).updatedPet
        backend.updateIncubatorPets(listOf(adultA2, adultB2))
        backend.fuseTribePets(
            tribeId = tribe.id,
            petAId = adultA2.id,
            petBId = adultB2.id,
            newName = "Pyroclast II",
            resultSpecies = PetSpeciesCatalog.MagmaDrake.speciesKey,
            resultRarity = PetRarity.RARE,
            inheritedTraits = PetFusionCatalog.inheritTraits(adultA2, adultB2),
        )
        val snapAfterSecond = backend.loadSnapshot("sandbox-codex@kinhearth.dev", "Codex")
        assertEquals(1, snapAfterSecond.fusionCodex.size)
    }
}
