package com.kinhearth.domain.adventure

import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Player
import com.kinhearth.domain.catalog.EnemyCatalog
import com.kinhearth.domain.catalog.ResourceNodeCatalog
import com.kinhearth.domain.catalog.SkillType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdventureEncounterTest {

    private fun testPlayer(overdriveSteps: Int = 0) = Player(
        id = "player-enc-1",
        userId = "user-enc-1",
        displayName = "Rowan",
        level = 1,
        xp = 0L,
        overdriveStepsRemaining = overdriveSteps,
        lastStepSyncEpochMillis = 1_000L,
    )

    @Test
    fun zeroStepsAndSubActionStepsEmitNoEncounters() {
        val resolver = StepResolver(random = Random(42))
        val hex = ExploredHex(
            tribeId = "tribe-1",
            coordinate = HexCoordinate.STARTER_WOODS,
            biome = HexBiome.WHISPERING_WOODS,
            tier = 1,
        )

        val zeroResult = resolver.resolve(
            stepDelta = 0L,
            hex = hex,
            player = testPlayer(),
            encounterBatchId = "batch-zero",
        )
        assertTrue(zeroResult.encounters.isEmpty())

        val subActionResult = resolver.resolve(
            stepDelta = 25L,
            hex = hex,
            player = testPlayer(),
            encounterBatchId = "batch-sub",
        )
        assertEquals(0, subActionResult.actionsResolved)
        assertTrue(subActionResult.encounters.isEmpty())
    }

    @Test
    fun resolvedEncountersMatchExactXpAndLootDeltasAcrossAllBiomes() {
        val biomesToTest = HexBiome.wildBiomes + HexBiome.CITADEL
        for (biome in biomesToTest) {
            val tiers = if (biome == HexBiome.CITADEL) listOf(1) else listOf(1, 2, 3)
            for (tier in tiers) {
                val resolver = StepResolver(random = Random(100 + tier * 17 + biome.ordinal))
                val hex = ExploredHex(
                    tribeId = "tribe-1",
                    coordinate = HexCoordinate(1, tier),
                    biome = biome,
                    tier = tier,
                )
                val result = resolver.resolve(
                    stepDelta = 1_500L,
                    hex = hex,
                    player = testPlayer(overdriveSteps = 300),
                    encounterBatchId = "batch-${biome.dbKey}-t$tier",
                )

                val encounterXpSum = result.encounters.sumOf { it.xpGained.toLong() }
                assertEquals(
                    result.xpGained,
                    encounterXpSum,
                    "Encounter XP sum ($encounterXpSum) must equal result.xpGained (${result.xpGained}) for $biome T$tier",
                )

                val lootByItemKey = mutableMapOf<ItemKey, Long>()
                result.encounters.forEach { encounter ->
                    val key = encounter.lootItemKey
                    if (key != null && encounter.lootQuantity > 0) {
                        val item = assertNotNull(ItemKey.fromDbKey(key))
                        lootByItemKey[item] = (lootByItemKey[item] ?: 0L) + encounter.lootQuantity.toLong()
                    }
                }
                assertEquals(
                    result.resourceDrops,
                    lootByItemKey.toMap(),
                    "Encounter loot totals must equal result.resourceDrops for $biome T$tier",
                )

                val harvestEncounters = result.encounters.filter { it.kind == EncounterKind.HARVEST }
                val combatEncounters = result.encounters.filter { it.kind == EncounterKind.COMBAT }
                assertEquals(result.actionsResolved, harvestEncounters.size)
                assertEquals(result.combatEncounters, combatEncounters.size)
                assertEquals(result.monstersDefeated, combatEncounters.count { it.xpGained > 0 })

                if (biome == HexBiome.CITADEL) {
                    assertTrue(combatEncounters.isEmpty(), "Citadel safe haven must emit 0 combat encounters")
                }
            }
        }
    }

    @Test
    fun harvestStrictlyUsesMatchingResourceNodesAndCombatStrictlyUsesBiomeEnemies() {
        val batchId = "strict-batch-99"
        for (biome in HexBiome.wildBiomes) {
            val resolver = StepResolver(random = Random(777 + biome.ordinal))
            val hex = ExploredHex(
                tribeId = "tribe-1",
                coordinate = HexCoordinate(2, biome.ordinal),
                biome = biome,
                tier = 2,
            )
            val result = resolver.resolve(
                stepDelta = 2_000L,
                hex = hex,
                player = testPlayer(),
                encounterBatchId = batchId,
            )

            assertTrue(result.encounters.isNotEmpty())
            val ids = result.encounters.map { it.id }
            assertEquals(ids.size, ids.toSet().size, "Encounter IDs must be unique within a batch")
            assertTrue(ids.all { it.startsWith("$batchId-") })

            val biomeEnemyKeys = EnemyCatalog.monstersForBiome(biome).map { it.sprite.resourceKey }.toSet()
            assertTrue(biomeEnemyKeys.isNotEmpty())

            result.encounters.forEach { encounter ->
                when (encounter.kind) {
                    EncounterKind.HARVEST -> {
                        assertTrue(encounter.targetSpriteKey.startsWith("node_"))
                        val node = assertNotNull(
                            ResourceNodeCatalog.bySpriteKey(encounter.targetSpriteKey),
                            "HARVEST must reference ResourceNodeCatalog, got ${encounter.targetSpriteKey}",
                        )
                        assertNull(
                            EnemyCatalog.bySpriteKey(encounter.targetSpriteKey),
                            "HARVEST must never reference EnemyCatalog",
                        )
                        assertEquals(node.primaryItem.dbKey, encounter.lootItemKey)
                        assertTrue(encounter.lootQuantity > 0)
                        assertEquals(0, encounter.damageDealt)
                        val expectedSkill = when (node.primaryItem) {
                            ItemKey.OAK_WOOD -> SkillType.WOODCUTTING.dbKey
                            ItemKey.RIVER_STONE -> SkillType.MINING.dbKey
                            ItemKey.SUNBERRY -> SkillType.HERBALISM.dbKey
                            ItemKey.SCOUTING_POINTS -> SkillType.WOODCUTTING.dbKey
                        }
                        assertEquals(expectedSkill, encounter.skillKey)
                    }

                    EncounterKind.COMBAT -> {
                        assertTrue(encounter.targetSpriteKey.startsWith("enemy_"))
                        assertTrue(
                            encounter.targetSpriteKey in biomeEnemyKeys,
                            "COMBAT target ${encounter.targetSpriteKey} must belong to $biome",
                        )
                        assertNull(
                            ResourceNodeCatalog.bySpriteKey(encounter.targetSpriteKey),
                            "COMBAT must never reference ResourceNodeCatalog",
                        )
                        assertEquals(SkillType.COMBAT.dbKey, encounter.skillKey)
                        assertTrue(encounter.damageDealt > 0)
                        if (encounter.xpGained > 0) {
                            assertNotNull(encounter.lootItemKey)
                            assertTrue(encounter.lootQuantity > 0)
                        } else {
                            assertNull(encounter.lootItemKey)
                            assertEquals(0, encounter.lootQuantity)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun encounterQueueCapsLargeBatchesToFinalThreeAndDequeuesFifo() {
        fun sampleEncounter(idx: Int) = AdventureEncounter(
            id = "enc-$idx",
            kind = EncounterKind.HARVEST,
            targetSpriteKey = ResourceNodeCatalog.OakTree.sprite.resourceKey,
            targetDisplayName = ResourceNodeCatalog.OakTree.displayName,
            xpGained = 15,
            skillKey = SkillType.WOODCUTTING.dbKey,
            lootItemKey = ItemKey.OAK_WOOD.dbKey,
            lootQuantity = 1,
        )

        val smallBatch = (1..5).map(::sampleEncounter)
        assertFalse(AdventureEncounterQueue.isLargeBatch(smallBatch))
        assertEquals(smallBatch, AdventureEncounterQueue.selectForPlayback(smallBatch))

        val largeBatch = (1..12).map(::sampleEncounter)
        assertTrue(AdventureEncounterQueue.isLargeBatch(largeBatch))
        assertEquals(
            listOf("enc-10", "enc-11", "enc-12"),
            AdventureEncounterQueue.selectForPlayback(largeBatch).map { it.id },
        )

        val queued = AdventureEncounterQueue.enqueue(
            existingQueue = listOf(sampleEncounter(1), sampleEncounter(2)),
            resolvedEncounters = largeBatch,
        )
        assertEquals(
            listOf("enc-1", "enc-2", "enc-10", "enc-11", "enc-12"),
            queued.map { it.id },
        )

        val deduped = AdventureEncounterQueue.enqueue(
            existingQueue = queued,
            resolvedEncounters = listOf(sampleEncounter(10), sampleEncounter(13)),
        )
        assertEquals(
            listOf("enc-1", "enc-2", "enc-10", "enc-11", "enc-12", "enc-13"),
            deduped.map { it.id },
        )

        val afterConsume = AdventureEncounterQueue.dequeue(deduped, "enc-1")
        assertEquals(
            listOf("enc-2", "enc-10", "enc-11", "enc-12", "enc-13"),
            afterConsume.map { it.id },
        )
    }
}
