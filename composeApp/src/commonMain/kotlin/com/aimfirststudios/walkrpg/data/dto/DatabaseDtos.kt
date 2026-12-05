package com.aimfirststudios.walkrpg.data.dto

import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.HeroCustomizationPalette
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerArenaProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuilding
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeDailyQuest
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribeGift
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.AchievementTier
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.DailyChallengeSlot
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.SkillType
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

private val adventureSummaryJson = Json { ignoreUnknownKeys = true }

@Serializable
data class PlayerDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val level: Int = 1,
    val xp: Long = 0L,
    @SerialName("last_step_sync_at") val lastStepSyncAt: String,
    @SerialName("overdrive_steps_remaining") val overdriveStepsRemaining: Int = 0,
    @SerialName("combat_gambit") val combatGambit: CombatGambit = CombatGambit.DEFAULT,
    @SerialName("active_hex_q") val activeHexQ: Int = 1,
    @SerialName("active_hex_r") val activeHexR: Int = 0,
    @SerialName("campfire_stamina") val campfireStamina: Int = 100,
    @SerialName("stamina_updated_at") val staminaUpdatedAt: String? = null,
    @SerialName("stamina_step_remainder") val staminaStepRemainder: Int = 0,
    @SerialName("arena_progress") val arenaProgress: JsonElement? = null,
    @SerialName("last_adventure_summary") val lastAdventureSummary: JsonElement? = null,
    @SerialName("hero_body_type") val heroBodyType: String = "boy",
    @SerialName("hero_accent_hex") val heroAccentHex: String = HeroCustomizationPalette.DEFAULT_ACCENT_HEX,
    @SerialName("created_at") val createdAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): Player {
        val syncMillis = runCatching { Instant.parse(lastStepSyncAt).toEpochMilliseconds() }
            .getOrDefault(0L)
        val staminaMillis = staminaUpdatedAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(syncMillis)
        } ?: syncMillis
        val parsedArena = arenaProgress?.let { raw ->
            runCatching { adventureSummaryJson.decodeFromJsonElement<PlayerArenaProgress>(raw) }.getOrNull()
        } ?: PlayerArenaProgress()
        val parsedSummary = lastAdventureSummary?.let { raw ->
            runCatching { adventureSummaryJson.decodeFromJsonElement<AdventureSummary>(raw) }.getOrNull()
        }
        return Player(
            id = id,
            userId = userId,
            displayName = displayName,
            level = level,
            xp = xp,
            lastStepSyncEpochMillis = syncMillis,
            overdriveStepsRemaining = overdriveStepsRemaining.coerceAtLeast(0),
            combatGambit = combatGambit.sanitized(),
            activeHexCoordinate = HexCoordinate(q = activeHexQ, r = activeHexR),
            campfireStamina = campfireStamina.coerceAtLeast(0),
            staminaUpdatedAtEpochMillis = staminaMillis,
            staminaStepRemainder = staminaStepRemainder.coerceAtLeast(0),
            arenaProgress = parsedArena,
            lastAdventureSummary = parsedSummary,
            heroBodyType = HeroBodyType.fromDbKey(heroBodyType),
            heroAccentHex = HeroCustomizationPalette.sanitizeAccentHex(heroAccentHex),
        )
    }
}

@Serializable
data class PlayerCombatGambitUpdateDto(
    @SerialName("combat_gambit") val combatGambit: CombatGambit,
)

@Serializable
data class PlayerHeroCustomizationUpdateDto(
    @SerialName("hero_body_type") val heroBodyType: String,
    @SerialName("hero_accent_hex") val heroAccentHex: String,
)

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
    @SerialName("overdrive_steps_remaining") val overdriveStepsRemaining: Int,
    @SerialName("campfire_stamina") val campfireStamina: Int,
    @SerialName("stamina_updated_at") val staminaUpdatedAt: String,
    @SerialName("stamina_step_remainder") val staminaStepRemainder: Int,
)

@Serializable
data class PlayerActiveHexUpdateDto(
    @SerialName("active_hex_q") val activeHexQ: Int,
    @SerialName("active_hex_r") val activeHexR: Int,
)

