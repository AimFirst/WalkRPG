package com.aimfirststudios.walkrpg.data.supabase

import com.aimfirststudios.walkrpg.data.dto.ClaimBossRewardParamsDto
import com.aimfirststudios.walkrpg.data.dto.ClaimTribeGiftParamsDto
import com.aimfirststudios.walkrpg.data.dto.CraftingJobClaimUpdateDto
import com.aimfirststudios.walkrpg.data.dto.CraftingJobDto
import com.aimfirststudios.walkrpg.data.dto.CraftingJobInsertDto
import com.aimfirststudios.walkrpg.data.dto.DealBossDamageParamsDto
import com.aimfirststudios.walkrpg.data.dto.DonateToTribeParamsDto
import com.aimfirststudios.walkrpg.data.dto.ExploredHexDto
import com.aimfirststudios.walkrpg.data.dto.ExploredHexUpsertDto
import com.aimfirststudios.walkrpg.data.dto.FuseTribePetsParamsDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyInsertDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyReturnDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyRoleUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PetDto
import com.aimfirststudios.walkrpg.data.dto.PetExpeditionClaimUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PetExpeditionDto
import com.aimfirststudios.walkrpg.data.dto.PetExpeditionInsertDto
import com.aimfirststudios.walkrpg.data.dto.PetInsertDto
import com.aimfirststudios.walkrpg.data.dto.PetProgressUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PetRenameUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PlayerCombatGambitUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PlayerDto
import com.aimfirststudios.walkrpg.data.dto.PlayerEquipmentDto
import com.aimfirststudios.walkrpg.data.dto.PlayerEquipmentUpsertDto
import com.aimfirststudios.walkrpg.data.dto.PlayerHomesteadDto
import com.aimfirststudios.walkrpg.data.dto.PlayerHomesteadUpsertDto
import com.aimfirststudios.walkrpg.data.dto.PlayerInsertDto
import com.aimfirststudios.walkrpg.data.dto.PlayerInventoryRowDto
import com.aimfirststudios.walkrpg.data.dto.PlayerSkillDto
import com.aimfirststudios.walkrpg.data.dto.PlayerStepSyncUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PlayerXpUpdateDto
import com.aimfirststudios.walkrpg.data.dto.SendTribeGiftParamsDto
import com.aimfirststudios.walkrpg.data.dto.SetActivePartnerPetParamsDto
import com.aimfirststudios.walkrpg.data.dto.TribeActivityLogDto
import com.aimfirststudios.walkrpg.data.dto.TribeActivityLogInsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeBuildingDto
import com.aimfirststudios.walkrpg.data.dto.TribeBuildingUpsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeDto
import com.aimfirststudios.walkrpg.data.dto.TribeFusionCodexDto
import com.aimfirststudios.walkrpg.data.dto.TribeGiftDto
import com.aimfirststudios.walkrpg.data.dto.TribeInsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeInventoryRowDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberInsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberStepsUpdateDto
import com.aimfirststudios.walkrpg.data.dto.TribeWorldBossDto
import com.aimfirststudios.walkrpg.data.dto.TribeWorldBossInsertDto
import com.aimfirststudios.walkrpg.data.dto.UnlockTribeHexParamsDto
import com.aimfirststudios.walkrpg.data.dto.UpgradeTribeBuildingParamsDto
import com.aimfirststudios.walkrpg.data.dto.toPlayerInventoryMap
import com.aimfirststudios.walkrpg.data.dto.toPlayerLoadout
import com.aimfirststudios.walkrpg.data.dto.toPlayerSkillsMap
import com.aimfirststudios.walkrpg.data.dto.toTribeBuildingsMap
import com.aimfirststudios.walkrpg.data.dto.toTribeInventoryMap
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.BossChestReward
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeGift
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.domain.repository.KinhearthRepository
import com.aimfirststudios.walkrpg.domain.repository.KinhearthSnapshot
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTraitCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.WorldBossCatalog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class SupabaseKinhearthRepository(
    private val supabase: SupabaseClient,
) : KinhearthRepository {

    override suspend fun ensurePlayerProfile(
        userId: String,
        fallbackDisplayName: String,
    ): Player {
        val existing = supabase.from("players")
            .select {
                filter {
                    eq("user_id", userId)
                }
            }
            .decodeSingleOrNull<PlayerDto>()

        if (existing != null) {
            return existing.toDomain()
        }

        val cleanName = fallbackDisplayName.trim().ifBlank { "Trailblazer" }
        val inserted = supabase.from("players")
            .insert(PlayerInsertDto(userId = userId, displayName = cleanName)) {
                select()
            }
            .decodeSingle<PlayerDto>()

        return inserted.toDomain()
    }

    private suspend fun ensureAndLoadPlayerSkills(playerId: String): PlayerSkillsMap {
        val existingRows = supabase.from("player_skills")
            .select {
                filter {
                    eq("player_id", playerId)
                }
            }
            .decodeList<PlayerSkillDto>()

        val existingKeys = existingRows.map { it.skillKey }.toSet()
        val missingRows = SkillType.entries
            .filter { it.dbKey !in existingKeys }
            .map { skill ->
                PlayerSkillDto(
                    playerId = playerId,
                    skillKey = skill.dbKey,
                    level = 1,
                    xp = 0L,
                )
            }

        if (missingRows.isNotEmpty()) {
            supabase.from("player_skills")
                .upsert(missingRows) {
                    onConflict = "player_id,skill_key"
                }
        }

        return (existingRows + missingRows).toPlayerSkillsMap(playerId)
    }

    private suspend fun ensureAndLoadTribeBuildings(tribeId: String): TribeBuildingsMap {
        val existingRows = supabase.from("tribe_buildings")
            .select {
                filter {
                    eq("tribe_id", tribeId)
                }
            }
            .decodeList<TribeBuildingDto>()

        val existingKeys = existingRows.map { it.buildingKey }.toSet()
        val missingRows = BuildingType.entries
            .filter { it.dbKey !in existingKeys }
            .map { type ->
                TribeBuildingUpsertDto(
                    tribeId = tribeId,
                    buildingKey = type.dbKey,
                    level = 1,
                )
            }

        if (missingRows.isNotEmpty()) {
            supabase.from("tribe_buildings")
                .upsert(missingRows) {
                    onConflict = "tribe_id,building_key"
                }
        }

        val allDtos = existingRows + missingRows.map {
            TribeBuildingDto(tribeId = it.tribeId, buildingKey = it.buildingKey, level = it.level)
        }
        return allDtos.toTribeBuildingsMap(tribeId)
    }

    override suspend fun loadSnapshot(
        userId: String,
        fallbackDisplayName: String,
        preferredTribeId: String?,
    ): KinhearthSnapshot {
        val player = ensurePlayerProfile(userId, fallbackDisplayName)
        val playerSkills = ensureAndLoadPlayerSkills(player.id)

        val playerLoadout = supabase.from("player_equipment")
            .select {
                filter {
                    eq("player_id", player.id)
                }
            }
            .decodeList<PlayerEquipmentDto>()
            .toPlayerLoadout()

        val activeCraftingJobs = supabase.from("crafting_queue")
            .select {
                filter {
                    eq("player_id", player.id)
                    eq("claimed", false)
                }
            }
            .decodeList<CraftingJobDto>()
            .map { it.toDomain() }
            .sortedBy { it.finishesAtEpochMillis }

        val memberships = supabase.from("tribe_members")
            .select {
                filter {
                    eq("player_id", player.id)
                }
            }
            .decodeList<TribeMemberDto>()
            .map { it.toDomain() }

        val personalRows = supabase.from("player_inventory")
            .select {
                filter {
                    eq("player_id", player.id)
                }
            }
            .decodeList<PlayerInventoryRowDto>()

        if (memberships.isEmpty()) {
            return KinhearthSnapshot(
                player = player,
                playerSkills = playerSkills,
                playerLoadout = playerLoadout,
                memberships = emptyList(),
                tribes = emptyList(),
                activeTribe = null,
                activeMembership = null,
                personalInventory = personalRows.toPlayerInventoryMap(),
                tribeInventory = InventoryMap(),
                tribeBuildings = TribeBuildingsMap(),
                tribePets = emptyList(),
                activeCraftingJobs = activeCraftingJobs,
            )
        }

        val tribeIds = memberships.map { it.tribeId }
        val tribes = supabase.from("tribes")
            .select {
                filter {
                    isIn("id", tribeIds)
                }
            }
            .decodeList<TribeDto>()
            .map { it.toDomain() }

        val activeTribe = tribes.firstOrNull { it.id == preferredTribeId } ?: tribes.firstOrNull()
        val activeMembership = activeTribe?.let { selected ->
            memberships.firstOrNull { it.tribeId == selected.id }
        }

        if (activeTribe == null) {
            return KinhearthSnapshot(
                player = player,
                playerSkills = playerSkills,
                playerLoadout = playerLoadout,
                memberships = memberships,
                tribes = tribes,
                activeTribe = null,
                activeMembership = null,
                personalInventory = personalRows.toPlayerInventoryMap(),
                tribeInventory = InventoryMap(),
                tribeBuildings = TribeBuildingsMap(),
                tribePets = emptyList(),
                activeCraftingJobs = activeCraftingJobs,
            )
        }

        val tribeInventoryRows = supabase.from("tribe_inventory")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                }
            }
            .decodeList<TribeInventoryRowDto>()

        val tribeBuildings = ensureAndLoadTribeBuildings(activeTribe.id)

        val petCustodies = supabase.from("pet_custody")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                }
            }
            .decodeList<PetCustodyDto>()
            .map { it.toDomain() }

        val petsByOrigin = supabase.from("pets")
            .select {
                filter {
                    eq("origin_tribe_id", activeTribe.id)
                }
            }
            .decodeList<PetDto>()
            .map { it.toDomain() }

        val custodyByPetId = petCustodies.associateBy { it.petId }
        val combinedPets = petsByOrigin.map { pet ->
            val custody = custodyByPetId[pet.id] ?: PetCustody(
                petId = pet.id,
                tribeId = activeTribe.id,
                custodianPlayerId = null,
                role = PetCustodyRole.SANCTUARY,
            )
            TribePetWithCustody(pet = pet, custody = custody)
        }

        val exploredHexes = ensureAndLoadExploredHexes(activeTribe.id)

        val activeExpeditions = supabase.from("pet_expeditions")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                    eq("claimed", false)
                }
            }
            .decodeList<PetExpeditionDto>()
            .map { it.toDomain() }
            .sortedBy { it.finishesAtEpochMillis }

        val tribeActivityFeed = supabase.from("tribe_activity_log")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                }
                order("created_at", Order.DESCENDING)
                limit(40)
            }
            .decodeList<TribeActivityLogDto>()
            .map { it.toDomain() }

        val activeWorldBoss = ensureAndLoadActiveWorldBoss(
            tribeId = activeTribe.id,
            exploredHexes = exploredHexes,
        )

        val tribeMemberRows = supabase.from("tribe_members")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                }
            }
            .decodeList<TribeMemberDto>()
            .map { it.toDomain() }

        val memberIds = tribeMemberRows.map { it.playerId }.distinct()
        val memberPlayersById = if (memberIds.isEmpty()) {
            emptyMap()
        } else {
            supabase.from("players")
                .select {
                    filter {
                        isIn("id", memberIds)
                    }
                }
                .decodeList<PlayerDto>()
                .map { it.toDomain() }
                .associateBy { it.id }
        }

        val homesteadsByPlayerId = if (memberIds.isEmpty()) {
            emptyMap()
        } else {
            supabase.from("player_homesteads")
                .select {
                    filter {
                        isIn("player_id", memberIds)
                    }
                }
                .decodeList<PlayerHomesteadDto>()
                .map { it.toDomain() }
                .associateBy { it.playerId }
        }

        val tribeMembers = tribeMemberRows.map { member ->
            val memberPlayer = memberPlayersById[member.playerId]
            val homestead = homesteadsByPlayerId[member.playerId]
                ?: PlayerHomestead(playerId = member.playerId, cabinTier = 1)
            TribeMemberProfile(
                playerId = member.playerId,
                displayName = memberPlayer?.displayName ?: "Trailblazer",
                level = memberPlayer?.level ?: 1,
                role = member.role,
                contributedScoutingSteps = member.contributedScoutingSteps,
                homestead = homestead,
            )
        }
        val playerHomestead = homesteadsByPlayerId[player.id]
            ?: PlayerHomestead(playerId = player.id, cabinTier = 1)

        val tribeGifts = supabase.from("tribe_gifts")
            .select {
                filter {
                    eq("tribe_id", activeTribe.id)
                }
                order("created_at", Order.DESCENDING)
                limit(50)
            }
            .decodeList<TribeGiftDto>()
            .map { it.toDomain() }

        val incomingGifts = tribeGifts.filter { it.recipientPlayerId == player.id && !it.claimed }
        val sentGifts = tribeGifts.filter { it.senderPlayerId == player.id }

        val fusionCodex = runCatching {
            supabase.from("tribe_fusion_codex")
                .select {
                    filter {
                        eq("tribe_id", activeTribe.id)
                    }
                }
                .decodeList<TribeFusionCodexDto>()
                .map { it.toDomain() }
        }.getOrDefault(emptyList())

        return KinhearthSnapshot(
            player = player,
            playerSkills = playerSkills,
            playerLoadout = playerLoadout,
            memberships = memberships,
            tribes = tribes,
            activeTribe = activeTribe,
            activeMembership = activeMembership,
            personalInventory = personalRows.toPlayerInventoryMap(),
            tribeInventory = tribeInventoryRows.toTribeInventoryMap(),
            tribeBuildings = tribeBuildings,
            tribePets = combinedPets,
            activeCraftingJobs = activeCraftingJobs,
            exploredHexes = exploredHexes,
            activeExpeditions = activeExpeditions,
            tribeActivityFeed = tribeActivityFeed,
            activeWorldBoss = activeWorldBoss,
            tribeMembers = tribeMembers,
            playerHomestead = playerHomestead,
            incomingGifts = incomingGifts,
            sentGifts = sentGifts,
            fusionCodex = fusionCodex,
        )
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun ensureAndLoadActiveWorldBoss(
        tribeId: String,
        exploredHexes: List<ExploredHex>,
    ): TribeWorldBoss {
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val (weekStartMillis, weekEndMillis) = WorldBossCatalog.currentWeekWindow(nowMillis)
        val weekStartIso = Instant.fromEpochMilliseconds(weekStartMillis).toString()
        val weekEndIso = Instant.fromEpochMilliseconds(weekEndMillis).toString()

        val existing = supabase.from("tribe_world_bosses")
            .select {
                filter {
                    eq("tribe_id", tribeId)
                    eq("week_starts_at", weekStartIso)
                }
            }
            .decodeSingleOrNull<TribeWorldBossDto>()

        if (existing != null) {
            return existing.toDomain()
        }

        val weekIndex = WorldBossCatalog.weekIndexFor(nowMillis)
        val template = WorldBossCatalog.templateForWeek(weekIndex)
        val tier = WorldBossCatalog.highestUnlockedTier(exploredHexes)
        val scaledHp = WorldBossCatalog.scaledMaxHp(template, tier)

        supabase.from("tribe_world_bosses")
            .upsert(
                TribeWorldBossInsertDto(
                    tribeId = tribeId,
                    bossKey = template.bossKey,
                    bossName = template.bossName,
                    tier = tier,
                    maxHp = scaledHp,
                    currentHp = scaledHp,
                    weekStartsAt = weekStartIso,
                    weekEndsAt = weekEndIso,
                    defeated = false,
                )
            ) {
                onConflict = "tribe_id,week_starts_at"
                ignoreDuplicates = true
            }

        return supabase.from("tribe_world_bosses")
            .select {
                filter {
                    eq("tribe_id", tribeId)
                    eq("week_starts_at", weekStartIso)
                }
            }
            .decodeSingle<TribeWorldBossDto>()
            .toDomain()
    }

    private suspend fun ensureAndLoadExploredHexes(tribeId: String): List<ExploredHex> {
        val existing = supabase.from("explored_hexes")
            .select {
                filter {
                    eq("tribe_id", tribeId)
                }
            }
            .decodeList<ExploredHexDto>()
            .mapNotNull { it.toDomain() }

        val existingCoords = existing.mapTo(mutableSetOf()) { it.coordinate }
        val missingStarters = WorldMapGenerator.starterHexes(tribeId)
            .filter { it.coordinate !in existingCoords }

        if (missingStarters.isEmpty()) {
            return existing
        }

        val upsertRows = missingStarters.map { hex ->
            ExploredHexUpsertDto(
                tribeId = tribeId,
                q = hex.coordinate.q,
                r = hex.coordinate.r,
                biomeKey = hex.biome.dbKey,
                tier = hex.tier,
            )
        }
        supabase.from("explored_hexes")
            .upsert(upsertRows) {
                onConflict = "tribe_id,q,r"
            }

        return supabase.from("explored_hexes")
            .select {
                filter {
                    eq("tribe_id", tribeId)
                }
            }
            .decodeList<ExploredHexDto>()
            .mapNotNull { it.toDomain() }
    }

    override suspend fun createTribeWithStarterEgg(
        player: Player,
        tribeName: String,
    ): Tribe {
        val cleanTribeName = tribeName.trim()
        require(cleanTribeName.isNotBlank()) { "Tribe name cannot be empty." }

        val inviteCode = InviteCodeGenerator.generate()
        val createdTribe = supabase.from("tribes")
            .insert(TribeInsertDto(name = cleanTribeName, inviteCode = inviteCode)) {
                select()
            }
            .decodeSingle<TribeDto>()
            .toDomain()

        // Insert leader membership BEFORE inserting pets/buildings so RLS is_tribe_member() passes
        supabase.from("tribe_members")
            .insert(
                TribeMemberInsertDto(
                    tribeId = createdTribe.id,
                    playerId = player.id,
                    role = TribeMemberRole.LEADER,
                )
            )

        val defaultBuildings = BuildingType.entries.map { type ->
            TribeBuildingUpsertDto(
                tribeId = createdTribe.id,
                buildingKey = type.dbKey,
                level = 1,
            )
        }
        supabase.from("tribe_buildings")
            .upsert(defaultBuildings) {
                onConflict = "tribe_id,building_key"
            }

        val starterSpecies = PetSpeciesCatalog.BramblePup
        val starterEgg = supabase.from("pets")
            .insert(
                PetInsertDto(
                    originTribeId = createdTribe.id,
                    name = "Mystery Egg",
                    species = starterSpecies.speciesKey,
                    stage = PetStage.EGG,
                    level = 1,
                    rarity = starterSpecies.rarity,
                    traits = PetTraitCatalog.rollStarterTraits("${createdTribe.id}:${starterSpecies.speciesKey}"),
                    bondXp = 0L,
                    hatchStepsRemaining = starterSpecies.rarity.hatchSteps,
                )
            ) {
                select()
            }
            .decodeSingle<PetDto>()

        supabase.from("pet_custody")
            .insert(
                PetCustodyInsertDto(
                    petId = starterEgg.id,
                    tribeId = createdTribe.id,
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            )

        val starterHexRows = WorldMapGenerator.starterHexes(createdTribe.id).map { hex ->
            ExploredHexUpsertDto(
                tribeId = createdTribe.id,
                q = hex.coordinate.q,
                r = hex.coordinate.r,
                biomeKey = hex.biome.dbKey,
                tier = hex.tier,
            )
        }
        supabase.from("explored_hexes")
            .upsert(starterHexRows) {
                onConflict = "tribe_id,q,r"
            }

        return createdTribe
    }

    override suspend fun joinTribeByInviteCode(
        player: Player,
        inviteCode: String,
    ): Tribe {
        val normalized = inviteCode.trim().uppercase()
        require(normalized.isNotBlank()) { "Enter a valid Tribe invite code." }

        val tribe = supabase.from("tribes")
            .select {
                filter {
                    eq("invite_code", normalized)
                }
            }
            .decodeSingleOrNull<TribeDto>()
            ?.toDomain()
            ?: throw IllegalArgumentException("No Tribe found with invite code '$normalized'.")

        val existingMembership = supabase.from("tribe_members")
            .select {
                filter {
                    eq("tribe_id", tribe.id)
                    eq("player_id", player.id)
                }
            }
            .decodeSingleOrNull<TribeMemberDto>()

        if (existingMembership == null) {
            supabase.from("tribe_members")
                .insert(
                    TribeMemberInsertDto(
                        tribeId = tribe.id,
                        playerId = player.id,
                        role = TribeMemberRole.MEMBER,
                    )
                )
        }

        return tribe
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun persistStepResolution(
        player: Player,
        tribeId: String,
        currentMembershipSteps: Long,
        currentPersonalInventory: InventoryMap,
        currentTribeInventory: InventoryMap,
        result: StepResolutionResult,
    ) {
        val nowIso = Clock.System.now().toString()
        supabase.from("players")
            .update(
                PlayerStepSyncUpdateDto(
                    level = result.updatedPlayer.level,
                    xp = result.updatedPlayer.xp,
                    lastStepSyncAt = nowIso,
                    overdriveStepsRemaining = result.updatedPlayer.overdriveStepsRemaining,
                )
            ) {
                filter {
                    eq("id", player.id)
                }
            }

        if (result.skillXpGained.isNotEmpty()) {
            val skillRows = result.skillXpGained.keys.map { skillType ->
                val updated = result.updatedSkills.skillOf(player.id, skillType)
                PlayerSkillDto(
                    playerId = player.id,
                    skillKey = skillType.dbKey,
                    level = updated.level,
                    xp = updated.xp,
                )
            }
            supabase.from("player_skills")
                .upsert(skillRows) {
                    onConflict = "player_id,skill_key"
                }
        }

        if (result.resourceDrops.isNotEmpty() || result.potionsConsumed.isNotEmpty()) {
            val inventoryAfterDrops = result.resourceDrops.entries.fold(currentPersonalInventory) { inv, (itemKey, delta) ->
                inv.withDelta(itemKey, delta)
            }
            val inventoryAfterPotions = result.potionsConsumed.entries.fold(inventoryAfterDrops) { inv, (potionId, consumed) ->
                inv.withDelta(potionId, -consumed)
            }
            val changedKeys = result.resourceDrops.keys.map { it.dbKey } + result.potionsConsumed.keys
            val rowsToUpsert = changedKeys.distinct().map { itemKey ->
                PlayerInventoryRowDto(
                    playerId = player.id,
                    itemKey = itemKey,
                    quantity = inventoryAfterPotions.quantityOf(itemKey),
                )
            }
            supabase.from("player_inventory")
                .upsert(rowsToUpsert) {
                    onConflict = "player_id,item_key"
                }
        }

        if (result.scoutingPointsEarned > 0L) {
            supabase.from("tribe_members")
                .update(
                    TribeMemberStepsUpdateDto(
                        contributedScoutingSteps = currentMembershipSteps + result.scoutingPointsEarned,
                    )
                ) {
                    filter {
                        eq("tribe_id", tribeId)
                        eq("player_id", player.id)
                    }
                }

            val updatedScoutingTotal = currentTribeInventory.quantityOf(ItemKey.SCOUTING_POINTS) +
                result.scoutingPointsEarned
            supabase.from("tribe_inventory")
                .upsert(
                    TribeInventoryRowDto(
                        tribeId = tribeId,
                        itemKey = ItemKey.SCOUTING_POINTS.dbKey,
                        quantity = updatedScoutingTotal,
                    )
                ) {
                    onConflict = "tribe_id,item_key"
                }
        }

        val updatedPet = result.petUpdate?.updatedPet
        if (updatedPet != null) {
            supabase.from("pets")
                .update(
                    PetProgressUpdateDto(
                        name = updatedPet.name,
                        stage = updatedPet.stage,
                        level = updatedPet.level,
                        traits = updatedPet.traits,
                        bondXp = updatedPet.bondXp,
                        hatchStepsRemaining = updatedPet.hatchStepsRemaining,
                    )
                ) {
                    filter {
                        eq("id", updatedPet.id)
                    }
                }
        }
    }

    override suspend fun equipPartnerPet(tribeId: String, petId: String) {
        supabase.postgrest.rpc(
            function = "set_active_partner_pet",
            parameters = SetActivePartnerPetParamsDto(
                tribeId = tribeId,
                petId = petId,
            ),
        )
    }

    override suspend fun returnPartnerPetToSanctuary(tribeId: String, petId: String) {
        supabase.from("pet_custody")
            .update(
                PetCustodyReturnDto(
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            ) {
                filter {
                    eq("pet_id", petId)
                    eq("tribe_id", tribeId)
                }
            }
    }

    override suspend fun feedPetTreat(
        playerId: String,
        treatItemId: String,
        updatedTreatCount: Long,
        updatedPet: Pet,
        updatedBeastTamingSkill: PlayerSkill,
    ) {
        supabase.from("player_inventory")
            .upsert(
                PlayerInventoryRowDto(
                    playerId = playerId,
                    itemKey = treatItemId,
                    quantity = updatedTreatCount.coerceAtLeast(0L),
                )
            ) {
                onConflict = "player_id,item_key"
            }

        supabase.from("pets")
            .update(
                PetProgressUpdateDto(
                    name = updatedPet.name,
                    stage = updatedPet.stage,
                    level = updatedPet.level,
                    traits = updatedPet.traits,
                    bondXp = updatedPet.bondXp,
                    hatchStepsRemaining = updatedPet.hatchStepsRemaining,
                )
            ) {
                filter {
                    eq("id", updatedPet.id)
                }
            }

        supabase.from("player_skills")
            .upsert(
                PlayerSkillDto(
                    playerId = playerId,
                    skillKey = updatedBeastTamingSkill.skillType.dbKey,
                    level = updatedBeastTamingSkill.level,
                    xp = updatedBeastTamingSkill.xp,
                )
            ) {
                onConflict = "player_id,skill_key"
            }
    }

    override suspend fun equipItem(
        playerId: String,
        slot: EquipmentSlot,
        itemKey: String,
    ) {
        supabase.from("player_equipment")
            .upsert(
                PlayerEquipmentUpsertDto(
                    playerId = playerId,
                    slot = slot.dbKey,
                    itemKey = itemKey,
                    enhanceLevel = 1,
                )
            ) {
                onConflict = "player_id,slot"
            }
    }

    override suspend fun unequipSlot(
        playerId: String,
        slot: EquipmentSlot,
    ) {
        supabase.from("player_equipment")
            .delete {
                filter {
                    eq("player_id", playerId)
                    eq("slot", slot.dbKey)
                }
            }
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun startCraftingJob(
        playerId: String,
        recipeKey: String,
        updatedPersonalInventory: InventoryMap,
        spentItemKeys: Set<ItemKey>,
        startedAtEpochMillis: Long,
        finishesAtEpochMillis: Long,
    ): CraftingJob {
        if (spentItemKeys.isNotEmpty()) {
            val spentRows = spentItemKeys.map { key ->
                PlayerInventoryRowDto(
                    playerId = playerId,
                    itemKey = key.dbKey,
                    quantity = updatedPersonalInventory.quantityOf(key),
                )
            }
            supabase.from("player_inventory")
                .upsert(spentRows) {
                    onConflict = "player_id,item_key"
                }
        }

        val startedIso = Instant.fromEpochMilliseconds(startedAtEpochMillis).toString()
        val finishesIso = Instant.fromEpochMilliseconds(finishesAtEpochMillis).toString()
        return supabase.from("crafting_queue")
            .insert(
                CraftingJobInsertDto(
                    playerId = playerId,
                    recipeKey = recipeKey,
                    startedAt = startedIso,
                    finishesAt = finishesIso,
                    claimed = false,
                )
            ) {
                select()
            }
            .decodeSingle<CraftingJobDto>()
            .toDomain()
    }

    override suspend fun claimCraftingJob(
        playerId: String,
        jobId: String,
        outputItemId: String,
        updatedOutputQuantity: Long,
        updatedCraftingSkill: PlayerSkill,
    ) {
        supabase.from("crafting_queue")
            .update(CraftingJobClaimUpdateDto(claimed = true)) {
                filter {
                    eq("id", jobId)
                    eq("player_id", playerId)
                }
            }

        supabase.from("player_inventory")
            .upsert(
                PlayerInventoryRowDto(
                    playerId = playerId,
                    itemKey = outputItemId,
                    quantity = updatedOutputQuantity,
                )
            ) {
                onConflict = "player_id,item_key"
            }

        supabase.from("player_skills")
            .upsert(
                PlayerSkillDto(
                    playerId = playerId,
                    skillKey = updatedCraftingSkill.skillType.dbKey,
                    level = updatedCraftingSkill.level,
                    xp = updatedCraftingSkill.xp,
                )
            ) {
                onConflict = "player_id,skill_key"
            }
    }

    override suspend fun upgradeTribeBuilding(
        tribeId: String,
        buildingType: BuildingType,
        woodCost: Long,
        stoneCost: Long,
        berryCost: Long,
    ): Int = supabase.postgrest.rpc(
        function = "upgrade_tribe_building",
        parameters = UpgradeTribeBuildingParamsDto(
            tribeId = tribeId,
            buildingKey = buildingType.dbKey,
            woodCost = woodCost,
            stoneCost = stoneCost,
            berryCost = berryCost,
        ),
    ).decodeAs<Int>()

    override suspend fun donateToTribe(
        tribeId: String,
        itemKey: ItemKey,
        amount: Long,
    ) {
        supabase.postgrest.rpc(
            function = "donate_to_tribe",
            parameters = DonateToTribeParamsDto(
                tribeId = tribeId,
                itemKey = itemKey.dbKey,
                amount = amount,
            ),
        )
    }

    override suspend fun renamePet(petId: String, newName: String) {
        val cleanName = newName.trim()
        require(cleanName.isNotBlank()) { "Pet name cannot be blank." }
        supabase.from("pets")
            .update(PetRenameUpdateDto(name = cleanName)) {
                filter {
                    eq("id", petId)
                }
            }
    }

    override suspend fun adoptSanctuaryEgg(
        playerId: String,
        tribeId: String,
        species: String,
        updatedSunberryCount: Long,
    ): Pet {
        supabase.from("player_inventory")
            .upsert(
                PlayerInventoryRowDto(
                    playerId = playerId,
                    itemKey = ItemKey.SUNBERRY.dbKey,
                    quantity = updatedSunberryCount.coerceAtLeast(0L),
                )
            ) {
                onConflict = "player_id,item_key"
            }

        val speciesInfo = PetSpeciesCatalog.infoFor(species)
        val created = supabase.from("pets")
            .insert(
                PetInsertDto(
                    originTribeId = tribeId,
                    name = "Mystery Egg",
                    species = speciesInfo.speciesKey,
                    stage = PetStage.EGG,
                    level = 1,
                    rarity = speciesInfo.rarity,
                    traits = PetTraitCatalog.rollStarterTraits("$tribeId:$playerId:${speciesInfo.speciesKey}:$updatedSunberryCount"),
                    bondXp = 0L,
                    hatchStepsRemaining = speciesInfo.rarity.hatchSteps,
                )
            ) {
                select()
            }
            .decodeSingle<PetDto>()

        supabase.from("pet_custody")
            .insert(
                PetCustodyInsertDto(
                    petId = created.id,
                    tribeId = tribeId,
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            )

        return created.toDomain()
    }

    override suspend fun updateIncubatorPets(updatedPets: List<Pet>) {
        for (pet in updatedPets) {
            supabase.from("pets")
                .update(
                    PetProgressUpdateDto(
                        name = pet.name,
                        stage = pet.stage,
                        level = pet.level,
                        traits = pet.traits,
                        bondXp = pet.bondXp,
                        hatchStepsRemaining = pet.hatchStepsRemaining,
                    )
                ) {
                    filter {
                        eq("id", pet.id)
                    }
                }
        }
    }

    override suspend fun unlockTribeHex(
        tribeId: String,
        coordinate: HexCoordinate,
        biome: HexBiome,
        tier: Int,
        scoutingCost: Long,
    ) {
        supabase.postgrest.rpc(
            function = "unlock_tribe_hex",
            parameters = UnlockTribeHexParamsDto(
                tribeId = tribeId,
                q = coordinate.q,
                r = coordinate.r,
                biomeKey = biome.dbKey,
                tier = tier,
                scoutingCost = scoutingCost,
            ),
        )
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun dispatchPetExpedition(
        tribeId: String,
        petId: String,
        dispatchedByPlayerId: String,
        targetCoordinate: HexCoordinate,
        startedAtEpochMillis: Long,
        finishesAtEpochMillis: Long,
    ): PetExpedition {
        val startedIso = Instant.fromEpochMilliseconds(startedAtEpochMillis).toString()
        val finishesIso = Instant.fromEpochMilliseconds(finishesAtEpochMillis).toString()

        supabase.from("pet_custody")
            .update(
                PetCustodyRoleUpdateDto(
                    custodianPlayerId = null,
                    role = PetCustodyRole.EXPEDITION,
                )
            ) {
                filter {
                    eq("pet_id", petId)
                    eq("tribe_id", tribeId)
                }
            }

        return supabase.from("pet_expeditions")
            .insert(
                PetExpeditionInsertDto(
                    tribeId = tribeId,
                    petId = petId,
                    dispatchedByPlayerId = dispatchedByPlayerId,
                    targetQ = targetCoordinate.q,
                    targetR = targetCoordinate.r,
                    startedAt = startedIso,
                    finishesAt = finishesIso,
                    claimed = false,
                )
            ) {
                select()
            }
            .decodeSingle<PetExpeditionDto>()
            .toDomain()
    }

    override suspend fun claimPetExpedition(
        playerId: String,
        tribeId: String,
        expeditionId: String,
        updatedPet: Pet,
        resourceDrops: Map<ItemKey, Long>,
        currentPersonalInventory: InventoryMap,
        updatedBeastTamingSkill: PlayerSkill,
    ) {
        supabase.from("pet_expeditions")
            .update(PetExpeditionClaimUpdateDto(claimed = true)) {
                filter {
                    eq("id", expeditionId)
                    eq("tribe_id", tribeId)
                }
            }

        supabase.from("pet_custody")
            .update(
                PetCustodyRoleUpdateDto(
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            ) {
                filter {
                    eq("pet_id", updatedPet.id)
                    eq("tribe_id", tribeId)
                }
            }

        supabase.from("pets")
            .update(
                PetProgressUpdateDto(
                    name = updatedPet.name,
                    stage = updatedPet.stage,
                    level = updatedPet.level,
                    traits = updatedPet.traits,
                    bondXp = updatedPet.bondXp,
                    hatchStepsRemaining = updatedPet.hatchStepsRemaining,
                )
            ) {
                filter {
                    eq("id", updatedPet.id)
                }
            }

        if (resourceDrops.isNotEmpty()) {
            val rowsToUpsert = resourceDrops.map { (itemKey, delta) ->
                PlayerInventoryRowDto(
                    playerId = playerId,
                    itemKey = itemKey.dbKey,
                    quantity = currentPersonalInventory.quantityOf(itemKey) + delta,
                )
            }
            supabase.from("player_inventory")
                .upsert(rowsToUpsert) {
                    onConflict = "player_id,item_key"
                }
        }

        supabase.from("player_skills")
            .upsert(
                PlayerSkillDto(
                    playerId = playerId,
                    skillKey = updatedBeastTamingSkill.skillType.dbKey,
                    level = updatedBeastTamingSkill.level,
                    xp = updatedBeastTamingSkill.xp,
                )
            ) {
                onConflict = "player_id,skill_key"
            }
    }

    override suspend fun logTribeActivity(
        tribeId: String,
        actorPlayerId: String?,
        eventType: String,
        summary: String,
    ) {
        supabase.from("tribe_activity_log")
            .insert(
                TribeActivityLogInsertDto(
                    tribeId = tribeId,
                    actorPlayerId = actorPlayerId,
                    eventType = eventType,
                    summary = summary,
                )
            )
    }

    override fun observeTribeActivity(tribeId: String): Flow<TribeActivityEvent> = callbackFlow {
        val channel = supabase.channel("tribe-activity-$tribeId")
        val insertFlow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "tribe_activity_log"
            filter("tribe_id", FilterOperator.EQ, tribeId)
        }
        val collectorJob = insertFlow
            .onEach { action ->
                runCatching { action.decodeRecord<TribeActivityLogDto>().toDomain() }
                    .onSuccess { trySend(it) }
            }
            .launchIn(this)

        launch {
            runCatching { channel.subscribe() }
        }

        awaitClose {
            collectorJob.cancel()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
                runCatching {
                    channel.unsubscribe()
                    supabase.realtime.removeChannel(channel)
                }
            }
        }
    }

    override fun observeExploredHexes(tribeId: String): Flow<ExploredHex> = callbackFlow {
        val channel = supabase.channel("tribe-hexes-$tribeId")
        val insertFlow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "explored_hexes"
            filter("tribe_id", FilterOperator.EQ, tribeId)
        }
        val collectorJob = insertFlow
            .onEach { action ->
                runCatching { action.decodeRecord<ExploredHexDto>().toDomain() }
                    .getOrNull()
                    ?.let { trySend(it) }
            }
            .launchIn(this)

        launch {
            runCatching { channel.subscribe() }
        }

        awaitClose {
            collectorJob.cancel()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
                runCatching {
                    channel.unsubscribe()
                    supabase.realtime.removeChannel(channel)
                }
            }
        }
    }

    override suspend fun dealWorldBossDamage(
        bossId: String,
        damage: Long,
    ): TribeWorldBoss = supabase.postgrest.rpc(
        function = "deal_boss_damage",
        parameters = DealBossDamageParamsDto(
            bossId = bossId,
            damage = damage,
        ),
    ).decodeAs<TribeWorldBossDto>().toDomain()

    override suspend fun claimWorldBossReward(
        playerId: String,
        tribeId: String,
        bossId: String,
        reward: BossChestReward,
        currentPersonalInventory: InventoryMap,
        updatedPlayer: Player,
    ): TribeWorldBoss {
        val updatedBoss = supabase.postgrest.rpc(
            function = "claim_boss_reward",
            parameters = ClaimBossRewardParamsDto(bossId = bossId),
        ).decodeAs<TribeWorldBossDto>().toDomain()

        if (reward.materials.isNotEmpty()) {
            val rows = reward.materials.map { (itemKey, delta) ->
                PlayerInventoryRowDto(
                    playerId = playerId,
                    itemKey = itemKey.dbKey,
                    quantity = currentPersonalInventory.quantityOf(itemKey) + delta,
                )
            }
            supabase.from("player_inventory")
                .upsert(rows) {
                    onConflict = "player_id,item_key"
                }
        }

        supabase.from("players")
            .update(
                PlayerXpUpdateDto(
                    level = updatedPlayer.level,
                    xp = updatedPlayer.xp,
                )
            ) {
                filter {
                    eq("id", playerId)
                }
            }

        val chestSpeciesInfo = PetSpeciesCatalog.infoFor(reward.bonusEggSpeciesKey)
        val chestEgg = supabase.from("pets")
            .insert(
                PetInsertDto(
                    originTribeId = tribeId,
                    name = "Mystery Egg",
                    species = chestSpeciesInfo.speciesKey,
                    stage = PetStage.EGG,
                    level = 1,
                    rarity = chestSpeciesInfo.rarity,
                    traits = PetTraitCatalog.rollStarterTraits("$tribeId:$bossId:${chestSpeciesInfo.speciesKey}"),
                    bondXp = 0L,
                    hatchStepsRemaining = chestSpeciesInfo.rarity.hatchSteps,
                )
            ) {
                select()
            }
            .decodeSingle<PetDto>()

        supabase.from("pet_custody")
            .insert(
                PetCustodyInsertDto(
                    petId = chestEgg.id,
                    tribeId = tribeId,
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            )

        return updatedBoss
    }

    override suspend fun fuseTribePets(
        tribeId: String,
        petAId: String,
        petBId: String,
        newName: String,
        resultSpecies: String,
        resultRarity: PetRarity,
        inheritedTraits: List<String>,
    ): Pet = supabase.postgrest.rpc(
        function = "fuse_tribe_pets",
        parameters = FuseTribePetsParamsDto(
            tribeId = tribeId,
            petAId = petAId,
            petBId = petBId,
            newName = newName,
            resultSpecies = resultSpecies,
            resultRarity = resultRarity.dbKey,
            inheritedTraits = inheritedTraits,
        ),
    ).decodeAs<PetDto>().toDomain()

    override fun observeWorldBoss(tribeId: String): Flow<TribeWorldBoss> = callbackFlow {
        val channel = supabase.channel("tribe-world-boss-$tribeId")
        val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "tribe_world_bosses"
            filter("tribe_id", FilterOperator.EQ, tribeId)
        }
        val collectorJob = changeFlow
            .onEach { action ->
                val decoded = when (action) {
                    is PostgresAction.Insert -> runCatching {
                        action.decodeRecord<TribeWorldBossDto>().toDomain()
                    }.getOrNull()
                    is PostgresAction.Update -> runCatching {
                        action.decodeRecord<TribeWorldBossDto>().toDomain()
                    }.getOrNull()
                    else -> null
                }
                if (decoded != null) {
                    trySend(decoded)
                }
            }
            .launchIn(this)

        launch {
            runCatching { channel.subscribe() }
        }

        awaitClose {
            collectorJob.cancel()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
                runCatching {
                    channel.unsubscribe()
                    supabase.realtime.removeChannel(channel)
                }
            }
        }
    }

    override suspend fun updateCombatGambit(
        playerId: String,
        gambit: CombatGambit,
    ) {
        supabase.from("players")
            .update(PlayerCombatGambitUpdateDto(combatGambit = gambit.sanitized())) {
                filter {
                    eq("id", playerId)
                }
            }
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun upsertPlayerHomestead(
        homestead: PlayerHomestead,
        updatedPersonalInventory: InventoryMap?,
        spentItemKeys: Set<ItemKey>,
    ): PlayerHomestead {
        if (updatedPersonalInventory != null && spentItemKeys.isNotEmpty()) {
            val spentRows = spentItemKeys.map { key ->
                PlayerInventoryRowDto(
                    playerId = homestead.playerId,
                    itemKey = key.dbKey,
                    quantity = updatedPersonalInventory.quantityOf(key),
                )
            }
            supabase.from("player_inventory")
                .upsert(spentRows) {
                    onConflict = "player_id,item_key"
                }
        }

        val nowIso = Clock.System.now().toString()
        return supabase.from("player_homesteads")
            .upsert(
                PlayerHomesteadUpsertDto(
                    playerId = homestead.playerId,
                    cabinTier = homestead.cabinTier.coerceIn(1, 5),
                    placedTrophies = homestead.placedTrophies.distinct(),
                    updatedAt = nowIso,
                )
            ) {
                onConflict = "player_id"
                select()
            }
            .decodeSingle<PlayerHomesteadDto>()
            .toDomain()
    }

    override suspend fun sendTribeGift(
        tribeId: String,
        recipientPlayerId: String,
        itemKey: String,
        quantity: Long,
        message: String,
    ): TribeGift = supabase.postgrest.rpc(
        function = "send_tribe_gift",
        parameters = SendTribeGiftParamsDto(
            tribeId = tribeId,
            recipientId = recipientPlayerId,
            itemKey = itemKey,
            quantity = quantity,
            message = message,
        ),
    ).decodeAs<TribeGiftDto>().toDomain()

    override suspend fun claimTribeGift(giftId: String): TribeGift =
        supabase.postgrest.rpc(
            function = "claim_tribe_gift",
            parameters = ClaimTribeGiftParamsDto(giftId = giftId),
        ).decodeAs<TribeGiftDto>().toDomain()

    override fun observeTribeGifts(tribeId: String, recipientPlayerId: String): Flow<TribeGift> = callbackFlow {
        val channel = supabase.channel("tribe-gifts-$tribeId-$recipientPlayerId")
        val insertFlow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "tribe_gifts"
            filter("tribe_id", FilterOperator.EQ, tribeId)
        }
        val collectorJob = insertFlow
            .onEach { action ->
                runCatching { action.decodeRecord<TribeGiftDto>().toDomain() }
                    .getOrNull()
                    ?.takeIf { it.recipientPlayerId == recipientPlayerId && !it.claimed }
                    ?.let { trySend(it) }
            }
            .launchIn(this)

        launch {
            runCatching { channel.subscribe() }
        }

        awaitClose {
            collectorJob.cancel()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
                runCatching {
                    channel.unsubscribe()
                    supabase.realtime.removeChannel(channel)
                }
            }
        }
    }
}
