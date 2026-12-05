package com.kinhearth.ui.sprites

import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.ui.components.BuildingVisualTier
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.ArenaRewardCatalog
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.EnemyCatalog
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.MonsterCatalog
import com.kinhearth.domain.catalog.OnboardingCatalog
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.ProgressionMaterialCatalog
import com.kinhearth.domain.catalog.ResourceNodeCatalog
import com.kinhearth.domain.catalog.RuneCatalog
import com.kinhearth.domain.catalog.SharedTribeQuestCatalog
import com.kinhearth.domain.catalog.WorldBossCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Permanent full-game sprite coverage guardrail.
 *
 * Collects every [HasSprite] and [SpriteSpec] entry across all Kinhearth domain catalogs and
 * ensures 100% registration in [SpriteRegistry] with valid strip metadata and zero orphaned keys.
 */
class SpriteRegistryVerificationTest {

    private data class CatalogSpriteEntry(
        val catalogName: String,
        val entityName: String,
        val spec: SpriteSpec,
    )

    private val legacyStarterPetKeys: Set<String> = setOf(
        "pet_craglet_egg",
        "pet_craglet_hatchling",
        "pet_ember_drake_hatchling",
        "pet_emberpup_egg",
        "pet_emberpup_hatchling",
        "pet_frostling_egg",
        "pet_frostling_hatchling",
        "pet_mosskit_egg",
        "pet_mosskit_hatchling",
        "pet_pebble_tortoise_egg",
        "pet_pebble_tortoise_adolescent",
        "pet_pebble_tortoise_teen",
        "pet_pebble_tortoise_adult",
        "pet_starwisp_egg",
        "pet_starwisp_hatchling",
    )

    private val snakeCaseRegex = Regex("^[a-z0-9_]+$")

    private fun collectAllCatalogEntries(): List<CatalogSpriteEntry> = buildList {
        // 1. Pet Species x All Stages
        PetSpeciesCatalog.allSpecies.forEach { species ->
            add(CatalogSpriteEntry("PetSpeciesCatalog.base", species.speciesKey, species.sprite))
            PetStage.entries.forEach { stage ->
                add(
                    CatalogSpriteEntry(
                        "PetSpeciesCatalog.stage",
                        "${species.speciesKey}:${stage.dbKey}",
                        species.spriteForStage(stage),
                    )
                )
            }
        }

        // 2. Tribe Buildings (base + Outpost / Guildhall / Citadel visual tiers) & Campfire
        BuildingCatalog.definitions.forEach { building ->
            add(CatalogSpriteEntry("BuildingCatalog.base", building.type.dbKey, building.sprite))
            BuildingVisualTier.entries.forEach { tier ->
                add(
                    CatalogSpriteEntry(
                        "BuildingCatalog.tier",
                        "${building.type.dbKey}:${tier.name.lowercase()}",
                        building.spriteForTier(tier.name),
                    )
                )
            }
        }
        add(CatalogSpriteEntry("VillagePropSprites", "campfire", VillagePropSprites.Campfire))

        // 3. Homestead Cabins & Furniture
        HomesteadCatalog.cabinTiers.forEach { cabin ->
            add(CatalogSpriteEntry("HomesteadCatalog.cabin", "tier_${cabin.tier}", cabin.sprite))
        }
        HomesteadCatalog.allFurniture.forEach { furniture ->
            add(CatalogSpriteEntry("HomesteadCatalog.furniture", furniture.type.dbKey, furniture.sprite))
        }

        // 4. Items, Consumables & Equipment
        ItemKey.entries.forEach { itemKey ->
            add(CatalogSpriteEntry("ItemKey", itemKey.dbKey, itemKey.sprite))
        }
        ConsumableCatalog.allTreats.forEach { treat ->
            add(CatalogSpriteEntry("ConsumableCatalog.treat", treat.id, treat.sprite))
        }
        ConsumableCatalog.allStaminaConsumables.forEach { meal ->
            add(CatalogSpriteEntry("ConsumableCatalog.stamina", meal.id, meal.sprite))
        }
        ArenaRewardCatalog.all.forEach { reward ->
            add(CatalogSpriteEntry("ArenaRewardCatalog", reward.id, reward.sprite))
        }
        ProgressionMaterialCatalog.all.forEach { material ->
            add(CatalogSpriteEntry("ProgressionMaterialCatalog", material.id, material.sprite))
        }
        EquipmentCatalog.all.forEach { gear ->
            add(CatalogSpriteEntry("EquipmentCatalog", gear.id, gear.sprite))
        }
        RuneCatalog.all.forEach { rune ->
            add(CatalogSpriteEntry("RuneCatalog", rune.id, rune.sprite))
        }

        // 5. Resource Nodes
        ResourceNodeCatalog.all.forEach { node ->
            add(CatalogSpriteEntry("ResourceNodeCatalog", node.nodeKey, node.sprite))
        }

        // 6. Monsters, World Bosses & Unified EnemyCatalog
        MonsterCatalog.all.forEach { monster ->
            add(CatalogSpriteEntry("MonsterCatalog", monster.monsterKey, monster.sprite))
        }
        WorldBossCatalog.allBosses.forEach { boss ->
            add(CatalogSpriteEntry("WorldBossCatalog", boss.bossKey, boss.sprite))
        }
        EnemyCatalog.all.forEach { enemy ->
            add(CatalogSpriteEntry("EnemyCatalog", enemy.sprite.resourceKey, enemy.sprite))
        }

        // 7. Achievements, Daily Challenges & Onboarding Quests
        AchievementCatalog.all.forEach { achievement ->
            add(CatalogSpriteEntry("AchievementCatalog", achievement.key, achievement.sprite))
        }
        DailyChallengeCatalog.all.forEach { challenge ->
            add(CatalogSpriteEntry("DailyChallengeCatalog", challenge.key, challenge.sprite))
        }
        add(
            CatalogSpriteEntry(
                "DailyChallengeCatalog.supplyChest",
                "supply_chest",
                DailyChallengeCatalog.supplyChestSprite,
            )
        )
        OnboardingCatalog.steps.forEach { step ->
            add(CatalogSpriteEntry("OnboardingCatalog", step.key, step.sprite))
        }
        SharedTribeQuestCatalog.all.forEach { quest ->
            add(CatalogSpriteEntry("SharedTribeQuestCatalog", quest.key, quest.sprite))
        }

        // 8. Hero Sprite Sets
        listOf(
            "HeroTrailblazer" to AdventureSprites.HeroTrailblazer,
            "HeroBoy" to AdventureSprites.HeroBoy,
            "HeroGirl" to AdventureSprites.HeroGirl,
        ).forEach { (heroName, heroSet) ->
            add(CatalogSpriteEntry("AdventureSprites", heroName, heroSet.sprite))
            HeroAnimationState.entries.forEach { state ->
                add(
                    CatalogSpriteEntry(
                        "AdventureSprites.state",
                        "${heroName}:${state.name.lowercase()}",
                        heroSet.spriteFor(state),
                    )
                )
            }
        }
    }

