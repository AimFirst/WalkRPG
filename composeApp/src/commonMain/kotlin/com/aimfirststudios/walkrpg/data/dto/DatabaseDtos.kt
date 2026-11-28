package com.aimfirststudios.walkrpg.data.dto

import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeBuilding
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.SkillType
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
data class PlayerSkillDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("skill_key") val skillKey: String,
    val level: Int = 1,
    val xp: Long = 0L,
) {
    fun toDomain(): PlayerSkill? {
        val type = SkillType.fromDbKey(skillKey) ?: return null
        return PlayerSkill(
            playerId = playerId,
            skillType = type,
            level = level,
            xp = xp,
        )
    }
}

@Serializable
data class PlayerEquipmentDto(
    @SerialName("player_id") val playerId: String,
    val slot: String,
    @SerialName("item_key") val itemKey: String,
    @SerialName("enhance_level") val enhanceLevel: Int = 1,
    @SerialName("equipped_at") val equippedAt: String? = null,
) {
    fun toDomain(): EquippedItem? {
        val parsedSlot = EquipmentSlot.fromDbKey(slot) ?: return null
        return EquippedItem(
            playerId = playerId,
            slot = parsedSlot,
            itemKey = itemKey,
            enhanceLevel = enhanceLevel,
        )
    }
}

@Serializable
data class PlayerEquipmentUpsertDto(
    @SerialName("player_id") val playerId: String,
    val slot: String,
    @SerialName("item_key") val itemKey: String,
    @SerialName("enhance_level") val enhanceLevel: Int = 1,
)

@Serializable
data class TribeDto(
    val id: String,
    val name: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toDomain(): Tribe = Tribe(
        id = id,
        name = name,
        inviteCode = inviteCode,
    )
}

@Serializable
data class TribeInsertDto(
    val name: String,
    @SerialName("invite_code") val inviteCode: String,
)

@Serializable
data class TribeBuildingDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("building_key") val buildingKey: String,
    val level: Int = 1,
    @SerialName("upgraded_at") val upgradedAt: String? = null,
) {
    fun toDomain(): TribeBuilding? {
        val type = BuildingType.fromDbKey(buildingKey) ?: return null
        return TribeBuilding(
            tribeId = tribeId,
            buildingType = type,
            level = level,
        )
    }
}

@Serializable
data class TribeBuildingUpsertDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("building_key") val buildingKey: String,
    val level: Int = 1,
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
data class CraftingJobDto(
    val id: String,
    @SerialName("player_id") val playerId: String,
    @SerialName("recipe_key") val recipeKey: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("finishes_at") val finishesAt: String,
    val claimed: Boolean = false,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): CraftingJob {
        val startMillis = runCatching { Instant.parse(startedAt).toEpochMilliseconds() }.getOrDefault(0L)
        val finishMillis = runCatching { Instant.parse(finishesAt).toEpochMilliseconds() }.getOrDefault(startMillis)
        return CraftingJob(
            id = id,
            playerId = playerId,
            recipeKey = recipeKey,
            startedAtEpochMillis = startMillis,
            finishesAtEpochMillis = finishMillis,
            claimed = claimed,
        )
    }
}

@Serializable
data class CraftingJobInsertDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("recipe_key") val recipeKey: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("finishes_at") val finishesAt: String,
    val claimed: Boolean = false,
)

@Serializable
data class CraftingJobClaimUpdateDto(
    val claimed: Boolean = true,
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

@Serializable
data class UpgradeTribeBuildingParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_building_key") val buildingKey: String,
    @SerialName("p_wood_cost") val woodCost: Long,
    @SerialName("p_stone_cost") val stoneCost: Long,
    @SerialName("p_berry_cost") val berryCost: Long,
)

fun List<PlayerInventoryRowDto>.toPlayerInventoryMap(): InventoryMap {
    val mapped = mutableMapOf<String, Long>()
    for (row in this) {
        mapped[row.itemKey] = row.quantity
    }
    return InventoryMap(mapped)
}

fun List<TribeInventoryRowDto>.toTribeInventoryMap(): InventoryMap {
    val mapped = mutableMapOf<String, Long>()
    for (row in this) {
        mapped[row.itemKey] = row.quantity
    }
    return InventoryMap(mapped)
}

fun List<PlayerSkillDto>.toPlayerSkillsMap(playerId: String): PlayerSkillsMap {
    val mapped = mutableMapOf<SkillType, PlayerSkill>()
    for (row in this) {
        val domain = row.toDomain() ?: continue
        mapped[domain.skillType] = domain
    }
    for (skillType in SkillType.entries) {
        if (!mapped.containsKey(skillType)) {
            mapped[skillType] = PlayerSkill(playerId = playerId, skillType = skillType, level = 1, xp = 0L)
        }
    }
    return PlayerSkillsMap(mapped)
}

fun List<PlayerEquipmentDto>.toPlayerLoadout(): PlayerLoadout {
    val mapped = mutableMapOf<EquipmentSlot, EquippedItem>()
    for (row in this) {
        val domain = row.toDomain() ?: continue
        mapped[domain.slot] = domain
    }
    return PlayerLoadout(mapped)
}

fun List<TribeBuildingDto>.toTribeBuildingsMap(tribeId: String): TribeBuildingsMap {
    val mapped = mutableMapOf<BuildingType, TribeBuilding>()
    for (row in this) {
        val domain = row.toDomain() ?: continue
        mapped[domain.buildingType] = domain
    }
    for (type in BuildingType.entries) {
        if (!mapped.containsKey(type)) {
            mapped[type] = TribeBuilding(tribeId = tribeId, buildingType = type, level = 1)
        }
    }
    return TribeBuildingsMap(mapped)
}
