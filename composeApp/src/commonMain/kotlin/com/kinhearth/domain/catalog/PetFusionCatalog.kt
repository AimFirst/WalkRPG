package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody

data class PetFusionRecipe(
    val parentA: PetSpeciesInfo,
    val parentB: PetSpeciesInfo,
    val elementA: PetElement,
    val elementB: PetElement,
    val resultSpecies: PetSpeciesInfo,
    val requiresExactSpeciesPair: Boolean = false,
)

sealed interface PetFusionValidation {
    data class Valid(val recipe: PetFusionRecipe) : PetFusionValidation
    data class Invalid(val reason: String) : PetFusionValidation
}

object PetFusionCatalog {
    // 7 Rare Dual-Element Hybrids
    val rareRecipes: List<PetFusionRecipe> = listOf(
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.EmberNewt,
            parentB = PetSpeciesCatalog.PebbleTortoise,
            elementA = PetElement.FLAME,
            elementB = PetElement.STONE,
            resultSpecies = PetSpeciesCatalog.MagmaDrake,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.EmberNewt,
            parentB = PetSpeciesCatalog.BramblePup,
            elementA = PetElement.FLAME,
            elementB = PetElement.MOSS,
            resultSpecies = PetSpeciesCatalog.CinderStag,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.EmberNewt,
            parentB = PetSpeciesCatalog.RimeFox,
            elementA = PetElement.FLAME,
            elementB = PetElement.FROST,
            resultSpecies = PetSpeciesCatalog.SteamOtter,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.EmberNewt,
            parentB = PetSpeciesCatalog.WispOwl,
            elementA = PetElement.FLAME,
            elementB = PetElement.ASTRAL,
            resultSpecies = PetSpeciesCatalog.StarfirePhoenix,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.RimeFox,
            parentB = PetSpeciesCatalog.PebbleTortoise,
            elementA = PetElement.FROST,
            elementB = PetElement.STONE,
            resultSpecies = PetSpeciesCatalog.GlacierBear,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.BramblePup,
            parentB = PetSpeciesCatalog.PebbleTortoise,
            elementA = PetElement.MOSS,
            elementB = PetElement.STONE,
            resultSpecies = PetSpeciesCatalog.ElderwoodTreant,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.BramblePup,
            parentB = PetSpeciesCatalog.WispOwl,
            elementA = PetElement.MOSS,
            elementB = PetElement.ASTRAL,
            resultSpecies = PetSpeciesCatalog.MoonlightMoth,
        ),
    )

    // 2 Mythic Crown Hybrids (specific Rare pairs)
    val mythicRecipes: List<PetFusionRecipe> = listOf(
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.SteamOtter,
            parentB = PetSpeciesCatalog.MoonlightMoth,
            elementA = PetElement.FROST,
            elementB = PetElement.ASTRAL,
            resultSpecies = PetSpeciesCatalog.PrismLeviathan,
            requiresExactSpeciesPair = true,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.MagmaDrake,
            parentB = PetSpeciesCatalog.ElderwoodTreant,
            elementA = PetElement.FLAME,
            elementB = PetElement.MOSS,
            resultSpecies = PetSpeciesCatalog.SovereignChimera,
            requiresExactSpeciesPair = true,
        ),
    )

    val allRecipes: List<PetFusionRecipe> = rareRecipes + mythicRecipes

    fun resolveRecipe(elementA: PetElement, elementB: PetElement): PetFusionRecipe? {
        if (elementA == elementB) return null
        return rareRecipes.firstOrNull { recipe ->
            (recipe.elementA == elementA && recipe.elementB == elementB) ||
                (recipe.elementA == elementB && recipe.elementB == elementA)
        }
    }

    fun resolveRecipe(petA: Pet, petB: Pet): PetFusionRecipe? {
        val speciesA = petA.speciesInfo.speciesKey
        val speciesB = petB.speciesInfo.speciesKey

        // 1. Check Mythic Crown exact-species pairs first
        mythicRecipes.firstOrNull { recipe ->
            (recipe.parentA.speciesKey == speciesA && recipe.parentB.speciesKey == speciesB) ||
                (recipe.parentA.speciesKey == speciesB && recipe.parentB.speciesKey == speciesA)
        }?.let { return it }

        // 2. Otherwise match any distinct element pair between the two parents against Rare recipes
        for (eA in petA.speciesInfo.elements) {
            for (eB in petB.speciesInfo.elements) {
                if (eA != eB) {
                    resolveRecipe(eA, eB)?.let { return it }
                }
            }
        }
        return null
    }

    fun recipeForResult(speciesKey: String): PetFusionRecipe? {
        val info = PetSpeciesCatalog.infoFor(speciesKey)
        return allRecipes.firstOrNull { it.resultSpecies.speciesKey == info.speciesKey }
    }

    fun validateFusion(
        petA: TribePetWithCustody,
        petB: TribePetWithCustody,
    ): PetFusionValidation {
        if (petA.pet.id == petB.pet.id) {
            return PetFusionValidation.Invalid("Select two distinct Adult companions to fuse.")
        }
        if (petA.custody.tribeId != petB.custody.tribeId) {
            return PetFusionValidation.Invalid("Both companions must belong to the same Tribe.")
        }
        if (!petA.isAvailableInSanctuary || !petB.isAvailableInSanctuary) {
            return PetFusionValidation.Invalid("Both companions must be resting in the Tribe Sanctuary.")
        }
        if (petA.pet.stage != PetStage.ADULT || petB.pet.stage != PetStage.ADULT) {
            return PetFusionValidation.Invalid("Both Sanctuary companions must reach Adult stage (Lv. 20+) before fusing.")
        }
        val recipe = resolveRecipe(petA.pet, petB.pet)
            ?: return PetFusionValidation.Invalid(
                "These elements don't form a known Kinhearth hybrid. Try pairing Flame, Moss, Stone, Frost, or Astral Adults — or fuse Steam Otter + Moonlight Moth / Magma Drake + Elderwood Treant!"
            )
        return PetFusionValidation.Valid(recipe)
    }

    fun fusionCost(resultRarity: PetRarity): Map<String, Long> = when (resultRarity) {
        PetRarity.MYTHIC -> mapOf(
            ArenaRewardItem.StarlightShard.id to 5L,
            ProgressionMaterialItem.Tier3Essence.id to 6L,
        )
        PetRarity.RARE,
        PetRarity.COMMON -> mapOf(
            ArenaRewardItem.StarlightShard.id to 2L,
            ProgressionMaterialItem.Tier2Essence.id to 4L,
        )
    }

    fun inheritTraits(petA: Pet, petB: Pet): List<String> {
        val traitsA = PetTraitCatalog.resolvedTraitKeys(petA)
        val traitsB = PetTraitCatalog.resolvedTraitKeys(petB)
        val orderedCandidates = buildList {
            traitsA.getOrNull(0)?.let(::add)
            traitsB.getOrNull(0)?.let(::add)
            traitsA.getOrNull(1)?.let(::add)
            traitsB.getOrNull(1)?.let(::add)
        }
        val inherited = orderedCandidates
            .mapNotNull { key -> PetTraitCatalog.byKey(key)?.takeIf { !it.isSignature }?.key }
            .distinct()
            .take(2)
        return if (inherited.size >= 2) {
            inherited
        } else {
            val fallback = PetTraitCatalog.rollStarterTraits("${petA.id}:${petB.id}")
            (inherited + fallback).distinct().take(2)
        }
    }
}
