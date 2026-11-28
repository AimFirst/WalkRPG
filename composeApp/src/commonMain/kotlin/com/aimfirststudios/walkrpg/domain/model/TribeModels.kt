package com.aimfirststudios.walkrpg.domain.model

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
    val citadelTier: Int,
)

data class TribeMembership(
    val tribeId: String,
    val playerId: String,
    val role: TribeMemberRole,
    val contributedScoutingSteps: Long,
)
