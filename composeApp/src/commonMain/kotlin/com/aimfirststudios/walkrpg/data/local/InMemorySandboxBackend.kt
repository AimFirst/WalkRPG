package com.aimfirststudios.walkrpg.data.local

import com.aimfirststudios.walkrpg.data.supabase.InviteCodeGenerator
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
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
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.repository.AuthRepository
import com.aimfirststudios.walkrpg.domain.repository.AuthSessionState
import com.aimfirststudios.walkrpg.domain.repository.KinhearthRepository
import com.aimfirststudios.walkrpg.domain.repository.KinhearthSnapshot
import com.aimfirststudios.walkrpg.domain.repository.SignUpOutcome
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.SkillType
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class InMemorySandboxBackend : AuthRepository, KinhearthRepository {

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Unauthenticated)
    override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    private val playersByUserId = mutableMapOf<String, Player>()
    private val playerSkillsByPlayerId = mutableMapOf<String, MutableMap<SkillType, PlayerSkill>>()
    private val playerEquipmentByPlayerId = mutableMapOf<String, MutableMap<EquipmentSlot, EquippedItem>>()
    private val craftingJobsById = mutableMapOf<String, CraftingJob>()

    private val tribesById = mutableMapOf<String, Tribe>()
    private val tribeBuildingsByTribeId = mutableMapOf<String, MutableMap<BuildingType, TribeBuilding>>()
    private val memberships = mutableListOf<TribeMembership>()
    private val playerInventories = mutableMapOf<String, MutableMap<String, Long>>()
    private val tribeInventories = mutableMapOf<String, MutableMap<String, Long>>()
    private val petsById = mutableMapOf<String, Pet>()
    private val custodyByPetId = mutableMapOf<String, PetCustody>()

    private var nextIdCounter = 1

    override suspend fun signInWithEmail(email: String, password: String) {
        val normalizedEmail = email.trim().ifBlank { "wanderer@kinhearth.local" }
        val userId = "sandbox-${normalizedEmail.lowercase()}"
        _sessionState.value = AuthSessionState.Authenticated(
            userId = userId,
            email = normalizedEmail,
        )
    }

    override suspend fun signUpWithEmail(email: String, password: String): SignUpOutcome {
        signInWithEmail(email, password)
        val userId = (_sessionState.value as AuthSessionState.Authenticated).userId
        return SignUpOutcome.AuthenticatedImmediately(userId)
    }

    override suspend fun signOut() {
        _sessionState.value = AuthSessionState.Unauthenticated
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun ensurePlayerProfile(
        userId: String,
        fallbackDisplayName: String,
    ): Player {
        playersByUserId[userId]?.let { return it }
        val created = Player(
            id = "player-${nextIdCounter++}",
            userId = userId,
            displayName = fallbackDisplayName.trim().ifBlank { "Trailblazer" },
            level = 1,
            xp = 0L,
            lastStepSyncEpochMillis = Clock.System.now().toEpochMilliseconds(),
        )
        playersByUserId[userId] = created
        ensureDefaultSkills(created.id)
        return created
    }

    private fun ensureDefaultSkills(playerId: String): PlayerSkillsMap {
        val map = playerSkillsByPlayerId.getOrPut(playerId) { mutableMapOf() }
        for (skill in SkillType.entries) {
            map.getOrPut(skill) {
                PlayerSkill(playerId = playerId, skillType = skill, level = 1, xp = 0L)
            }
        }
        return PlayerSkillsMap(map.toMap())
    }

    private fun ensureDefaultBuildings(tribeId: String): TribeBuildingsMap {
        val map = tribeBuildingsByTribeId.getOrPut(tribeId) { mutableMapOf() }
        for (building in BuildingType.entries) {
            map.getOrPut(building) {
                TribeBuilding(tribeId = tribeId, buildingType = building, level = 1)
            }
        }
        return TribeBuildingsMap(map.toMap())
    }

    override suspend fun loadSnapshot(
        userId: String,
        fallbackDisplayName: String,
        preferredTribeId: String?,
    ): KinhearthSnapshot {
        val player = ensurePlayerProfile(userId, fallbackDisplayName)
        val playerSkills = ensureDefaultSkills(player.id)
        val playerLoadout = PlayerLoadout(playerEquipmentByPlayerId[player.id]?.toMap().orEmpty())
        val activeJobs = craftingJobsById.values
            .filter { it.playerId == player.id && !it.claimed }
            .sortedBy { it.finishesAtEpochMillis }

        val playerMemberships = memberships.filter { it.playerId == player.id }
        val personalMap = InventoryMap(playerInventories[player.id]?.toMap().orEmpty())

        val joinedTribes = playerMemberships.mapNotNull { tribesById[it.tribeId] }
        val activeTribe = joinedTribes.firstOrNull { it.id == preferredTribeId } ?: joinedTribes.firstOrNull()
        val activeMembership = activeTribe?.let { tribe ->
            playerMemberships.firstOrNull { it.tribeId == tribe.id }
        }

        if (activeTribe == null) {
            return KinhearthSnapshot(
                player = player,
                playerSkills = playerSkills,
                playerLoadout = playerLoadout,
                memberships = playerMemberships,
                tribes = joinedTribes,
                activeTribe = null,
                activeMembership = null,
                personalInventory = personalMap,
                tribeInventory = InventoryMap(),
                tribeBuildings = TribeBuildingsMap(),
                tribePets = emptyList(),
                activeCraftingJobs = activeJobs,
            )
        }

        val tribeInv = InventoryMap(tribeInventories[activeTribe.id]?.toMap().orEmpty())
        val tribeBuildings = ensureDefaultBuildings(activeTribe.id)
        val tribePets = petsById.values
            .filter { it.originTribeId == activeTribe.id }
            .map { pet ->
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
            memberships = playerMemberships,
            tribes = joinedTribes,
            activeTribe = activeTribe,
            activeMembership = activeMembership,
            personalInventory = personalMap,
            tribeInventory = tribeInv,
            tribeBuildings = tribeBuildings,
            tribePets = tribePets,
            activeCraftingJobs = activeJobs,
        )
    }

    override suspend fun createTribeWithStarterEgg(
        player: Player,
        tribeName: String,
    ): Tribe {
        val cleanName = tribeName.trim()
        require(cleanName.isNotBlank()) { "Tribe name cannot be empty." }

        val tribe = Tribe(
            id = "tribe-${nextIdCounter++}",
            name = cleanName,
            inviteCode = InviteCodeGenerator.generate(),
        )
        tribesById[tribe.id] = tribe
        ensureDefaultBuildings(tribe.id)
        memberships.add(
            TribeMembership(
                tribeId = tribe.id,
                playerId = player.id,
                role = TribeMemberRole.LEADER,
                contributedScoutingSteps = 0L,
            )
        )

        val starterEgg = Pet(
            id = "pet-${nextIdCounter++}",
            originTribeId = tribe.id,
            name = "Mystery Egg",
            species = "Mosskit",
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = PetProgression.STARTER_EGG_HATCH_STEPS,
        )
        petsById[starterEgg.id] = starterEgg
        custodyByPetId[starterEgg.id] = PetCustody(
            petId = starterEgg.id,
            tribeId = tribe.id,
            custodianPlayerId = null,
            role = PetCustodyRole.SANCTUARY,
        )

        return tribe
    }

    override suspend fun joinTribeByInviteCode(
        player: Player,
        inviteCode: String,
    ): Tribe {
        val normalized = inviteCode.trim().uppercase()
        val found = tribesById.values.firstOrNull { it.inviteCode == normalized }
            ?: throw IllegalArgumentException("No Tribe found with invite code '$normalized'.")

        val alreadyMember = memberships.any { it.tribeId == found.id && it.playerId == player.id }
        if (!alreadyMember) {
            memberships.add(
                TribeMembership(
                    tribeId = found.id,
                    playerId = player.id,
                    role = TribeMemberRole.MEMBER,
                    contributedScoutingSteps = 0L,
                )
            )
        }
        return found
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
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        playersByUserId[player.userId] = result.updatedPlayer.copy(
            lastStepSyncEpochMillis = nowMillis,
        )

        val skillMap = playerSkillsByPlayerId.getOrPut(player.id) { mutableMapOf() }
        result.skillXpGained.keys.forEach { skillType ->
            skillMap[skillType] = result.updatedSkills.skillOf(player.id, skillType)
        }

        val personalMap = playerInventories.getOrPut(player.id) { mutableMapOf() }
        result.resourceDrops.forEach { (key, delta) ->
            personalMap[key.dbKey] = (personalMap[key.dbKey] ?: 0L) + delta
        }

        val index = memberships.indexOfFirst { it.tribeId == tribeId && it.playerId == player.id }
        if (index >= 0) {
            memberships[index] = memberships[index].copy(
                contributedScoutingSteps = currentMembershipSteps + result.scoutingPointsEarned,
            )
        }

        if (result.scoutingPointsEarned > 0L) {
            val tribeMap = tribeInventories.getOrPut(tribeId) { mutableMapOf() }
            tribeMap[ItemKey.SCOUTING_POINTS.dbKey] =
                (tribeMap[ItemKey.SCOUTING_POINTS.dbKey] ?: 0L) + result.scoutingPointsEarned
        }

        result.petUpdate?.updatedPet?.let { updatedPet ->
            petsById[updatedPet.id] = updatedPet
        }
    }

    override suspend fun equipPartnerPet(tribeId: String, petId: String) {
        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
            ?: error("Not authenticated")
        val player = playersByUserId[activeUser.userId] ?: error("Player profile missing")

        custodyByPetId.values
            .filter { it.custodianPlayerId == player.id && it.role == PetCustodyRole.ACTIVE_PARTNER }
            .forEach { previous ->
                custodyByPetId[previous.petId] = previous.copy(
                    custodianPlayerId = null,
                    role = PetCustodyRole.SANCTUARY,
                )
            }

        val target = custodyByPetId[petId]
            ?: error("Pet not found in Tribe Sanctuary")
        require(target.tribeId == tribeId && (target.custodianPlayerId == null || target.custodianPlayerId == player.id)) {
            "Pet is unavailable or currently held by another tribe member."
        }
        custodyByPetId[petId] = target.copy(
            custodianPlayerId = player.id,
            role = PetCustodyRole.ACTIVE_PARTNER,
        )
    }

    override suspend fun returnPartnerPetToSanctuary(tribeId: String, petId: String) {
        val target = custodyByPetId[petId] ?: return
        if (target.tribeId == tribeId) {
            custodyByPetId[petId] = target.copy(
                custodianPlayerId = null,
                role = PetCustodyRole.SANCTUARY,
            )
        }
    }

    override suspend fun feedPetTreat(
        playerId: String,
        treatItemId: String,
        updatedTreatCount: Long,
        updatedPet: Pet,
        updatedBeastTamingSkill: PlayerSkill,
    ) {
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        personalMap[treatItemId] = updatedTreatCount.coerceAtLeast(0L)
        petsById[updatedPet.id] = updatedPet
        val skillMap = playerSkillsByPlayerId.getOrPut(playerId) { mutableMapOf() }
        skillMap[updatedBeastTamingSkill.skillType] = updatedBeastTamingSkill
    }

    override suspend fun equipItem(
        playerId: String,
        slot: EquipmentSlot,
        itemKey: String,
    ) {
        val eqMap = playerEquipmentByPlayerId.getOrPut(playerId) { mutableMapOf() }
        eqMap[slot] = EquippedItem(
            playerId = playerId,
            slot = slot,
            itemKey = itemKey,
            enhanceLevel = 1,
        )
    }

    override suspend fun unequipSlot(
        playerId: String,
        slot: EquipmentSlot,
    ) {
        playerEquipmentByPlayerId[playerId]?.remove(slot)
    }

    override suspend fun startCraftingJob(
        playerId: String,
        recipeKey: String,
        updatedPersonalInventory: InventoryMap,
        spentItemKeys: Set<ItemKey>,
        startedAtEpochMillis: Long,
        finishesAtEpochMillis: Long,
    ): CraftingJob {
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        spentItemKeys.forEach { key ->
            personalMap[key.dbKey] = updatedPersonalInventory.quantityOf(key)
        }
        val job = CraftingJob(
            id = "craft-${nextIdCounter++}",
            playerId = playerId,
            recipeKey = recipeKey,
            startedAtEpochMillis = startedAtEpochMillis,
            finishesAtEpochMillis = finishesAtEpochMillis,
            claimed = false,
        )
        craftingJobsById[job.id] = job
        return job
    }

    override suspend fun claimCraftingJob(
        playerId: String,
        jobId: String,
        outputItemId: String,
        updatedOutputQuantity: Long,
        updatedCraftingSkill: PlayerSkill,
    ) {
        val existing = craftingJobsById[jobId] ?: error("Crafting job not found.")
        craftingJobsById[jobId] = existing.copy(claimed = true)

        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        personalMap[outputItemId] = updatedOutputQuantity.coerceAtLeast(0L)

        val skillMap = playerSkillsByPlayerId.getOrPut(playerId) { mutableMapOf() }
        skillMap[updatedCraftingSkill.skillType] = updatedCraftingSkill
    }

    override suspend fun upgradeTribeBuilding(
        tribeId: String,
        buildingType: BuildingType,
        woodCost: Long,
        stoneCost: Long,
        berryCost: Long,
    ): Int {
        require(woodCost >= 0L && stoneCost >= 0L && berryCost >= 0L) {
            "Upgrade costs cannot be negative."
        }
        val tribeMap = tribeInventories.getOrPut(tribeId) { mutableMapOf() }
        val woodHave = tribeMap[ItemKey.OAK_WOOD.dbKey] ?: 0L
        val stoneHave = tribeMap[ItemKey.RIVER_STONE.dbKey] ?: 0L
        val berryHave = tribeMap[ItemKey.SUNBERRY.dbKey] ?: 0L

        require(woodHave >= woodCost) { "Insufficient Tribe Oak Wood." }
        require(stoneHave >= stoneCost) { "Insufficient Tribe River Stone." }
        require(berryHave >= berryCost) { "Insufficient Tribe Sunberries." }

        if (woodCost > 0L) tribeMap[ItemKey.OAK_WOOD.dbKey] = woodHave - woodCost
        if (stoneCost > 0L) tribeMap[ItemKey.RIVER_STONE.dbKey] = stoneHave - stoneCost
        if (berryCost > 0L) tribeMap[ItemKey.SUNBERRY.dbKey] = berryHave - berryCost

        val buildings = tribeBuildingsByTribeId.getOrPut(tribeId) { mutableMapOf() }
        val current = buildings[buildingType]?.level ?: 1
        val nextLevel = current + 1
        buildings[buildingType] = TribeBuilding(
            tribeId = tribeId,
            buildingType = buildingType,
            level = nextLevel,
        )
        return nextLevel
    }

    override suspend fun donateToTribe(
        tribeId: String,
        itemKey: ItemKey,
        amount: Long,
    ) {
        require(amount > 0L) { "Donation amount must be positive." }
        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
            ?: error("Not authenticated")
        val player = playersByUserId[activeUser.userId] ?: error("Player profile missing")
        val personalMap = playerInventories.getOrPut(player.id) { mutableMapOf() }
        val currentQty = personalMap[itemKey.dbKey] ?: 0L
        require(currentQty >= amount) { "Insufficient personal inventory for ${itemKey.displayName}." }

        personalMap[itemKey.dbKey] = currentQty - amount
        val tribeMap = tribeInventories.getOrPut(tribeId) { mutableMapOf() }
        tribeMap[itemKey.dbKey] = (tribeMap[itemKey.dbKey] ?: 0L) + amount
    }
}