@Serializable
data class PlayerAdventureSummaryUpdateDto(
    @SerialName("last_adventure_summary") val lastAdventureSummary: AdventureSummary? = null,
)

@Serializable
data class SpendCampfireStaminaParamsDto(
    @SerialName("p_cost") val cost: Int,
    @SerialName("p_max_stamina") val maxStamina: Int,
)

@Serializable
data class PlayerArenaUpdateDto(
    val level: Int,
    val xp: Long,
    @SerialName("arena_progress") val arenaProgress: PlayerArenaProgress,
)

@Serializable
data class AddHexMasteryStepsParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_q") val q: Int,
    @SerialName("p_r") val r: Int,
    @SerialName("p_steps_delta") val stepsDelta: Long,
)

@Serializable
data class HexMasteryUpdateResultDto(
    @SerialName("steps_invested") val stepsInvested: Long = 0L,
    @SerialName("mastery_stars") val masteryStars: Int = 0,
)

@Serializable
data class ConsumeCampfireStewParamsDto(
    @SerialName("p_stew_item_key") val stewItemKey: String = "trailblazers_stew",
    @SerialName("p_restore_amount") val restoreAmount: Int = 50,
)

@Serializable
data class PlayerXpUpdateDto(
    val level: Int,
    val xp: Long,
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
    @SerialName("socketed_runes") val socketedRunes: List<String> = emptyList(),
    @SerialName("equipped_at") val equippedAt: String? = null,
) {
    fun toDomain(): EquippedItem? {
        val parsedSlot = EquipmentSlot.fromDbKey(slot) ?: return null
        return EquippedItem(
            playerId = playerId,
            slot = parsedSlot,
            itemKey = itemKey,
            enhanceLevel = enhanceLevel,
            socketedRuneIds = socketedRunes,
        )
    }
}

@Serializable
data class PlayerEquipmentUpsertDto(
    @SerialName("player_id") val playerId: String,
    val slot: String,
    @SerialName("item_key") val itemKey: String,
    @SerialName("enhance_level") val enhanceLevel: Int = 1,
    @SerialName("socketed_runes") val socketedRunes: List<String> = emptyList(),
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
    val level: Int = 1,
    val rarity: PetRarity = PetRarity.COMMON,
    val traits: List<String> = emptyList(),
    @SerialName("bond_xp") val bondXp: Long = 0L,
    @SerialName("hatch_steps_remaining") val hatchStepsRemaining: Int = 2000,
    @SerialName("is_ascended") val isAscended: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toDomain(): Pet {
        val resolvedSpecies = PetSpeciesCatalog.infoFor(species)
        return Pet(
            id = id,
            originTribeId = originTribeId,
            name = name,
            species = species,
            stage = stage,
            bondXp = bondXp,
            hatchStepsRemaining = hatchStepsRemaining,
            level = level.coerceAtLeast(1),
            rarity = resolvedSpecies.rarity,
            traits = traits,
            isAscended = isAscended,
        )
    }
}

@Serializable
data class PetInsertDto(
    @SerialName("origin_tribe_id") val originTribeId: String,
    val name: String,
    val species: String,
    val stage: PetStage = PetStage.EGG,
    val level: Int = 1,
    val rarity: PetRarity = PetRarity.COMMON,
    val traits: List<String> = emptyList(),
    @SerialName("bond_xp") val bondXp: Long = 0L,
    @SerialName("hatch_steps_remaining") val hatchStepsRemaining: Int = 2000,
)

@Serializable
data class PetProgressUpdateDto(
    val name: String,
    val stage: PetStage,
    val level: Int,
    val traits: List<String>,
    @SerialName("bond_xp") val bondXp: Long,
    @SerialName("hatch_steps_remaining") val hatchStepsRemaining: Int,
    @SerialName("is_ascended") val isAscended: Boolean = false,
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
    @SerialName("p_ore_cost") val oreCost: Long = 0L,
    @SerialName("p_berry_cost") val berryCost: Long = 0L,
    @SerialName("p_starlight_shard_cost") val starlightShardCost: Long = 0L,
)

@Serializable
data class CampForagingPetParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_pet_id") val petId: String,
)

