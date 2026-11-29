package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.ui.geometry.Offset
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.TribeBuilding
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TribeVillageCanvasMathTest {

    @Test
    fun timeOfDayMapsHoursToDaySunsetNight() {
        assertEquals(VillageTimeOfDay.DAY, VillageTimeOfDay.fromHour(7))
        assertEquals(VillageTimeOfDay.DAY, VillageTimeOfDay.fromHour(12))
        assertEquals(VillageTimeOfDay.DAY, VillageTimeOfDay.fromHour(16))

        assertEquals(VillageTimeOfDay.SUNSET, VillageTimeOfDay.fromHour(5))
        assertEquals(VillageTimeOfDay.SUNSET, VillageTimeOfDay.fromHour(6))
        assertEquals(VillageTimeOfDay.SUNSET, VillageTimeOfDay.fromHour(17))
        assertEquals(VillageTimeOfDay.SUNSET, VillageTimeOfDay.fromHour(19))

        assertEquals(VillageTimeOfDay.NIGHT, VillageTimeOfDay.fromHour(20))
        assertEquals(VillageTimeOfDay.NIGHT, VillageTimeOfDay.fromHour(23))
        assertEquals(VillageTimeOfDay.NIGHT, VillageTimeOfDay.fromHour(0))
        assertEquals(VillageTimeOfDay.NIGHT, VillageTimeOfDay.fromHour(4))
    }

    @Test
    fun buildingVisualTierReflectsLevelProgression() {
        assertEquals(BuildingVisualTier.OUTPOST, buildingVisualTier(1))
        assertEquals(BuildingVisualTier.OUTPOST, buildingVisualTier(2))
        assertEquals(BuildingVisualTier.GUILDHALL, buildingVisualTier(3))
        assertEquals(BuildingVisualTier.GUILDHALL, buildingVisualTier(4))
        assertEquals(BuildingVisualTier.CITADEL, buildingVisualTier(5))
        assertEquals(BuildingVisualTier.CITADEL, buildingVisualTier(10))
    }

    @Test
    fun isBuildingUpgradeReadyChecksInventoryAndMaxLevel() {
        val buildings = TribeBuildingsMap.defaultFor("tribe-1").withBuildingLevel(
            tribeId = "tribe-1",
            type = BuildingType.BLACKSMITH,
            newLevel = 1,
        )
        val cost = BuildingCatalog.upgradeCost(BuildingType.BLACKSMITH, 1)

        val insufficient = InventoryMap(
            mapOf(
                ItemKey.OAK_WOOD.dbKey to cost.oakWood - 1L,
                ItemKey.RIVER_STONE.dbKey to cost.riverStone,
                ItemKey.SUNBERRY.dbKey to cost.sunberry,
            )
        )
        assertFalse(isBuildingUpgradeReady(BuildingType.BLACKSMITH, buildings, insufficient))

        val sufficient = InventoryMap(
            mapOf(
                ItemKey.OAK_WOOD.dbKey to cost.oakWood,
                ItemKey.RIVER_STONE.dbKey to cost.riverStone,
                ItemKey.SUNBERRY.dbKey to cost.sunberry,
            )
        )
        assertTrue(isBuildingUpgradeReady(BuildingType.BLACKSMITH, buildings, sufficient))

        val maxedBuildings = TribeBuildingsMap(
            buildings = mapOf(
                BuildingType.BLACKSMITH to TribeBuilding(
                    tribeId = "tribe-1",
                    buildingType = BuildingType.BLACKSMITH,
                    level = BuildingCatalog.MAX_LEVEL,
                )
            )
        )
        val richInventory = InventoryMap(
            mapOf(
                ItemKey.OAK_WOOD.dbKey to 9_999L,
                ItemKey.RIVER_STONE.dbKey to 9_999L,
                ItemKey.SUNBERRY.dbKey to 9_999L,
            )
        )
        assertFalse(isBuildingUpgradeReady(BuildingType.BLACKSMITH, maxedBuildings, richInventory))
    }

    @Test
    fun hitTestVillageDetectsBuildingsHomesteadsCampfireAndPriorityPets() {
        val members = listOf(
            TribeMemberProfile(
                playerId = "p1",
                displayName = "Rowan",
                level = 4,
                role = TribeMemberRole.LEADER,
                contributedScoutingSteps = 1200L,
                homestead = PlayerHomestead(playerId = "p1", cabinTier = 3),
            ),
            TribeMemberProfile(
                playerId = "p2",
                displayName = "Willow",
                level = 2,
                role = TribeMemberRole.MEMBER,
                contributedScoutingSteps = 500L,
                homestead = PlayerHomestead(playerId = "p2", cabinTier = 2),
            ),
        )
        val layout = VillageSceneLayout.compute(
            width = 900f,
            height = 700f,
            currentPlayerId = "p1",
            tribeMembers = members,
        )

        // All 5 buildings hit-test cleanly
        BuildingType.entries.forEach { buildingType ->
            val plot = layout.buildingPlots.getValue(buildingType)
            assertEquals(
                VillageHitTarget.Building(buildingType),
                hitTestVillage(plot, layout, emptyList()),
            )
        }

        // North-ridge homesteads hit-test cleanly
        layout.homesteadPlots.forEach { (member, plot) ->
            assertEquals(
                VillageHitTarget.Homestead(member.playerId),
                hitTestVillage(plot, layout, emptyList()),
            )
        }

        // Campfire hit-tests cleanly
        assertEquals(
            VillageHitTarget.Campfire,
            hitTestVillage(layout.campfireCenter, layout, emptyList()),
        )

        // Sanctuary pet takes priority even if overlapping a building plot
        val pet = Pet(
            id = "pet-1",
            originTribeId = "tribe-1",
            name = "Bramble",
            species = "bramble_pup",
            stage = PetStage.ADOLESCENT,
            bondXp = 100L,
            hatchStepsRemaining = 0,
        )
        val storehousePos = layout.buildingPlots.getValue(BuildingType.STOREHOUSE)
        val hit = hitTestVillage(
            tapOffset = storehousePos,
            layout = layout,
            petPositions = listOf(pet to storehousePos),
        )
        assertEquals(VillageHitTarget.SanctuaryPet(pet), hit)

        // Empty corner ground returns null
        assertNull(hitTestVillage(Offset(5f, 5f), layout, emptyList()))
    }
}
