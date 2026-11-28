package com.aimfirststudios.walkrpg.data.dto

import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlayerDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val level: Int = 1,
    val xp: Long = 0L,
    @SerialName("last_step_sync_at") val lastStepSyncAt: String,
    @SerialName("boots_tier") val bootsTier: Int = 1,
    @SerialName("weapon_tier") val weaponTier: Int = 1,
    @SerialName("created_at") val createdAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): Player {
        val syncMillis = runCatching { Instant.parse(lastStepSyncAt).toEpochMilliseconds() }
            .getOrDefault(0L)
        return Player(
            id = id,
            userId = userId,
            displayName = displayName,
            level = level,
            xp = xp,
            lastStepSyncEpochMillis = syncMillis,
            bootsTier = bootsTier,
            weaponTier = weaponTier,
        )
    }
}

@Serializable
data class PlayerInsertDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
)

@Serializable
data class PlayerStepSyncUpdateDto(
    val level: Int,
    val xp: Long,
    @SerialName("last_step_sync_at") val lastStepSyncAt: String,
)

@Serializable
data class PlayerGearUpdateDto(
    @SerialName("boots_tier") val bootsTier: Int,
    @SerialName("weapon_tier") val weaponTier: Int,
)

@Serializable
data class TribeDto(
    val id: String,
    val name: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("citadel_tier") val citadelTier: Int = 1,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toDomain(): Tribe = Tribe(
        id = id,
        name = name,
        inviteCode = inviteCode,
        citadelTier = citadelTier,
    )
}

@Serializable
data class TribeInsertDto(
    val name: String,
    @SerialName("invite_code") val inviteCode: String,
)

@Serializable
data class TribeMemberDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("player_id") val playerId: String,
    val role: TribeMemberRole = TribeMemberRole.MEMBER,
    @SerialName("contributed_scouting_steps") val contributedScoutingSteps: Long = 0L,
    @SerialName("joined_at") val joinedAt: String? = null,
) {
    fun toDomain(): TribeMembership = TribeMembership(
        tribeId = tribeId,
        playerId = playerId,
        role = role,
        contributedScoutingSteps = contributedScoutingSteps,
    )
}

@Serializable
data class TribeMemberInsertDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("player_id") val playerId: String,
    val role: TribeMemberRole,
)

@Serializable
data class TribeMemberStepsUpdateDto(
    @SerialName("contributed_scouting_steps") val contributedScoutingSteps: Long,
)

@Serializable
data class PlayerInventoryRowDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("item_key") val itemKey: String,
    val quantity: Long = 0L,
)

@Serializable
data class TribeInventoryRowDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("item_key") val itemKey: String,
    val quantity: Long = 0L,
)

@Serializable
data class PetDto(
    val id: String,
    @SerialName("origin_tribe_id") val originTribeId: String,
    val name: String,
    val species: String,
    val stage: PetStage = PetStage.EGG,
    @SerialName("bond_xp") val bondXp: Long = 0L,
    @SerialName("hatch_steps_remaining") val hatchStepsRemaining: Int = 2000,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toDomain(): Pet = Pet(
        id = id,
        originTribeId = originTribeId,
        name = name,
        species = species,
        stage = stage,
        bondXp = bondXp,
        hatchStepsRemaining = hatchStepsRemaining,
    )
}

@Serializable
data class PetInsertDto(
    @SerialName("origin_tribe_id") val originTribeId: String,
    val name: String,
    val species: String,
    val stage: PetStage = PetStage.EGG,
    @SerialName("bond_xp") val bondXp: Long = 0L,
    @SerialName("hatch_steps_remaining") val hatchStepsRemaining: Int = 2000,
)

@Serializable
data class PetProgressUpdateDto(
    val name: String,
    val stage: PetStage,
    @SerialName("bond_xp") val bondXp: Long,
    @SerialName("hatch_steps_remaining") val hatchStepsRemaining: Int,
)

@Serializable
data class PetCustodyDto(
    @SerialName("pet_id") val petId: String,
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("custodian_player_id") val custodianPlayerId: String? = null,
    val role: PetCustodyRole = PetCustodyRole.SANCTUARY,
    @SerialName("assigned_at") val assignedAt: String? = null,
) {
    fun toDomain(): PetCustody = PetCustody(
        petId = petId,
        tribeId = tribeId,
        custodianPlayerId = custodianPlayerId,
        role = role,
    )
}

@Serializable
data class PetCustodyInsertDto(
    @SerialName("pet_id") val petId: String,
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("custodian_player_id") val custodianPlayerId: String? = null,
    val role: PetCustodyRole = PetCustodyRole.SANCTUARY,
)

@Serializable
data class PetCustodyReturnDto(
    @SerialName("custodian_player_id") val custodianPlayerId: String? = null,
    val role: PetCustodyRole = PetCustodyRole.SANCTUARY,
)

@Serializable
data class DonateToTribeParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_item_key") val itemKey: String,
    @SerialName("p_amount") val amount: Long,
)

@Serializable
data class SetActivePartnerPetParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_pet_id") val petId: String,
)

fun List<PlayerInventoryRowDto>.toPlayerInventoryMap(): InventoryMap {
    val mapped = mutableMapOf<ItemKey, Long>()
    for (row in this) {
        val key = ItemKey.fromDbKey(row.itemKey) ?: continue
        mapped[key] = row.quantity
    }
    return InventoryMap(mapped)
}

fun List<TribeInventoryRowDto>.toTribeInventoryMap(): InventoryMap {
    val mapped = mutableMapOf<ItemKey, Long>()
    for (row in this) {
        val key = ItemKey.fromDbKey(row.itemKey) ?: continue
        mapped[key] = row.quantity
    }
    return InventoryMap(mapped)
}