@Serializable
data class ExploredHexDto(
    @SerialName("tribe_id") val tribeId: String,
    val q: Int,
    val r: Int,
    @SerialName("biome_key") val biomeKey: String,
    val tier: Int = 1,
    @SerialName("unlocked_by_player_id") val unlockedByPlayerId: String? = null,
    @SerialName("unlocked_at") val unlockedAt: String? = null,
    @SerialName("steps_invested") val stepsInvested: Long = 0L,
    @SerialName("mastery_stars") val masteryStars: Int = 0,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): ExploredHex? {
        val biome = HexBiome.fromDbKey(biomeKey) ?: return null
        val unlockedMillis = unlockedAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(0L)
        } ?: 0L
        return ExploredHex(
            tribeId = tribeId,
            coordinate = HexCoordinate(q = q, r = r),
            biome = biome,
            tier = tier,
            unlockedByPlayerId = unlockedByPlayerId,
            unlockedAtEpochMillis = unlockedMillis,
            stepsInvested = stepsInvested.coerceAtLeast(0L),
            masteryStars = masteryStars.coerceIn(0, 3),
        )
    }
}

@Serializable
data class ExploredHexUpsertDto(
    @SerialName("tribe_id") val tribeId: String,
    val q: Int,
    val r: Int,
    @SerialName("biome_key") val biomeKey: String,
    val tier: Int = 1,
)

@Serializable
data class UnlockTribeHexParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_q") val q: Int,
    @SerialName("p_r") val r: Int,
    @SerialName("p_biome_key") val biomeKey: String,
    @SerialName("p_tier") val tier: Int,
    @SerialName("p_scouting_cost") val scoutingCost: Long,
)

@Serializable
data class PetRenameUpdateDto(
    val name: String,
)

@Serializable
data class PetCustodyRoleUpdateDto(
    @SerialName("custodian_player_id") val custodianPlayerId: String? = null,
    val role: PetCustodyRole,
)

@Serializable
data class PetExpeditionDto(
    val id: String,
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("dispatched_by_player_id") val dispatchedByPlayerId: String,
    @SerialName("target_q") val targetQ: Int,
    @SerialName("target_r") val targetR: Int,
    @SerialName("started_at") val startedAt: String,
    @SerialName("finishes_at") val finishesAt: String,
    val claimed: Boolean = false,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): PetExpedition {
        val startMillis = runCatching { Instant.parse(startedAt).toEpochMilliseconds() }.getOrDefault(0L)
        val finishMillis = runCatching { Instant.parse(finishesAt).toEpochMilliseconds() }.getOrDefault(startMillis)
        return PetExpedition(
            id = id,
            tribeId = tribeId,
            petId = petId,
            dispatchedByPlayerId = dispatchedByPlayerId,
            targetCoordinate = HexCoordinate(q = targetQ, r = targetR),
            startedAtEpochMillis = startMillis,
            finishesAtEpochMillis = finishMillis,
            claimed = claimed,
        )
    }
}

@Serializable
data class PetExpeditionInsertDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("dispatched_by_player_id") val dispatchedByPlayerId: String,
    @SerialName("target_q") val targetQ: Int,
    @SerialName("target_r") val targetR: Int,
    @SerialName("started_at") val startedAt: String,
    @SerialName("finishes_at") val finishesAt: String,
    val claimed: Boolean = false,
)

@Serializable
data class PetExpeditionClaimUpdateDto(
    val claimed: Boolean = true,
)

@Serializable
data class TribeActivityLogDto(
    val id: String,
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("actor_player_id") val actorPlayerId: String? = null,
    @SerialName("event_type") val eventType: String,
    val summary: String,
    @SerialName("created_at") val createdAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): TribeActivityEvent {
        val createdMillis = createdAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(0L)
        } ?: 0L
        return TribeActivityEvent(
            id = id,
            tribeId = tribeId,
            actorPlayerId = actorPlayerId,
            eventType = eventType,
            summary = summary,
            createdAtEpochMillis = createdMillis,
        )
    }
}

@Serializable
data class TribeActivityLogInsertDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("actor_player_id") val actorPlayerId: String? = null,
    @SerialName("event_type") val eventType: String,
    val summary: String,
)