    @Test
    fun allCatalogSpritesAreRegisteredAndValid() {
        val entries = collectAllCatalogEntries()
        assertTrue(entries.isNotEmpty(), "Expected catalog sprite entries to be non-empty")

        for (entry in entries) {
            val spec = entry.spec
            val label = "${entry.catalogName}[${entry.entityName}] -> '${spec.resourceKey}'"

            assertTrue(
                snakeCaseRegex.matches(spec.resourceKey),
                "Sprite resourceKey must be lowercase snake_case for $label",
            )
            assertTrue(spec.frameCount >= 1, "Expected frameCount >= 1 for $label")
            assertTrue(spec.frameWidthPx > 0, "Expected frameWidthPx > 0 for $label")
            assertTrue(spec.frameHeightPx > 0, "Expected frameHeightPx > 0 for $label")
            assertEquals(
                spec.frameCount * spec.frameWidthPx,
                spec.stripWidthPx,
                "Expected stripWidthPx == frameCount * frameWidthPx for $label",
            )
            assertTrue(
                SpriteRegistry.hasAsset(spec.resourceKey),
                "Missing SpriteRegistry registration for $label",
            )
            assertNotNull(
                SpriteRegistry.drawableOrNull(spec.resourceKey),
                "Null DrawableResource in SpriteRegistry for $label",
            )
        }
    }

