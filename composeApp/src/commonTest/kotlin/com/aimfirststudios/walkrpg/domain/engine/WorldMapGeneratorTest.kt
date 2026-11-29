package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorldMapGeneratorTest {

    @Test
    fun axialDistanceAndNeighborGeometryAreAccurate() {
        val origin = HexCoordinate.ORIGIN
        assertEquals(0, origin.distanceFromOrigin())
        assertEquals(6, origin.neighbors().size)
        assertTrue(origin.neighbors().all { it.distanceFromOrigin() == 1 })
        assertTrue(origin.neighbors().all { origin.isAdjacentTo(it) })

        val ringThree = HexCoordinate(2, 1)
        assertEquals(3, ringThree.distanceFromOrigin())
        assertEquals(3, WorldMapGenerator.tierFor(ringThree))
        assertEquals(1, WorldMapGenerator.tierFor(origin))
    }

    @Test
    fun hexGridMathRoundTripsPixelCoordinatesCleanly() {
        val radius = 54f
        for (q in -4..4) {
            for (r in -4..4) {
                val coord = HexCoordinate(q, r)
                val center = HexGridMath.axialToPixel(coord, radius)
                val recovered = HexGridMath.pixelToAxial(center.x, center.y, radius)
                assertEquals(coord, recovered, "Failed round-trip for $coord")
            }
        }
    }

    @Test
    fun worldGeneratorIsDeterministicPerTribeAndScalesScoutingCost() {
        val tribeId = "tribe-alpha-123"
        val coordA = HexCoordinate(2, -1)
        val coordB = HexCoordinate(-2, 3)

        val preview1 = WorldMapGenerator.previewHex(tribeId, coordA)
        val preview2 = WorldMapGenerator.previewHex(tribeId, coordA)
        assertEquals(preview1, preview2)

        assertEquals(1_000L, WorldMapGenerator.scoutingUnlockCost(1))
        assertEquals(4_000L, WorldMapGenerator.scoutingUnlockCost(2))
        assertEquals(9_000L, WorldMapGenerator.scoutingUnlockCost(3))
        assertEquals(16_000L, WorldMapGenerator.scoutingUnlockCost(4))
        assertEquals(25_000L, WorldMapGenerator.scoutingUnlockCost(5))

        // Different coordinates have deterministic valid wild biomes
        val previewB = WorldMapGenerator.previewHex(tribeId, coordB)
        assertTrue(previewB.biome in HexBiome.wildBiomes)
        assertEquals(coordB.distanceFromOrigin(), previewB.tier)
    }

    @Test
    fun starterHexesAndFrontierGenerationExcludeExploredTiles() {
        val tribeId = "tribe-starter"
        val starters = WorldMapGenerator.starterHexes(tribeId)
        assertEquals(3, starters.size)
        assertEquals(HexBiome.CITADEL, starters.first { it.coordinate == HexCoordinate.ORIGIN }.biome)
        assertEquals(HexBiome.WHISPERING_WOODS, starters.first { it.coordinate == HexCoordinate.STARTER_WOODS }.biome)
        assertEquals(HexBiome.MOSSY_QUARRY, starters.first { it.coordinate == HexCoordinate.STARTER_QUARRY }.biome)

        val exploredCoords = starters.map { it.coordinate }.toSet()
        val frontier = WorldMapGenerator.frontierHexes(tribeId, starters)
        assertTrue(frontier.isNotEmpty())
        assertTrue(frontier.none { it.coordinate in exploredCoords })
        assertTrue(frontier.all { f -> exploredCoords.any { e -> f.coordinate.isAdjacentTo(e) } })
        assertFalse(frontier.any { it.biome == HexBiome.CITADEL })
    }
}
