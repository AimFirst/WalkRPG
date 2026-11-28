package com.aimfirststudios.walkrpg.data.supabase

import com.aimfirststudios.walkrpg.data.dto.CraftingJobClaimUpdateDto
import com.aimfirststudios.walkrpg.data.dto.CraftingJobDto
import com.aimfirststudios.walkrpg.data.dto.CraftingJobInsertDto
import com.aimfirststudios.walkrpg.data.dto.DonateToTribeParamsDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyInsertDto
import com.aimfirststudios.walkrpg.data.dto.PetCustodyReturnDto
import com.aimfirststudios.walkrpg.data.dto.PetDto
import com.aimfirststudios.walkrpg.data.dto.PetInsertDto
import com.aimfirststudios.walkrpg.data.dto.PetProgressUpdateDto
import com.aimfirststudios.walkrpg.data.dto.PlayerDto
import com.aimfirststudios.walkrpg.data.dto.PlayerEquipmentDto
import com.aimfirststudios.walkrpg.data.dto.PlayerEquipmentUpsertDto
import com.aimfirststudios.walkrpg.data.dto.PlayerInsertDto
import com.aimfirststudios.walkrpg.data.dto.PlayerInventoryRowDto
import com.aimfirststudios.walkrpg.data.dto.PlayerSkillDto
import com.aimfirststudios.walkrpg.data.dto.PlayerStepSyncUpdateDto
import com.aimfirststudios.walkrpg.data.dto.SetActivePartnerPetParamsDto
import com.aimfirststudios.walkrpg.data.dto.TribeBuildingDto
import com.aimfirststudios.walkrpg.data.dto.TribeBuildingUpsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeDto
import com.aimfirststudios.walkrpg.data.dto.TribeInsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeInventoryRowDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberInsertDto
import com.aimfirststudios.walkrpg.data.dto.TribeMemberStepsUpdateDto
import com.aimfirststudios.walkrpg.data.dto.UpgradeTribeBuildingParamsDto
import com.aimfirststudios.walkrpg.data.dto.toPlayerInventoryMap
import com.aimfirststudios.walkrpg.data.dto.toPlayerLoadout
import com.aimfirststudios.walkrpg.data.dto.toPlayerSkillsMap
import com.aimfirststudios.walkrpg.data.dto.toTribeBuildingsMap
import com.aimfirststudios.walkrpg.data.dto.toTribeInventoryMap
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerSkill
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.Tribe
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.repository.KinhearthRepository
import com.aimfirststudios.walkrpg.domain.repository.KinhearthSnapshot
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.SkillType
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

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
        )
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

        val starterEgg = supabase.from("pets")
            .insert(
                PetInsertDto(
                    originTribeId = createdTribe.id,
                    name = "Mystery Egg",
                    species = "Mosskit",
                    stage = PetStage.EGG,
                    bondXp = 0L,
                    hatchStepsRemaining = PetProgression.STARTER_EGG_HATCH_STEPS,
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

        if (result.resourceDrops.isNotEmpty()) {
            val rowsToUpsert = result.resourceDrops.map { (itemKey, delta) ->
                PlayerInventoryRowDto(
                    playerId = player.id,
                    itemKey = itemKey.dbKey,
                    quantity = currentPersonalInventory.quantityOf(itemKey) + delta,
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
}
