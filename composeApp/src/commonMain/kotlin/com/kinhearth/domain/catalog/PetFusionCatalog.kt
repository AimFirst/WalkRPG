package com.kinhearth.domain.catalog

import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody

data class PetFusionRecipe(
    val elementA: PetElement,
    val elementB: PetElement,
    val resultSpecies: PetSpeciesInfo,
)

sealed interface PetFusionValidation {
    data class Valid(val recipe: PetFusionRecipe) : PetFusionValidation
    data class Invalid(val reason: String) : PetFusionValidation
}

object PetFusionCatalog {
    val allRecipes: List<PetFusionRecipe> = listOf(
        PetFusionRecipe(PetElement.FLAME, PetElement.STONE, PetSpeciesCatalog.MagmaDrake),
        PetFusionRecipe(PetElement.MOSS, PetElement.FROST, PetSpeciesCatalog.RimeStag),
        PetFusionRecipe(PetElement.FLAME, PetElement.MOSS, PetSpeciesCatalog.EmberbloomFox),
        PetFusionRecipe(PetElement.FLAME, PetElement.FROST, PetSpeciesCatalog.SteamveilGriffon),
        PetFusionRecipe(PetElement.FLAME, PetElement.ASTRAL, PetSpeciesCatalog.SolarPhoenix),
        PetFusionRecipe(PetElement.MOSS, PetElement.STONE, PetSpeciesCatalog.GroveGolem),
        PetFusionRecipe(PetElement.MOSS, PetElement.ASTRAL, PetSpeciesCatalog.SylvanMoth),
        PetFusionRecipe(PetElement.STONE, PetElement.FROST, PetSpeciesCatalog.GlacierBear),
        PetFusionRecipe(PetElement.STONE, PetElement.ASTRAL, PetSpeciesCatalog.PrismLynx),
        PetFusionRecipe(PetElement.FROST, PetElement.ASTRAL, PetSpeciesCatalog.AuroraOwl),
    )

    fun resolveRecipe(elementA: PetElement, elementB: PetElement): PetFusionRecipe {
        if (elementA != elementB) {
            return allRecipes.firstOrNull { recipe ->
                (recipe.elementA == elementA && recipe.elementB == elementB) ||
                    (recipe.elementA == elementB && recipe.elementB == elementA)
            } ?: PetFusionRecipe(elementA, elementB, PetSpeciesCatalog.SolarPhoenix)
        }

        val fallbackSecond = if (elementA == PetElement.ASTRAL) PetElement.FLAME else PetElement.ASTRAL
        val matched = allRecipes.first { recipe ->
            (recipe.elementA == elementA && recipe.elementB == fallbackSecond) ||
                (recipe.elementA == fallbackSecond && recipe.elementB == elementA)
        }
        return matched.copy(elementA = elementA, elementB = elementB)
    }

    fun resolveRecipe(petA: Pet, petB: Pet): PetFusionRecipe {
        val elemA = petA.element
        var elemB = petB.element
        if (elemA == elemB) {
            val distinctSecondary = petB.speciesInfo.secondaryElement?.takeIf { it != elemA }
                ?: petA.speciesInfo.secondaryElement?.takeIf { it != elemA }
            if (distinctSecondary != null) {
                elemB = distinctSecondary
            }
        }
        return resolveRecipe(elemA, elemB)
    }

    fun validateFusion(
        petA: TribePetWithCustody,
        petB: TribePetWithCustody,
    ): PetFusionValidation {
        if (petA.pet.id == petB.pet.id) {
            return PetFusionValidation.Invalid("Select two distinct Sanctuary Guardians to fuse.")
        }
        if (petA.custody.tribeId != petB.custody.tribeId) {
            return PetFusionValidation.Invalid("Both companions must belong to the same Tribe.")
        }
        if (!petA.isAvailableInSanctuary || !petB.isAvailableInSanctuary) {
            return PetFusionValidation.Invalid("Both companions must be resting in the Tribe Sanctuary.")
        }
        if (petA.pet.stage != PetStage.GUARDIAN || petB.pet.stage != PetStage.GUARDIAN) {
            return PetFusionValidation.Invalid("Both Sanctuary companions must reach Guardian stage before fusing.")
        }
        return PetFusionValidation.Valid(resolveRecipe(petA.pet, petB.pet))
    }
}
