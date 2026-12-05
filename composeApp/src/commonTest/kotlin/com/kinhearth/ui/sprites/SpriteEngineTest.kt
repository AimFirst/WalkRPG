package com.kinhearth.ui.sprites

import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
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
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.ResourceNodeCatalog
import com.kinhearth.domain.catalog.WorldBossCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpriteEngineTest {

    @Test
    fun spriteSpecComputesDimensionsDurationsAndFrameWrapping() {
        val spec = SpriteSpec(
            resourceKey = "pet_ember_drake_hatchling",
            frameCount = 4,
            frameWidthPx = 32,
            frameHeightPx = 32,
            fps = 6,
        )

        assertEquals(128, spec.stripWidthPx)
        assertEquals(166, spec.frameDurationMillis)
        assertEquals(664, spec.totalCycleDurationMillis)

        assertEquals(0, spec.frameIndexAt(0f))
        assertEquals(1, spec.frameIndexAt(1f / 6f + 0.001f))
        assertEquals(2, spec.frameIndexAt(2f / 6f + 0.001f))
        assertEquals(3, spec.frameIndexAt(3f / 6f + 0.001f))
        assertEquals(0, spec.frameIndexAt(4f / 6f + 0.001f))
        assertEquals(3, spec.frameIndexAt(-0.01f))

        val staticSpec = SpriteSpec("item_oak_wood", frameCount = 1, frameWidthPx = 32, frameHeightPx = 32, fps = 0)
        assertEquals(0, staticSpec.frameDurationMillis)
        assertEquals(0, staticSpec.totalCycleDurationMillis)
        assertEquals(0, staticSpec.frameIndexAt(12.5f))

        assertFailsWith<IllegalArgumentException> {
            SpriteSpec("", frameCount = 4, frameWidthPx = 32, frameHeightPx = 32)
        }
        assertFailsWith<IllegalArgumentException> {
            SpriteSpec("bad_frames", frameCount = 0, frameWidthPx = 32, frameHeightPx = 32)
        }
    }

    @Test
    fun spriteRegistryResolvesStarterAssetsAndSafelyReturnsNullForPendingOnes() {
        val starterKeys = listOf(
            "pet_ember_drake_hatchling",
            "pet_mosskit_hatchling",
            "pet_mosskit_egg",
            "pet_emberpup_egg",
            "pet_emberpup_hatchling",
            "pet_craglet_egg",
            "pet_craglet_hatchling",
            "pet_frostling_egg",
            "pet_frostling_hatchling",
            "pet_starwisp_egg",
            "pet_starwisp_hatchling",
            "building_blacksmith",
            "building_alchemy_lab",
            "building_pet_sanctuary",
            "building_watchtower",
            "building_storehouse",
            "homestead_cabin_tier_1",
            "homestead_cabin_tier_2",
            "homestead_cabin_tier_3",
            "homestead_cabin_tier_4",
            "homestead_cabin_tier_5",
            "village_campfire",
            "hero_idle",
            "hero_walk",
            "hero_act",
            "hero_boy_idle",
            "hero_boy_walk",
            "hero_boy_act",
            "hero_girl_idle",
            "hero_girl_walk",
            "hero_girl_act",
            "node_oak_tree",
            "node_river_boulder",
            "node_sunberry_bush",
            "enemy_thorn_slime",
            "enemy_stone_golem",
            "enemy_bog_wisp",
            "boss_astral_eclipse_owl",
            "boss_blightbark_treant",
            "boss_frostbound_leviathan",
            "boss_magma_wyrm",
            "boss_obsidian_colossus",
        )
        starterKeys.forEach { key ->
            assertTrue(SpriteRegistry.hasAsset(key), "Expected starter asset $key to be registered")
            assertNotNull(SpriteRegistry.drawableOrNull(key), "Expected DrawableResource for $key")
        }

        listOf(
            "nonexistent_sprite",
            "unregistered_test_placeholder",
        ).forEach { pendingKey ->
            assertFalse(SpriteRegistry.hasAsset(pendingKey), "Expected $pendingKey to remain unregistered")
            assertNull(SpriteRegistry.drawableOrNull(pendingKey), "Expected null DrawableResource for $pendingKey")
        }
    }

    @Test
    fun allDomainCatalogsImplementHasSpriteWithValidSpecs() {
        assertEquals(30, PetSpeciesCatalog.allSpecies.size)
        PetSpeciesCatalog.allSpecies.forEach { species ->
            assertTrue(species.sprite.resourceKey.startsWith("pet_"))
            assertEquals(128, species.sprite.stripWidthPx)
        }
        assertEquals("pet_magma_drake_adolescent", PetSpeciesCatalog.MagmaDrake.sprite.resourceKey)

        val pet = Pet(
            id = "pet-1",
            originTribeId = "tribe-1",
            name = "Bramble",
            species = "bramble_pup",
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = 2000,
        )
        assertEquals("pet_bramble_pup_egg", pet.sprite.resourceKey)
        assertEquals("pet_bramble_pup_adolescent", pet.copy(stage = PetStage.ADOLESCENT).sprite.resourceKey)
        assertEquals("pet_bramble_pup_teen", pet.copy(stage = PetStage.TEEN).sprite.resourceKey)
        assertEquals("pet_bramble_pup_adult", pet.copy(stage = PetStage.ADULT).sprite.resourceKey)

        BuildingCatalog.definitions.forEach { building ->
            assertTrue(building.sprite.resourceKey.startsWith("building_"))
            assertTrue(building.sprite.stripWidthPx > 0)
        }
        MonsterCatalog.all.forEach { monster ->
            assertTrue(monster.sprite.resourceKey.startsWith("enemy_"))
            assertEquals(4, monster.sprite.frameCount)
            assertEquals(32, monster.sprite.frameWidthPx)
            assertEquals(32, monster.sprite.frameHeightPx)
            assertEquals(128, monster.sprite.stripWidthPx)
        }
        WorldBossCatalog.allBosses.forEach { boss ->
            assertTrue(boss.sprite.resourceKey.startsWith("boss_"))
            assertEquals(4, boss.sprite.frameCount)
            assertEquals(48, boss.sprite.frameWidthPx)
            assertEquals(48, boss.sprite.frameHeightPx)
            assertEquals(192, boss.sprite.stripWidthPx)
            assertTrue(
                SpriteRegistry.hasAsset(boss.sprite.resourceKey),
                "Expected ${boss.sprite.resourceKey} to be registered in SpriteRegistry",
            )
            assertNotNull(
                SpriteRegistry.drawableOrNull(boss.sprite.resourceKey),
                "Expected DrawableResource for ${boss.sprite.resourceKey}",
            )
        }
        assertEquals(MonsterCatalog.all.size, EnemyCatalog.monsters.size)
        assertEquals(WorldBossCatalog.allBosses.size, EnemyCatalog.worldBosses.size)
        assertEquals(MonsterCatalog.all.size + WorldBossCatalog.allBosses.size, EnemyCatalog.all.size)
        HomesteadCatalog.cabinTiers.forEach { cabin ->
            assertTrue(cabin.sprite.resourceKey.startsWith("homestead_cabin_tier_"))
        }
        HomesteadCatalog.allFurniture.forEach { furniture ->
            assertTrue(furniture.sprite.resourceKey.startsWith("homestead_furniture_"))
            assertEquals(64, furniture.sprite.stripWidthPx)
        }
        OnboardingCatalog.steps.forEach { step ->
            assertTrue(step.sprite.resourceKey.startsWith("quest_onboarding_"))
        }
        DailyChallengeCatalog.all.forEach { challenge ->
            assertTrue(challenge.sprite.resourceKey.startsWith("quest_daily_"))
        }
        AchievementCatalog.all.forEach { achievement ->
            assertTrue(achievement.sprite.resourceKey.startsWith("achievement_"))
        }
        EquipmentCatalog.all.forEach { item ->
            assertEquals("item_${item.id}", item.sprite.resourceKey)
            assertEquals(2, item.sprite.frameCount)
            assertEquals(24, item.sprite.frameWidthPx)
            assertEquals(24, item.sprite.frameHeightPx)
            assertEquals(48, item.sprite.stripWidthPx)
            assertTrue(
                SpriteRegistry.hasAsset(item.sprite.resourceKey),
                "Expected ${item.sprite.resourceKey} to be registered in SpriteRegistry",
            )
            assertNotNull(
                SpriteRegistry.drawableOrNull(item.sprite.resourceKey),
                "Expected DrawableResource for ${item.sprite.resourceKey}",
            )
            assertEquals(item.sprite, ItemDisplayResolver.resolve(item.id).sprite)
        }
        ConsumableCatalog.allTreats.forEach { treat ->
            assertEquals("item_${treat.id}", treat.sprite.resourceKey)
        }
        ConsumableCatalog.allStaminaConsumables.forEach { meal ->
            assertEquals("item_${meal.id}", meal.sprite.resourceKey)
        }
        ArenaRewardCatalog.all.forEach { reward ->
            assertEquals("item_${reward.id}", reward.sprite.resourceKey)
        }
        ItemKey.entries.forEach { key ->
            assertEquals("item_${key.dbKey}", key.sprite.resourceKey)
        }
        assertEquals("hero_idle", AdventureSprites.HeroTrailblazer.idle.resourceKey)
        assertEquals("hero_walk", AdventureSprites.HeroTrailblazer.walk.resourceKey)
        assertEquals("hero_act", AdventureSprites.HeroTrailblazer.act.resourceKey)
        assertEquals(AdventureSprites.HeroTrailblazer.idle, AdventureSprites.HeroTrailblazer.spriteFor(HeroAnimationState.IDLE))
        assertEquals(AdventureSprites.HeroTrailblazer.walk, AdventureSprites.HeroTrailblazer.spriteFor(HeroAnimationState.WALK))
        assertEquals(AdventureSprites.HeroTrailblazer.act, AdventureSprites.HeroTrailblazer.spriteFor(HeroAnimationState.ACT))
        HeroAnimationState.entries.forEach { state ->
            val spec = AdventureSprites.HeroTrailblazer.spriteFor(state)
            assertEquals(4, spec.frameCount)
            assertEquals(32, spec.frameWidthPx)
            assertEquals(32, spec.frameHeightPx)
            assertEquals(128, spec.stripWidthPx)
        }
        HeroBodyType.entries.forEach { bodyType ->
            val heroSet = AdventureSprites.heroFor(bodyType)
            HeroAnimationState.entries.forEach { state ->
                val spec = heroSet.spriteFor(state)
                assertTrue(SpriteRegistry.hasAsset(spec.resourceKey), "Expected ${spec.resourceKey} registered")
                assertEquals(4, spec.frameCount)
                assertEquals(32, spec.frameWidthPx)
                assertEquals(32, spec.frameHeightPx)
                assertEquals(128, spec.stripWidthPx)
            }
        }
        assertEquals(8, ResourceNodeCatalog.all.size)
        assertEquals(
            setOf(
                "node_oak_tree",
                "node_river_boulder",
                "node_iron_vein",
                "node_sunberry_bush",
                "node_crystal_vein",
                "node_frost_herb",
                "node_magma_vent",
                "node_astral_obelisk",
            ),
            ResourceNodeCatalog.all.map { it.sprite.resourceKey }.toSet(),
        )
        ResourceNodeCatalog.all.forEach { node ->
            assertEquals(2, node.sprite.frameCount)
            assertEquals(32, node.sprite.frameWidthPx)
            assertEquals(32, node.sprite.frameHeightPx)
            assertEquals(64, node.sprite.stripWidthPx)
        }
        HexBiome.entries.forEach { biome ->
            assertTrue(AdventureSprites.resourceNodeFor(biome).stripWidthPx > 0)
        }
    }
}