@Serializable
data class TribeWorldBossDto(
    val id: String,
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("boss_key") val bossKey: String,
    @SerialName("boss_name") val bossName: String,
    val tier: Int = 1,
    @SerialName("max_hp") val maxHp: Long,
    @SerialName("current_hp") val currentHp: Long,
    @SerialName("week_starts_at") val weekStartsAt: String,
    @SerialName("week_ends_at") val weekEndsAt: String,
    val defeated: Boolean = false,
    @SerialName("reward_claimed_by") val rewardClaimedBy: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): TribeWorldBoss {
        val startMillis = runCatching { Instant.parse(weekStartsAt).toEpochMilliseconds() }.getOrDefault(0L)
        val endMillis = runCatching { Instant.parse(weekEndsAt).toEpochMilliseconds() }.getOrDefault(startMillis)
        return TribeWorldBoss(
            id = id,
            tribeId = tribeId,
            bossKey = bossKey,
            bossName = bossName,
            tier = tier,
            maxHp = maxHp,
            currentHp = currentHp,
            weekStartsAtEpochMillis = startMillis,
            weekEndsAtEpochMillis = endMillis,
            defeated = defeated,
            rewardClaimedBy = rewardClaimedBy,
        )
    }
}

@Serializable
data class TribeWorldBossInsertDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("boss_key") val bossKey: String,
    @SerialName("boss_name") val bossName: String,
    val tier: Int,
    @SerialName("max_hp") val maxHp: Long,
    @SerialName("current_hp") val currentHp: Long,
    @SerialName("week_starts_at") val weekStartsAt: String,
    @SerialName("week_ends_at") val weekEndsAt: String,
    val defeated: Boolean = false,
)

@Serializable
data class DealBossDamageParamsDto(
    @SerialName("p_boss_id") val bossId: String,
    @SerialName("p_damage") val damage: Long,
)

@Serializable
data class ClaimBossRewardParamsDto(
    @SerialName("p_boss_id") val bossId: String,
)

@Serializable
data class FuseTribePetsParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_pet_a_id") val petAId: String,
    @SerialName("p_pet_b_id") val petBId: String,
    @SerialName("p_new_name") val newName: String,
    @SerialName("p_result_species") val resultSpecies: String,
    @SerialName("p_result_rarity") val resultRarity: String,
    @SerialName("p_inherited_traits") val inheritedTraits: List<String>,
    @SerialName("p_starlight_shard_cost") val starlightShardCost: Long = 0L,
    @SerialName("p_essence_item_key") val essenceItemKey: String? = null,
    @SerialName("p_essence_cost") val essenceCost: Long = 0L,
)

@Serializable
data class TribeFusionCodexDto(
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("result_species") val resultSpecies: String,
    @SerialName("parent_a_species") val parentASpecies: String,
    @SerialName("parent_b_species") val parentBSpecies: String,
    @SerialName("discovered_by_player_id") val discoveredByPlayerId: String? = null,
    @SerialName("discovered_at") val discoveredAt: String? = null,
    @SerialName("ascended_discovered") val ascendedDiscovered: Boolean = false,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): TribeFusionCodexEntry {
        val millis = discoveredAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(0L)
        } ?: 0L
        return TribeFusionCodexEntry(
            tribeId = tribeId,
            resultSpecies = resultSpecies,
            parentASpecies = parentASpecies,
            parentBSpecies = parentBSpecies,
            discoveredByPlayerId = discoveredByPlayerId,
            discoveredAtEpochMillis = millis,
            ascendedDiscovered = ascendedDiscovered,
        )
    }
}

@Serializable
data class AscendTribePetParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_pet_id") val petId: String,
    @SerialName("p_essence_key") val essenceKey: String,
    @SerialName("p_essence_cost") val essenceCost: Int,
    @SerialName("p_shard_cost") val shardCost: Int,
    @SerialName("p_new_traits") val newTraits: List<String>,
)

@Serializable
data class SetEquipmentRunesParamsDto(
    @SerialName("p_slot") val slot: String,
    @SerialName("p_socketed_runes") val socketedRunes: List<String>,
    @SerialName("p_consumed_rune_key") val consumedRuneKey: String? = null,
    @SerialName("p_refunded_rune_key") val refundedRuneKey: String? = null,
)

