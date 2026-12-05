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
    // 20 Ordered Dual-Element Hybrids (Primary Element + Secondary Element)
    val rareRecipes: List<PetFusionRecipe> = listOf(
        // TERRA Primary
        PetFusionRecipe(PetSpeciesCatalog.BramblePup, PetSpeciesCatalog.RimeFox, PetElement.TERRA, PetElement.FROST, PetSpeciesCatalog.GlacierBear),
        PetFusionRecipe(PetSpeciesCatalog.BramblePup, PetSpeciesCatalog.EmberNewt, PetElement.TERRA, PetElement.EMBER, PetSpeciesCatalog.MagmaDrake),
        PetFusionRecipe(PetSpeciesCatalog.BramblePup, PetSpeciesCatalog.ZephyrLynx, PetElement.TERRA, PetElement.GALE, PetSpeciesCatalog.ElderwoodTreant),
        PetFusionRecipe(PetSpeciesCatalog.BramblePup, PetSpeciesCatalog.WispOwl, PetElement.TERRA, PetElement.ASTRAL, PetSpeciesCatalog.MoonlightMoth),
        // FROST Primary
        PetFusionRecipe(PetSpeciesCatalog.RimeFox, PetSpeciesCatalog.BramblePup, PetElement.FROST, PetElement.TERRA, PetSpeciesCatalog.PermafrostStag),
        PetFusionRecipe(PetSpeciesCatalog.RimeFox, PetSpeciesCatalog.EmberNewt, PetElement.FROST, PetElement.EMBER, PetSpeciesCatalog.SteamOtter),
        PetFusionRecipe(PetSpeciesCatalog.RimeFox, PetSpeciesCatalog.ZephyrLynx, PetElement.FROST, PetElement.GALE, PetSpeciesCatalog.BlizzardFalcon),
        PetFusionRecipe(PetSpeciesCatalog.RimeFox, PetSpeciesCatalog.WispOwl, PetElement.FROST, PetElement.ASTRAL, PetSpeciesCatalog.AuroraFox),
        // EMBER Primary
        PetFusionRecipe(PetSpeciesCatalog.EmberNewt, PetSpeciesCatalog.BramblePup, PetElement.EMBER, PetElement.TERRA, PetSpeciesCatalog.CinderStag),
        PetFusionRecipe(PetSpeciesCatalog.EmberNewt, PetSpeciesCatalog.RimeFox, PetElement.EMBER, PetElement.FROST, PetSpeciesCatalog.GeyserSalamander),
        PetFusionRecipe(PetSpeciesCatalog.EmberNewt, PetSpeciesCatalog.ZephyrLynx, PetElement.EMBER, PetElement.GALE, PetSpeciesCatalog.AshwingGriffin),
        PetFusionRecipe(PetSpeciesCatalog.EmberNewt, PetSpeciesCatalog.WispOwl, PetElement.EMBER, PetElement.ASTRAL, PetSpeciesCatalog.StarfirePhoenix),
        // GALE Primary
        PetFusionRecipe(PetSpeciesCatalog.ZephyrLynx, PetSpeciesCatalog.BramblePup, PetElement.GALE, PetElement.TERRA, PetSpeciesCatalog.DustdevilBadger),
        PetFusionRecipe(PetSpeciesCatalog.ZephyrLynx, PetSpeciesCatalog.RimeFox, PetElement.GALE, PetElement.FROST, PetSpeciesCatalog.HailcrestOwl),
        PetFusionRecipe(PetSpeciesCatalog.ZephyrLynx, PetSpeciesCatalog.EmberNewt, PetElement.GALE, PetElement.EMBER, PetSpeciesCatalog.SiroccoJackal),
        PetFusionRecipe(PetSpeciesCatalog.ZephyrLynx, PetSpeciesCatalog.WispOwl, PetElement.GALE, PetElement.ASTRAL, PetSpeciesCatalog.NebulaSwallow),
        // ASTRAL Primary
        PetFusionRecipe(PetSpeciesCatalog.WispOwl, PetSpeciesCatalog.BramblePup, PetElement.ASTRAL, PetElement.TERRA, PetSpeciesCatalog.RunestoneTortoise),
        PetFusionRecipe(PetSpeciesCatalog.WispOwl, PetSpeciesCatalog.RimeFox, PetElement.ASTRAL, PetElement.FROST, PetSpeciesCatalog.CometLynx),
        PetFusionRecipe(PetSpeciesCatalog.WispOwl, PetSpeciesCatalog.EmberNewt, PetElement.ASTRAL, PetElement.EMBER, PetSpeciesCatalog.SolarisWyvern),
        PetFusionRecipe(PetSpeciesCatalog.WispOwl, PetSpeciesCatalog.ZephyrLynx, PetElement.ASTRAL, PetElement.GALE, PetSpeciesCatalog.VoidstrideCrane),
    )

    // 5 Tri-Element Apex Mythics (specific Adult Dual-Element pairs)
    val mythicRecipes: List<PetFusionRecipe> = listOf(
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.MagmaDrake,
            parentB = PetSpeciesCatalog.ElderwoodTreant,
            elementA = PetElement.TERRA,
            elementB = PetElement.EMBER,
            resultSpecies = PetSpeciesCatalog.SovereignChimera,
            requiresExactSpeciesPair = true,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.SteamOtter,
            parentB = PetSpeciesCatalog.AuroraFox,
            elementA = PetElement.FROST,
            elementB = PetElement.ASTRAL,
            resultSpecies = PetSpeciesCatalog.PrismLeviathan,
            requiresExactSpeciesPair = true,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.GlacierBear,
            parentB = PetSpeciesCatalog.BlizzardFalcon,
            elementA = PetElement.GALE,
            elementB = PetElement.FROST,
            resultSpecies = PetSpeciesCatalog.TempestColossus,
            requiresExactSpeciesPair = true,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.AshwingGriffin,
            parentB = PetSpeciesCatalog.NebulaSwallow,
            elementA = PetElement.ASTRAL,
            elementB = PetElement.GALE,
            resultSpecies = PetSpeciesCatalog.EclipseSeraph,
            requiresExactSpeciesPair = true,
        ),
        PetFusionRecipe(
            parentA = PetSpeciesCatalog.PermafrostStag,
            parentB = PetSpeciesCatalog.MoonlightMoth,
            elementA = PetElement.TERRA,
            elementB = PetElement.ASTRAL,
            resultSpecies = PetSpeciesCatalog.WorldrootDragon,
            requiresExactSpeciesPair = true,
        ),
    )

    val allRecipes: List<PetFusionRecipe> = rareRecipes + mythicRecipes

    /**
     * Resolves an ordered Dual-Element fusion where [primaryElement] is slot 1 and
     * [secondaryElement] is slot 2. Swapping element order produces a distinct species!
     */
    fun resolveRecipe(primaryElement: PetElement, secondaryElement: PetElement): PetFusionRecipe? {
        if (primaryElement == secondaryElement) return null
        return rareRecipes.firstOrNull { recipe ->
            recipe.elementA == primaryElement && recipe.elementB == secondaryElement
        }
    }

    fun resolveRecipe(petA: Pet, petB: Pet): PetFusionRecipe? {
        val speciesA = petA.speciesInfo.speciesKey
        val speciesB = petB.speciesInfo.speciesKey

        // 1. Check Tri-Element Apex Mythic exact-species pairs first (order-independent)
        mythicRecipes.firstOrNull { recipe ->
            (recipe.parentA.speciesKey == speciesA && recipe.parentB.speciesKey == speciesB) ||
                (recipe.parentA.speciesKey == speciesB && recipe.parentB.speciesKey == speciesA)
        }?.let { return it }

        // 2. Match ordered primary elements (Pet A = Primary, Pet B = Secondary)
        resolveRecipe(petA.element, petB.element)?.let { return it }

        // 3. Fallback when both parents share a primary element but carry distinct secondary/tertiary elements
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
                "Choose two Adults with distinct elements (or a Tri-Element Mythic pair from the Fusion Codex)."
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
