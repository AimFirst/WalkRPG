package com.aimfirststudios.walkrpg.domain.model

import com.kinhearth.domain.catalog.BuildingType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TribeMemberRole {
    @SerialName("leader")
    LEADER,

    @SerialName("member")
    MEMBER,
}

data class Tribe(
    val id: String,
    val name: String,
    val inviteCode: String,
)

data class TribeMembership(
    val tribeId: String,
    val playerId: String,
    val role: TribeMemberRole,
    val contributedScoutingSteps: Long,
)

data class TribeBuilding(
    val tribeId: String,
    val buildingType: BuildingType,
    val level: Int,
)

data class TribeBuildingsMap(
    val buildings: Map<BuildingType, TribeBuilding> = emptyMap(),
) {
    fun levelOf(type: BuildingType): Int = buildings[type]?.level ?: 1

    val totalVillageLevel: Int
        get() = BuildingType.entries.sumOf { levelOf(it) }

    fun withBuildingLevel(tribeId: String, type: BuildingType, newLevel: Int): TribeBuildingsMap =
        copy(
            buildings = buildings + (
                type to TribeBuilding(
                    tribeId = tribeId,
                    buildingType = type,
                    level = newLevel.coerceAtLeast(1),
                )
            )
        )

    companion object {
        fun defaultFor(tribeId: String): TribeBuildingsMap =
            TribeBuildingsMap(
                buildings = BuildingType.entries.associateWith { type ->
                    TribeBuilding(tribeId = tribeId, buildingType = type, level = 1)
                }
            )
    }
}