@Serializable
data class PlayerHomesteadDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("cabin_tier") val cabinTier: Int = 1,
    @SerialName("achievement_points") val achievementPoints: Int = 0,
    @SerialName("cozy_bed_level") val cozyBedLevel: Int = 1,
    @SerialName("alchemist_shelf_level") val alchemistShelfLevel: Int = 1,
    @SerialName("explorers_desk_level") val explorersDeskLevel: Int = 1,
    @SerialName("pet_cushion_level") val petCushionLevel: Int = 1,
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): PlayerHomestead {
        val updatedMillis = updatedAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(0L)
        } ?: 0L
        return PlayerHomestead(
            playerId = playerId,
            cabinTier = cabinTier.coerceIn(1, 5),
            achievementPoints = achievementPoints.coerceAtLeast(0),
            cozyBedLevel = cozyBedLevel.coerceIn(1, 5),
            alchemistShelfLevel = alchemistShelfLevel.coerceIn(1, 5),
            explorersDeskLevel = explorersDeskLevel.coerceIn(1, 5),
            petCushionLevel = petCushionLevel.coerceIn(1, 5),
            updatedAtEpochMillis = updatedMillis,
        )
    }
}

@Serializable
data class PlayerHomesteadUpsertDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("cabin_tier") val cabinTier: Int,
    @SerialName("achievement_points") val achievementPoints: Int = 0,
    @SerialName("cozy_bed_level") val cozyBedLevel: Int = 1,
    @SerialName("alchemist_shelf_level") val alchemistShelfLevel: Int = 1,
    @SerialName("explorers_desk_level") val explorersDeskLevel: Int = 1,
    @SerialName("pet_cushion_level") val petCushionLevel: Int = 1,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class PlayerHomesteadPointsUpdateDto(
    @SerialName("achievement_points") val achievementPoints: Int,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class UpgradeHomesteadFurnitureParamsDto(
    @SerialName("p_furniture_key") val furnitureKey: String,
    @SerialName("p_point_cost") val pointCost: Int,
)

@Serializable
data class PlayerOnboardingProgressDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("current_step_index") val currentStepIndex: Int = 1,
    @SerialName("step_progress") val stepProgress: Long = 0L,
    val completed: Boolean = false,
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): PlayerOnboardingProgress {
        val updatedMillis = updatedAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(0L)
        } ?: 0L
        return PlayerOnboardingProgress(
            playerId = playerId,
            currentStepIndex = currentStepIndex.coerceAtLeast(1),
            stepProgress = stepProgress.coerceAtLeast(0L),
            completed = completed,
            updatedAtEpochMillis = updatedMillis,
        )
    }
}

@Serializable
data class PlayerOnboardingProgressUpsertDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("current_step_index") val currentStepIndex: Int,
    @SerialName("step_progress") val stepProgress: Long,
    val completed: Boolean,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class PlayerDailyChallengeDto(
    val id: String,
    @SerialName("player_id") val playerId: String,
    @SerialName("challenge_date") val challengeDate: String,
    val slot: Int,
    @SerialName("challenge_key") val challengeKey: String,
    val progress: Long = 0L,
    val target: Long,
    val claimed: Boolean = false,
) {
    fun toDomain(): PlayerDailyChallenge? {
        val parsedSlot = DailyChallengeSlot.fromSlotNumber(slot) ?: return null
        return PlayerDailyChallenge(
            id = id,
            playerId = playerId,
            challengeDate = challengeDate,
            slot = parsedSlot,
            challengeKey = challengeKey,
            progress = progress.coerceAtLeast(0L),
            target = target.coerceAtLeast(1L),
            claimed = claimed,
        )
    }
}

@Serializable
data class PlayerDailyChallengeUpsertDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("challenge_date") val challengeDate: String,
    val slot: Int,
    @SerialName("challenge_key") val challengeKey: String,
    val progress: Long,
    val target: Long,
    val claimed: Boolean = false,
)

@Serializable
data class PlayerDailyChallengeClaimUpdateDto(
    val claimed: Boolean = true,
)

@Serializable
data class PlayerDailyChestClaimDto(
    @SerialName("player_id") val playerId: String,
    @SerialName("challenge_date") val challengeDate: String,
    @SerialName("claimed_at") val claimedAt: String? = null,
)