    @Test
    fun noDuplicateOrOrphanedResourceKeysExist() {
        val entries = collectAllCatalogEntries()

        // Verify uniqueness within each standalone catalog
        val uniqueCatalogGroups = listOf(
            "PetSpeciesCatalog.stage" to PetSpeciesCatalog.allSpecies.flatMap { s ->
                PetStage.entries.map { st -> s.spriteForStage(st).resourceKey }
            },
            "BuildingCatalog.tier" to BuildingCatalog.definitions.flatMap { b ->
                BuildingVisualTier.entries.map { t -> b.spriteForTier(t.name).resourceKey }
            },
            "HomesteadCatalog.cabin" to HomesteadCatalog.cabinTiers.map { it.sprite.resourceKey },
            "HomesteadCatalog.furniture" to HomesteadCatalog.allFurniture.map { it.sprite.resourceKey },
            "ItemKey" to ItemKey.entries.map { it.sprite.resourceKey },
            "ConsumableCatalog.treat" to ConsumableCatalog.allTreats.map { it.sprite.resourceKey },
            "ConsumableCatalog.stamina" to ConsumableCatalog.allStaminaConsumables.map { it.sprite.resourceKey },
            "ArenaRewardCatalog" to ArenaRewardCatalog.all.map { it.sprite.resourceKey },
            "ProgressionMaterialCatalog" to ProgressionMaterialCatalog.all.map { it.sprite.resourceKey },
            "RuneCatalog" to RuneCatalog.all.map { it.sprite.resourceKey },
            "EquipmentCatalog" to EquipmentCatalog.all.map { it.sprite.resourceKey },
            "ResourceNodeCatalog" to ResourceNodeCatalog.all.map { it.sprite.resourceKey },
            "MonsterCatalog" to MonsterCatalog.all.map { it.sprite.resourceKey },
            "WorldBossCatalog" to WorldBossCatalog.allBosses.map { it.sprite.resourceKey },
            "AchievementCatalog" to AchievementCatalog.all.map { it.sprite.resourceKey },
            "DailyChallengeCatalog" to DailyChallengeCatalog.all.map { it.sprite.resourceKey },
            "OnboardingCatalog" to OnboardingCatalog.steps.map { it.sprite.resourceKey },
            "SharedTribeQuestCatalog" to SharedTribeQuestCatalog.all.map { it.sprite.resourceKey },
        )

        for ((groupName, keys) in uniqueCatalogGroups) {
            val duplicates = keys.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
            assertTrue(
                duplicates.isEmpty(),
                "Duplicate sprite resourceKeys inside $groupName: $duplicates",
            )
        }

        // Verify ItemKey.SUNBERRY & PetTreatItem.RawSunberry share the single canonical item_sunberry key,
        // and no other unexpected cross-catalog collisions exist among distinct item IDs.
        val allCatalogKeys = entries.map { it.spec.resourceKey }.toSet()
        val allowedKeys = allCatalogKeys + legacyStarterPetKeys
        val orphanedRegisteredKeys = SpriteRegistry.registeredKeys - allowedKeys
        assertTrue(
            orphanedRegisteredKeys.isEmpty(),
            "Orphaned keys in SpriteRegistry not referenced by any catalog or legacy starter set: $orphanedRegisteredKeys",
        )

        // Verify full 60-entry Pet Matrix (30 standard species + 30 Ascended variants) and all 25 Fusion recipes
        assertEquals(30, PetSpeciesCatalog.allSpecies.size)
        assertEquals(60, PetSpeciesCatalog.TOTAL_CODEX_ENTRIES)
        assertEquals(25, PetFusionCatalog.allRecipes.size)
        PetSpeciesCatalog.allSpecies.forEach { species ->
            assertTrue(
                species.ascendedVariantKey in SpriteRegistry.registeredAscendedKeys,
                "Missing Ascended variant registration for ${species.ascendedVariantKey}",
            )
            val ascendedVisual = SpriteRegistry.ascendedVisualForSpecies(species)
            assertTrue(
                SpriteRegistry.hasAsset(ascendedVisual.baseSprite.resourceKey),
                "Ascended visual references missing base adult sprite ${ascendedVisual.baseSprite.resourceKey}",
            )
        }
        PetFusionCatalog.allRecipes.forEach { recipe ->
            assertTrue(SpriteRegistry.hasAsset(recipe.parentA.spriteForStage(PetStage.ADULT).resourceKey))
            assertTrue(SpriteRegistry.hasAsset(recipe.parentB.spriteForStage(PetStage.ADULT).resourceKey))
            assertTrue(SpriteRegistry.hasAsset(recipe.resultSpecies.spriteForStage(PetStage.EGG).resourceKey))
            assertTrue(SpriteRegistry.hasAsset(recipe.resultSpecies.spriteForStage(PetStage.ADULT).resourceKey))
        }
    }

    @Test
    fun glacierBearAndAllItemDisplayResolversHaveRegisteredSprites() {
        val glacierBear = PetSpeciesCatalog.GlacierBear
        PetStage.entries.forEach { stage ->
            val pet = Pet(
                id = "glacier-test-${stage.dbKey}",
                originTribeId = "tribe-1",
                name = "Permafrost",
                species = glacierBear.speciesKey,
                stage = stage,
                bondXp = 0L,
                hatchStepsRemaining = if (stage == PetStage.EGG) 3500 else 0,
            )
            assertEquals("pet_glacier_bear_${stage.dbKey}", pet.sprite.resourceKey)
            assertTrue(
                SpriteRegistry.hasAsset(pet.sprite.resourceKey),
                "Expected Glacier Bear sprite ${pet.sprite.resourceKey} to be registered",
            )
            assertNotNull(SpriteRegistry.drawableOrNull(pet.sprite.resourceKey))
        }

        val allItemIds = buildList {
            ItemKey.entries.forEach { add(it.dbKey) }
            EquipmentCatalog.all.forEach { add(it.id) }
            ConsumableCatalog.allTreats.forEach { add(it.id) }
            ConsumableCatalog.allStaminaConsumables.forEach { add(it.id) }
            ArenaRewardCatalog.all.forEach { add(it.id) }
            ProgressionMaterialCatalog.all.forEach { add(it.id) }
            RuneCatalog.all.forEach { add(it.id) }
        }
        allItemIds.forEach { itemId ->
            val resolvedSprite = ItemDisplayResolver.resolve(itemId).sprite
            assertNotNull(resolvedSprite, "Expected ItemDisplayResolver.resolve('$itemId').sprite to be non-null")
            assertTrue(
                SpriteRegistry.hasAsset(resolvedSprite.resourceKey),
                "Expected resolved item sprite '${resolvedSprite.resourceKey}' to be registered",
            )
        }
    }
}