@Serializable
data class AchievementUnlockedDto(
    val id: String,
    val scope: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("achievement_key") val achievementKey: String,
    val tier: Int = 1,
    @SerialName("unlocked_at") val unlockedAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): UnlockedAchievement? {
        val parsedScope = AchievementScope.fromDbKey(scope) ?: return null
        val parsedTier = AchievementTier.fromTierNumber(tier) ?: return null
        val unlockedMillis = unlockedAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(0L)
        } ?: 0L
        return UnlockedAchievement(
            id = id,
            scope = parsedScope,
            ownerId = ownerId,
            achievementKey = achievementKey,
            tier = parsedTier,
            unlockedAtEpochMillis = unlockedMillis,
        )
    }
}

@Serializable
data class AchievementUnlockedInsertDto(
    val scope: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("achievement_key") val achievementKey: String,
    val tier: Int,
)

@Serializable
data class TribeGiftDto(
    val id: String,
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("sender_player_id") val senderPlayerId: String,
    @SerialName("recipient_player_id") val recipientPlayerId: String,
    @SerialName("item_key") val itemKey: String,
    val quantity: Long,
    val message: String = "",
    val claimed: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
) {
    @OptIn(ExperimentalTime::class)
    fun toDomain(): TribeGift {
        val createdMillis = createdAt?.let { raw ->
            runCatching { Instant.parse(raw).toEpochMilliseconds() }.getOrDefault(0L)
        } ?: 0L
        return TribeGift(
            id = id,
            tribeId = tribeId,
            senderPlayerId = senderPlayerId,
            recipientPlayerId = recipientPlayerId,
            itemKey = itemKey,
            quantity = quantity,
            message = message,
            claimed = claimed,
            createdAtEpochMillis = createdMillis,
        )
    }
}

@Serializable
data class SendTribeGiftParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_recipient_id") val recipientId: String,
    @SerialName("p_item_key") val itemKey: String,
    @SerialName("p_quantity") val quantity: Long,
    @SerialName("p_message") val message: String,
)

@Serializable
data class ClaimTribeGiftParamsDto(
    @SerialName("p_gift_id") val giftId: String,
)

@Serializable
data class TribeDailyQuestDto(
    val id: String,
    @SerialName("tribe_id") val tribeId: String,
    @SerialName("quest_date") val questDate: String,
    val slot: Int,
    @SerialName("quest_key") val questKey: String,
    val progress: Long = 0L,
    val target: Long,
    @SerialName("claimed_by_player_ids") val claimedByPlayerIds: List<String> = emptyList(),
) {
    fun toDomain(): TribeDailyQuest = TribeDailyQuest(
        id = id,
        tribeId = tribeId,
        questDate = questDate,
        slot = slot,
        questKey = questKey,
        progress = progress.coerceAtLeast(0L),
        target = target.coerceAtLeast(1L),
        claimedByPlayerIds = claimedByPlayerIds,
    )
}

@Serializable
data class EnsureTribeDailyQuestsParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_quest_date") val questDate: String,
)

@Serializable
data class ContributeTribeDailyQuestParamsDto(
    @SerialName("p_tribe_id") val tribeId: String,
    @SerialName("p_quest_date") val questDate: String,
    @SerialName("p_quest_key") val questKey: String,
    @SerialName("p_delta") val delta: Long,
)

@Serializable
data class ClaimTribeDailyQuestParamsDto(
    @SerialName("p_quest_id") val questId: String,
    @SerialName("p_reward_items") val rewardItems: Map<String, Long>,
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
    val xpSums = mutableMapOf<SkillType, Long>()
    for (row in this) {
        val domain = row.toDomain() ?: continue
        xpSums[domain.skillType] = (xpSums[domain.skillType] ?: 0L) + domain.xp.coerceAtLeast(0L)
    }
    val mapped = mutableMapOf<SkillType, PlayerSkill>()
    for (skillType in SkillType.entries) {
        val totalXp = xpSums[skillType] ?: 0L
        val level = com.kinhearth.domain.catalog.SkillCatalog.levelForTotalXp(totalXp)
        mapped[skillType] = PlayerSkill(
            playerId = playerId,
            skillType = skillType,
            level = level,
            xp = totalXp,
        )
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
