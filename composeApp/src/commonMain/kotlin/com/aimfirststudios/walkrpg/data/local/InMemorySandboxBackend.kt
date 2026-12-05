package com.aimfirststudios.walkrpg.data.local

import com.aimfirststudios.walkrpg.data.supabase.InviteCodeGenerator
import com.aimfirststudios.walkrpg.domain.engine.CampForagingResolver
import com.aimfirststudios.walkrpg.domain.engine.LevelProgression
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator
import com.aimfirststudios.walkrpg.domain.engine.StaminaUpdateResult
import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.BossChestReward
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.EquippedItem
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.HeroCustomizationPalette
import com.aimfirststudios.walkrpg.domain.model.InventoryMap
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustody
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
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
import com.aimfirststudios.walkrpg.domain.model.TribeMemberProfile
import com.aimfirststudios.walkrpg.domain.model.TribeMemberRole
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.domain.repository.AuthRepository
import com.aimfirststudios.walkrpg.domain.repository.AuthSessionState
import com.aimfirststudios.walkrpg.domain.repository.KinhearthRepository
import com.aimfirststudios.walkrpg.domain.repository.KinhearthSnapshot
import com.aimfirststudios.walkrpg.domain.repository.SignUpOutcome
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.HomesteadFurnitureType
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTraitCatalog
import com.kinhearth.domain.catalog.ProgressionMaterialItem
import com.kinhearth.domain.catalog.SharedTribeQuestCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.WorldBossCatalog
import com.kinhearth.domain.combat.ArenaSkirmishResolution
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter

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
    private val exploredHexesByTribe = mutableMapOf<String, MutableMap<HexCoordinate, ExploredHex>>()
    private val expeditionsById = mutableMapOf<String, PetExpedition>()
    private val activityLogByTribe = mutableMapOf<String, MutableList<TribeActivityEvent>>()
    private val worldBossesByTribe = mutableMapOf<String, MutableList<TribeWorldBoss>>()
    private val homesteadsByPlayerId = mutableMapOf<String, PlayerHomestead>()
    private val giftsById = mutableMapOf<String, TribeGift>()
    private val fusionCodexByTribe = mutableMapOf<String, MutableMap<String, TribeFusionCodexEntry>>()
    private val onboardingByPlayerId = mutableMapOf<String, PlayerOnboardingProgress>()
    private val dailyChallengesByPlayerDate = mutableMapOf<Pair<String, String>, MutableList<PlayerDailyChallenge>>()
    private val dailyChestClaimsByPlayerDate = mutableSetOf<Pair<String, String>>()
    private val achievementsByCompositeKey = mutableMapOf<String, UnlockedAchievement>()
    private val tribeDailyQuestsByTribeDate = mutableMapOf<Pair<String, String>, MutableList<TribeDailyQuest>>()

    private val activityStream = MutableSharedFlow<TribeActivityEvent>(extraBufferCapacity = 64)
    private val hexStream = MutableSharedFlow<ExploredHex>(extraBufferCapacity = 64)
    private val worldBossStream = MutableSharedFlow<TribeWorldBoss>(extraBufferCapacity = 64)
    private val giftStream = MutableSharedFlow<TribeGift>(extraBufferCapacity = 64)
    private val tribeDailyQuestStream = MutableSharedFlow<TribeDailyQuest>(extraBufferCapacity = 64)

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

    private fun ensureStarterHexes(tribeId: String): List<ExploredHex> {
        val hexMap = exploredHexesByTribe.getOrPut(tribeId) { mutableMapOf() }
        if (hexMap.isEmpty()) {
            WorldMapGenerator.starterHexes(tribeId).forEach { hex ->
                hexMap[hex.coordinate] = hex
            }
        }
        return hexMap.values.toList()
    }

    @OptIn(ExperimentalTime::class)
    private fun ensureOnboardingProgress(playerId: String): PlayerOnboardingProgress =
        onboardingByPlayerId.getOrPut(playerId) {
            PlayerOnboardingProgress(
                playerId = playerId,
                currentStepIndex = 1,
                stepProgress = 0L,
                completed = false,
                updatedAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
            )
        }

    @OptIn(ExperimentalTime::class)
    private fun ensureDailyChallengesForToday(playerId: String): Pair<String, List<PlayerDailyChallenge>> {
        val today = DailyChallengeCatalog.todayDateString(Clock.System.now().toEpochMilliseconds())
        val list = dailyChallengesByPlayerDate.getOrPut(playerId to today) {
            DailyChallengeCatalog.generateDefinitionsForDate(playerId, today)
                .map { def ->
                    PlayerDailyChallenge(
                        id = "daily-${nextIdCounter++}",
                        playerId = playerId,
                        challengeDate = today,
                        slot = def.slot,
                        challengeKey = def.key,
                        progress = 0L,
                        target = def.target,
                        claimed = false,
                    )
                }
                .toMutableList()
        }
        return today to list.sortedBy { it.slot.slotNumber }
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
        val lifetimeClaimedCrafts = craftingJobsById.values
            .count { it.playerId == player.id && it.claimed }
            .toLong()
        val onboardingProgress = ensureOnboardingProgress(player.id)
        val (todayDate, dailyChallenges) = ensureDailyChallengesForToday(player.id)
        val dailyChestClaimedToday = (player.id to todayDate) in dailyChestClaimsByPlayerDate

        val playerMemberships = memberships.filter { it.playerId == player.id }
        val personalMap = InventoryMap(playerInventories[player.id]?.toMap().orEmpty())

        val joinedTribes = playerMemberships.mapNotNull { tribesById[it.tribeId] }
        val activeTribe = joinedTribes.firstOrNull { it.id == preferredTribeId } ?: joinedTribes.firstOrNull()
        val activeMembership = activeTribe?.let { tribe ->
            playerMemberships.firstOrNull { it.tribeId == tribe.id }
        }

        val personalUnlockedAchievements = achievementsByCompositeKey.values
            .filter { it.scope == AchievementScope.PLAYER && it.ownerId == player.id }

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
                onboardingProgress = onboardingProgress,
                dailyChallenges = dailyChallenges,
                dailyChestClaimedToday = dailyChestClaimedToday,
                currentChallengeDate = todayDate,
                unlockedAchievements = personalUnlockedAchievements,
                lifetimeClaimedCraftsCount = lifetimeClaimedCrafts,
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
        val exploredHexes = ensureStarterHexes(activeTribe.id)
        val activeExpeditions = expeditionsById.values
            .filter { it.tribeId == activeTribe.id && !it.claimed }
            .sortedBy { it.finishesAtEpochMillis }
        val activityFeed = activityLogByTribe[activeTribe.id]
            ?.sortedByDescending { it.createdAtEpochMillis }
            ?.take(40)
            .orEmpty()
        val activeWorldBoss = ensureActiveWorldBoss(activeTribe.id, exploredHexes)
        val tribeMemberRows = memberships.filter { it.tribeId == activeTribe.id }
        val playersById = playersByUserId.values.associateBy { it.id }
        val tribeMembers = tribeMemberRows.map { member ->
            val memberPlayer = playersById[member.playerId]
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
        val tribeGifts = giftsById.values
            .filter { it.tribeId == activeTribe.id }
            .sortedByDescending { it.createdAtEpochMillis }
        val incomingGifts = tribeGifts.filter { it.recipientPlayerId == player.id && !it.claimed }
        val sentGifts = tribeGifts.filter { it.senderPlayerId == player.id }
        val fusionCodex = fusionCodexByTribe[activeTribe.id]?.values?.toList().orEmpty()
        val tribeUnlockedAchievements = achievementsByCompositeKey.values
            .filter { it.scope == AchievementScope.TRIBE && it.ownerId == activeTribe.id }
        val lifetimeDefeatedBosses = worldBossesByTribe[activeTribe.id]
            ?.count { it.defeated }
            ?.toLong() ?: 0L
        val sharedTribeQuests = ensureTribeDailyQuests(activeTribe.id, todayDate)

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
            exploredHexes = exploredHexes,
            activeExpeditions = activeExpeditions,
            tribeActivityFeed = activityFeed,
            activeWorldBoss = activeWorldBoss,
            tribeMembers = tribeMembers,
            playerHomestead = playerHomestead,
            incomingGifts = incomingGifts,
            sentGifts = sentGifts,
            fusionCodex = fusionCodex,
            onboardingProgress = onboardingProgress,
            dailyChallenges = dailyChallenges,
            dailyChestClaimedToday = dailyChestClaimedToday,
            currentChallengeDate = todayDate,
            unlockedAchievements = personalUnlockedAchievements + tribeUnlockedAchievements,
            sharedTribeQuests = sharedTribeQuests,
            lifetimeClaimedCraftsCount = lifetimeClaimedCrafts,
            lifetimeDefeatedBossesCount = lifetimeDefeatedBosses,
        )
    }

    private fun ensureTribeDailyQuests(
        tribeId: String,
        questDate: String,
    ): List<TribeDailyQuest> {
        val list = tribeDailyQuestsByTribeDate.getOrPut(tribeId to questDate) {
            SharedTribeQuestCatalog.all.map { def ->
                TribeDailyQuest(
                    id = "tribe-quest-${nextIdCounter++}",
                    tribeId = tribeId,
                    questDate = questDate,
                    slot = def.slotNumber,
                    questKey = def.key,
                    progress = 0L,
                    target = def.target,
                    claimedByPlayerIds = emptyList(),
                )
            }.toMutableList()
        }
        return list.sortedBy { it.slot }
    }

    @OptIn(ExperimentalTime::class)
    private fun ensureActiveWorldBoss(
        tribeId: String,
        exploredHexes: List<ExploredHex>,
    ): TribeWorldBoss {
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val (weekStart, weekEnd) = WorldBossCatalog.currentWeekWindow(nowMillis)
        val bosses = worldBossesByTribe.getOrPut(tribeId) { mutableListOf() }
        val existing = bosses.firstOrNull { it.weekStartsAtEpochMillis == weekStart }
        if (existing != null) {
            return existing
        }
        val weekIndex = WorldBossCatalog.weekIndexFor(nowMillis)
        val template = WorldBossCatalog.templateForWeek(weekIndex)
        val tier = WorldBossCatalog.highestUnlockedTier(exploredHexes)
        val scaledHp = WorldBossCatalog.scaledMaxHp(template, tier)
        val created = TribeWorldBoss(
            id = "boss-${nextIdCounter++}",
            tribeId = tribeId,
            bossKey = template.bossKey,
            bossName = template.bossName,
            tier = tier,
            maxHp = scaledHp,
            currentHp = scaledHp,
            weekStartsAtEpochMillis = weekStart,
            weekEndsAtEpochMillis = weekEnd,
            defeated = false,
            rewardClaimedBy = emptyList(),
        )
        bosses.add(created)
        return created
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

        val starterSpecies = PetSpeciesCatalog.BramblePup
        val starterPetId = "pet-${nextIdCounter++}"
        val starterEgg = Pet(
            id = starterPetId,
            originTribeId = tribe.id,
            name = "Mystery Egg",
            species = starterSpecies.speciesKey,
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = starterSpecies.rarity.hatchSteps,
            level = 1,
            rarity = starterSpecies.rarity,
            traits = PetTraitCatalog.rollStarterTraits("$starterPetId:${starterSpecies.speciesKey}"),
        )
        petsById[starterEgg.id] = starterEgg
        custodyByPetId[starterEgg.id] = PetCustody(
            petId = starterEgg.id,
            tribeId = tribe.id,
            custodianPlayerId = null,
            role = PetCustodyRole.SANCTUARY,
        )
        ensureStarterHexes(tribe.id)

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
        resolvedHexCoordinate: HexCoordinate?,
        adventureSummary: AdventureSummary?,
        staminaUpdate: StaminaUpdateResult?,
    ) {
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val storedPlayer = playersByUserId[player.userId] ?: result.updatedPlayer
        playersByUserId[player.userId] = result.updatedPlayer.copy(
            lastStepSyncEpochMillis = nowMillis,
            activeHexCoordinate = storedPlayer.activeHexCoordinate,
            campfireStamina = staminaUpdate?.staminaAfter ?: storedPlayer.campfireStamina,
            staminaUpdatedAtEpochMillis = staminaUpdate?.updatedAtEpochMillis ?: storedPlayer.staminaUpdatedAtEpochMillis,
            staminaStepRemainder = staminaUpdate?.nextStepRemainder ?: storedPlayer.staminaStepRemainder,
            arenaProgress = storedPlayer.arenaProgress,
            lastAdventureSummary = adventureSummary ?: storedPlayer.lastAdventureSummary,
        )

        if (resolvedHexCoordinate != null && result.stepsProcessed > 0L) {
            val hexMap = exploredHexesByTribe[tribeId]
            val existingHex = hexMap?.get(resolvedHexCoordinate)
            if (existingHex != null && !existingHex.isCitadel) {
                val updatedHex = existingHex.withAddedSteps(result.stepsProcessed)
                hexMap[resolvedHexCoordinate] = updatedHex
                hexStream.tryEmit(updatedHex)
            }
        }

        val skillMap = playerSkillsByPlayerId.getOrPut(player.id) { mutableMapOf() }
        result.skillXpGained.keys.forEach { skillType ->
            skillMap[skillType] = result.updatedSkills.skillOf(player.id, skillType)
        }

        val personalMap = playerInventories.getOrPut(player.id) { mutableMapOf() }
        result.resourceDrops.forEach { (key, delta) ->
            personalMap[key.dbKey] = (personalMap[key.dbKey] ?: 0L) + delta
        }
        result.bonusItemDrops.forEach { (itemId, delta) ->
            if (delta > 0L) {
                personalMap[itemId] = (personalMap[itemId] ?: 0L) + delta
            }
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

    override suspend fun updateActiveAdventureHex(
        playerId: String,
        coordinate: HexCoordinate,
    ) {
        val entry = playersByUserId.entries.firstOrNull { it.value.id == playerId } ?: return
        playersByUserId[entry.key] = entry.value.copy(activeHexCoordinate = coordinate)
    }

    override suspend fun dismissAdventureSummary(playerId: String) {
        val entry = playersByUserId.entries.firstOrNull { it.value.id == playerId } ?: return
        playersByUserId[entry.key] = entry.value.copy(lastAdventureSummary = null)
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun consumeTrailblazersStew(
        playerId: String,
        cozyBedLevel: Int,
    ): Int {
        val entry = playersByUserId.entries.firstOrNull { it.value.id == playerId }
            ?: error("Player profile not found.")
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        val stewKey = com.kinhearth.domain.catalog.StaminaConsumableItem.TrailblazersStew.id
        val currentQty = personalMap[stewKey] ?: 0L
        require(currentQty >= 1L) { "No Trailblazer's Stew remaining in your pack." }
        personalMap[stewKey] = currentQty - 1L

        val currentPlayer = entry.value
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val effectiveBedLevel = homesteadsByPlayerId[playerId]?.cozyBedLevel ?: cozyBedLevel
        val update = StaminaCalculator.restoreFromStew(
            storedStamina = currentPlayer.campfireStamina,
            staminaUpdatedAtEpochMillis = currentPlayer.staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowMillis,
            restoreAmount = StaminaCalculator.TRAILBLAZERS_STEW_RESTORE,
            cozyBedLevel = effectiveBedLevel,
            stepRemainder = currentPlayer.staminaStepRemainder,
        )
        playersByUserId[entry.key] = currentPlayer.copy(
            campfireStamina = update.staminaAfter,
            staminaUpdatedAtEpochMillis = update.updatedAtEpochMillis,
        )
        return update.staminaAfter
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun persistArenaSkirmish(
        player: Player,
        resolution: ArenaSkirmishResolution,
        staminaCost: Int,
        maxStamina: Int,
        cozyBedLevel: Int,
        currentPersonalInventory: InventoryMap,
        updatedCombatSkill: PlayerSkill,
    ): Int {
        val entry = playersByUserId.entries.firstOrNull { it.value.id == player.id }
            ?: error("Player profile not found.")
        val storedPlayer = entry.value
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val effectiveBedLevel = homesteadsByPlayerId[player.id]?.cozyBedLevel ?: cozyBedLevel
        val spend = StaminaCalculator.spendForSkirmish(
            storedStamina = storedPlayer.campfireStamina,
            staminaUpdatedAtEpochMillis = storedPlayer.staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowMillis,
            cost = staminaCost,
            cozyBedLevel = effectiveBedLevel,
            stepRemainder = storedPlayer.staminaStepRemainder,
        )
        val newXp = storedPlayer.xp + resolution.xpGained
        val newLevel = LevelProgression.levelForTotalXp(newXp)
        playersByUserId[entry.key] = storedPlayer.copy(
            xp = newXp,
            level = newLevel,
            campfireStamina = spend.staminaAfter,
            staminaUpdatedAtEpochMillis = spend.updatedAtEpochMillis,
            arenaProgress = resolution.updatedArenaProgress,
        )

        val skillMap = playerSkillsByPlayerId.getOrPut(player.id) { mutableMapOf() }
        skillMap[SkillType.SLAYING] = updatedCombatSkill

        val personalMap = playerInventories.getOrPut(player.id) { mutableMapOf() }
        resolution.rawItemDrops.forEach { (itemKey, qty) ->
            if (qty > 0L) {
                personalMap[itemKey] = (personalMap[itemKey] ?: 0L) + qty
            }
        }
        return spend.staminaAfter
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
        require(
            target.tribeId == tribeId &&
                target.role != PetCustodyRole.EXPEDITION &&
                target.role != PetCustodyRole.CAMP_FORAGING &&
                (target.custodianPlayerId == null || target.custodianPlayerId == player.id)
        ) {
            "Pet is unavailable, on an expedition or foraging slot, or currently held by another tribe member."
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

    override suspend fun setEquipmentRunes(
        playerId: String,
        slot: EquipmentSlot,
        socketedRuneIds: List<String>,
        consumedRuneKey: String?,
        refundedRuneKey: String?,
        updatedInventory: InventoryMap,
    ) {
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        if (consumedRuneKey != null) {
            personalMap[consumedRuneKey] = updatedInventory.quantityOf(consumedRuneKey).coerceAtLeast(0L)
        }
        if (refundedRuneKey != null) {
            personalMap[refundedRuneKey] = updatedInventory.quantityOf(refundedRuneKey).coerceAtLeast(0L)
        }
        val eqMap = playerEquipmentByPlayerId[playerId] ?: return
        val existing = eqMap[slot] ?: return
        eqMap[slot] = existing.copy(socketedRuneIds = socketedRuneIds)
    }

    override suspend fun savePlayerSkill(
        playerId: String,
        updatedSkill: PlayerSkill,
    ) {
        val skillMap = playerSkillsByPlayerId.getOrPut(playerId) { mutableMapOf() }
        skillMap[updatedSkill.skillType] = updatedSkill
    }

    override suspend fun startCraftingJob(
        playerId: String,
        recipeKey: String,
        updatedPersonalInventory: InventoryMap,
        spentItemIds: Set<String>,
        startedAtEpochMillis: Long,
        finishesAtEpochMillis: Long,
    ): CraftingJob {
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        spentItemIds.forEach { itemId ->
            personalMap[itemId] = updatedPersonalInventory.quantityOf(itemId)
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
        oreCost: Long,
        berryCost: Long,
        starlightShardCost: Long,
    ): Int {
        require(woodCost >= 0L && stoneCost >= 0L && oreCost >= 0L && berryCost >= 0L && starlightShardCost >= 0L) {
            "Upgrade costs cannot be negative."
        }
        val tribeMap = tribeInventories.getOrPut(tribeId) { mutableMapOf() }
        val woodHave = tribeMap[ItemKey.OAK_WOOD.dbKey] ?: 0L
        val stoneHave = tribeMap[ItemKey.RIVER_STONE.dbKey] ?: 0L
        val oreHave = tribeMap[ItemKey.IRON_ORE.dbKey] ?: 0L
        val berryHave = tribeMap[ItemKey.SUNBERRY.dbKey] ?: 0L
        val shardsHave = tribeMap[ArenaRewardItem.StarlightShard.id] ?: 0L

        require(woodHave >= woodCost) { "Insufficient Tribe Oak Wood." }
        require(stoneHave >= stoneCost) { "Insufficient Tribe River Stone." }
        require(oreHave >= oreCost) { "Insufficient Tribe Iron Ore." }
        require(berryHave >= berryCost) { "Insufficient Tribe Sunberries." }
        require(shardsHave >= starlightShardCost) { "Insufficient Tribe Starlight Shards." }

        if (woodCost > 0L) tribeMap[ItemKey.OAK_WOOD.dbKey] = woodHave - woodCost
        if (stoneCost > 0L) tribeMap[ItemKey.RIVER_STONE.dbKey] = stoneHave - stoneCost
        if (oreCost > 0L) tribeMap[ItemKey.IRON_ORE.dbKey] = oreHave - oreCost
        if (berryCost > 0L) tribeMap[ItemKey.SUNBERRY.dbKey] = berryHave - berryCost
        if (starlightShardCost > 0L) tribeMap[ArenaRewardItem.StarlightShard.id] = shardsHave - starlightShardCost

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
        donateItemToTribe(tribeId = tribeId, itemId = itemKey.dbKey, amount = amount)
    }

    override suspend fun donateItemToTribe(
        tribeId: String,
        itemId: String,
        amount: Long,
    ) {
        require(amount > 0L) { "Donation amount must be positive." }
        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
            ?: error("Not authenticated")
        val player = playersByUserId[activeUser.userId] ?: error("Player profile missing")
        val personalMap = playerInventories.getOrPut(player.id) { mutableMapOf() }
        val currentQty = personalMap[itemId] ?: 0L
        require(currentQty >= amount) { "Insufficient personal inventory for $itemId." }

        personalMap[itemId] = currentQty - amount
        val tribeMap = tribeInventories.getOrPut(tribeId) { mutableMapOf() }
        tribeMap[itemId] = (tribeMap[itemId] ?: 0L) + amount
    }

    override suspend fun renamePet(petId: String, newName: String) {
        val cleanName = newName.trim()
        require(cleanName.isNotBlank()) { "Pet name cannot be blank." }
        val existing = petsById[petId] ?: error("Pet not found.")
        petsById[petId] = existing.copy(name = cleanName)
    }

    override suspend fun adoptSanctuaryEgg(
        playerId: String,
        tribeId: String,
        species: String,
        updatedSunberryCount: Long,
    ): Pet {
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        personalMap[ItemKey.SUNBERRY.dbKey] = updatedSunberryCount.coerceAtLeast(0L)

        return createSanctuaryEggEntity(playerId = playerId, tribeId = tribeId, species = species)
    }

    override suspend fun adoptSanctuaryEggWithShards(
        playerId: String,
        tribeId: String,
        species: String,
        updatedEggShardCount: Long,
    ): Pet {
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        personalMap[ProgressionMaterialItem.EggShard.id] = updatedEggShardCount.coerceAtLeast(0L)

        return createSanctuaryEggEntity(playerId = playerId, tribeId = tribeId, species = species)
    }

    private fun createSanctuaryEggEntity(
        playerId: String,
        tribeId: String,
        species: String,
    ): Pet {
        val speciesInfo = PetSpeciesCatalog.infoFor(species)
        val eggId = "pet-${nextIdCounter++}"
        val egg = Pet(
            id = eggId,
            originTribeId = tribeId,
            name = "Mystery Egg",
            species = speciesInfo.speciesKey,
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = speciesInfo.rarity.hatchSteps,
            level = 1,
            rarity = speciesInfo.rarity,
            traits = PetTraitCatalog.rollStarterTraits("$eggId:${speciesInfo.speciesKey}"),
        )
        petsById[egg.id] = egg
        custodyByPetId[egg.id] = PetCustody(
            petId = egg.id,
            tribeId = tribeId,
            custodianPlayerId = null,
            role = PetCustodyRole.SANCTUARY,
        )
        return egg
    }

    override suspend fun assignPetToCampForaging(tribeId: String, petId: String) {
        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
            ?: error("Not authenticated")
        val player = playersByUserId[activeUser.userId] ?: error("Player profile missing")
        val sanctuaryLv = tribeBuildingsByTribeId[tribeId]?.get(BuildingType.PET_SANCTUARY)?.level ?: 1
        val maxSlots = CampForagingResolver.maxSlotsForSanctuaryLevel(sanctuaryLv)
        val currentlyAssigned = custodyByPetId.values.count {
            it.tribeId == tribeId &&
                it.custodianPlayerId == player.id &&
                it.role == PetCustodyRole.CAMP_FORAGING
        }
        require(currentlyAssigned < maxSlots) {
            "All $maxSlots Camp Foraging slots are occupied. Upgrade Pet Sanctuary to unlock more!"
        }
        val pet = petsById[petId] ?: error("Pet not found.")
        require(!pet.isEgg) { "Hatch this egg before assigning it to Camp Foraging." }
        val custody = custodyByPetId[petId] ?: error("Pet custody not found.")
        require(
            custody.tribeId == tribeId &&
                custody.role == PetCustodyRole.SANCTUARY &&
                custody.custodianPlayerId == null
        ) {
            "Only resting Sanctuary pets can be assigned to Camp Foraging."
        }
        custodyByPetId[petId] = custody.copy(
            custodianPlayerId = player.id,
            role = PetCustodyRole.CAMP_FORAGING,
        )
    }

    override suspend fun removePetFromCampForaging(tribeId: String, petId: String) {
        val custody = custodyByPetId[petId] ?: return
        if (custody.tribeId == tribeId && custody.role == PetCustodyRole.CAMP_FORAGING) {
            custodyByPetId[petId] = custody.copy(
                custodianPlayerId = null,
                role = PetCustodyRole.SANCTUARY,
            )
        }
    }

    override suspend fun updateIncubatorPets(updatedPets: List<Pet>) {
        updatedPets.forEach { pet ->
            petsById[pet.id] = pet
        }
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun unlockTribeHex(
        tribeId: String,
        coordinate: HexCoordinate,
        biome: HexBiome,
        tier: Int,
        scoutingCost: Long,
    ) {
        require(scoutingCost >= 0L) { "Scouting cost cannot be negative." }
        val hexMap = exploredHexesByTribe.getOrPut(tribeId) { mutableMapOf() }
        require(!hexMap.containsKey(coordinate)) { "Target hex is already unlocked." }
        require(hexMap.keys.any { it.isAdjacentTo(coordinate) }) {
            "Target hex must be adjacent to an explored hex."
        }

        val tribeMap = tribeInventories.getOrPut(tribeId) { mutableMapOf() }
        val scoutingHave = tribeMap[ItemKey.SCOUTING_POINTS.dbKey] ?: 0L
        require(scoutingHave >= scoutingCost) { "Insufficient Tribe Scouting Points." }
        tribeMap[ItemKey.SCOUTING_POINTS.dbKey] = scoutingHave - scoutingCost

        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
        val player = activeUser?.let { playersByUserId[it.userId] }
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val newHex = ExploredHex(
            tribeId = tribeId,
            coordinate = coordinate,
            biome = biome,
            tier = tier,
            unlockedByPlayerId = player?.id,
            unlockedAtEpochMillis = nowMillis,
        )
        hexMap[coordinate] = newHex
        hexStream.tryEmit(newHex)

        val actorName = player?.displayName ?: "A Trailblazer"
        val cleanBiome = biome.dbKey.replace('_', ' ')
        logTribeActivity(
            tribeId = tribeId,
            actorPlayerId = player?.id,
            eventType = "hex_unlocked",
            summary = "$actorName cleared a Tier $tier $cleanBiome hex!",
        )
    }

    override suspend fun dispatchPetExpedition(
        tribeId: String,
        petId: String,
        dispatchedByPlayerId: String,
        targetCoordinate: HexCoordinate,
        startedAtEpochMillis: Long,
        finishesAtEpochMillis: Long,
    ): PetExpedition {
        val custody = custodyByPetId[petId] ?: error("Pet custody not found.")
        require(custody.role == PetCustodyRole.SANCTUARY && custody.custodianPlayerId == null) {
            "Only resting Sanctuary pets can be dispatched on expeditions."
        }
        custodyByPetId[petId] = custody.copy(
            custodianPlayerId = null,
            role = PetCustodyRole.EXPEDITION,
        )
        val expedition = PetExpedition(
            id = "exp-${nextIdCounter++}",
            tribeId = tribeId,
            petId = petId,
            dispatchedByPlayerId = dispatchedByPlayerId,
            targetCoordinate = targetCoordinate,
            startedAtEpochMillis = startedAtEpochMillis,
            finishesAtEpochMillis = finishesAtEpochMillis,
            claimed = false,
        )
        expeditionsById[expedition.id] = expedition
        return expedition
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
        val existing = expeditionsById[expeditionId] ?: error("Expedition not found.")
        expeditionsById[expeditionId] = existing.copy(claimed = true)

        val custody = custodyByPetId[updatedPet.id]
        if (custody != null) {
            custodyByPetId[updatedPet.id] = custody.copy(
                custodianPlayerId = null,
                role = PetCustodyRole.SANCTUARY,
            )
        }
        petsById[updatedPet.id] = updatedPet

        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        resourceDrops.forEach { (key, delta) ->
            personalMap[key.dbKey] = currentPersonalInventory.quantityOf(key) + delta
        }

        val skillMap = playerSkillsByPlayerId.getOrPut(playerId) { mutableMapOf() }
        skillMap[updatedBeastTamingSkill.skillType] = updatedBeastTamingSkill
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun logTribeActivity(
        tribeId: String,
        actorPlayerId: String?,
        eventType: String,
        summary: String,
    ) {
        val event = TribeActivityEvent(
            id = "act-${nextIdCounter++}",
            tribeId = tribeId,
            actorPlayerId = actorPlayerId,
            eventType = eventType,
            summary = summary,
            createdAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
        )
        activityLogByTribe.getOrPut(tribeId) { mutableListOf() }.add(event)
        activityStream.tryEmit(event)
    }

    override fun observeTribeActivity(tribeId: String): Flow<TribeActivityEvent> =
        activityStream.filter { it.tribeId == tribeId }

    override fun observeExploredHexes(tribeId: String): Flow<ExploredHex> =
        hexStream.filter { it.tribeId == tribeId }

    @OptIn(ExperimentalTime::class)
    override suspend fun dealWorldBossDamage(
        bossId: String,
        damage: Long,
    ): TribeWorldBoss {
        require(damage > 0L) { "Damage must be positive." }
        for ((tribeId, list) in worldBossesByTribe) {
            val index = list.indexOfFirst { it.id == bossId }
            if (index >= 0) {
                val boss = list[index]
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                if (boss.defeated || boss.isExpiredAt(nowMillis)) {
                    return boss
                }
                val newHp = (boss.currentHp - damage).coerceAtLeast(0L)
                val nowDefeated = newHp == 0L
                val updated = boss.copy(
                    currentHp = newHp,
                    defeated = nowDefeated,
                )
                list[index] = updated
                worldBossStream.tryEmit(updated)

                if (nowDefeated) {
                    val activeUser = _sessionState.value as? AuthSessionState.Authenticated
                    val player = activeUser?.let { playersByUserId[it.userId] }
                    val actorName = player?.displayName ?: "A Trailblazer"
                    logTribeActivity(
                        tribeId = tribeId,
                        actorPlayerId = player?.id,
                        eventType = "boss_defeated",
                        summary = "$actorName dealt the final blow to Tier ${updated.tier} ${updated.bossName}! Claim your Boss Chest!",
                    )
                }
                return updated
            }
        }
        error("World Boss not found.")
    }

    override suspend fun claimWorldBossReward(
        playerId: String,
        tribeId: String,
        bossId: String,
        reward: BossChestReward,
        currentPersonalInventory: InventoryMap,
        updatedPlayer: Player,
    ): TribeWorldBoss {
        val list = worldBossesByTribe[tribeId] ?: error("World Boss not found.")
        val index = list.indexOfFirst { it.id == bossId }
        require(index >= 0) { "World Boss not found." }
        val boss = list[index]
        require(boss.defeated) { "World Boss must be defeated before claiming the Boss Chest." }
        require(!boss.hasClaimedReward(playerId)) { "Boss Chest already claimed by this player." }

        val updatedBoss = boss.copy(rewardClaimedBy = boss.rewardClaimedBy + playerId)
        list[index] = updatedBoss
        worldBossStream.tryEmit(updatedBoss)

        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        reward.materials.forEach { (key, delta) ->
            personalMap[key.dbKey] = currentPersonalInventory.quantityOf(key) + delta
        }
        playersByUserId[updatedPlayer.userId] = updatedPlayer

        val chestSpeciesInfo = PetSpeciesCatalog.infoFor(reward.bonusEggSpeciesKey)
        val bonusEggId = "pet-${nextIdCounter++}"
        val bonusEgg = Pet(
            id = bonusEggId,
            originTribeId = tribeId,
            name = "Mystery Egg",
            species = chestSpeciesInfo.speciesKey,
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = chestSpeciesInfo.rarity.hatchSteps,
            level = 1,
            rarity = chestSpeciesInfo.rarity,
            traits = PetTraitCatalog.rollStarterTraits("$bonusEggId:${chestSpeciesInfo.speciesKey}"),
        )
        petsById[bonusEgg.id] = bonusEgg
        custodyByPetId[bonusEgg.id] = PetCustody(
            petId = bonusEgg.id,
            tribeId = tribeId,
            custodianPlayerId = null,
            role = PetCustodyRole.SANCTUARY,
        )
        return updatedBoss
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun fuseTribePets(
        tribeId: String,
        petAId: String,
        petBId: String,
        newName: String,
        resultSpecies: String,
        resultRarity: PetRarity,
        inheritedTraits: List<String>,
    ): Pet {
        require(petAId != petBId) { "Select two distinct companions to fuse." }
        val cleanName = newName.trim()
        require(cleanName.isNotBlank()) { "Hybrid companion name cannot be blank." }
        val cleanSpecies = resultSpecies.trim()
        require(cleanSpecies.isNotBlank()) { "Hybrid species cannot be blank." }

        val petA = petsById[petAId] ?: error("First companion not found.")
        val petB = petsById[petBId] ?: error("Second companion not found.")
        val custodyA = custodyByPetId[petAId] ?: error("First companion custody not found.")
        val custodyB = custodyByPetId[petBId] ?: error("Second companion custody not found.")

        require(
            petA.originTribeId == tribeId &&
                petB.originTribeId == tribeId &&
                custodyA.tribeId == tribeId &&
                custodyB.tribeId == tribeId &&
                custodyA.role == PetCustodyRole.SANCTUARY &&
                custodyB.role == PetCustodyRole.SANCTUARY &&
                custodyA.custodianPlayerId == null &&
                custodyB.custodianPlayerId == null &&
                petA.stage == PetStage.ADULT &&
                petB.stage == PetStage.ADULT
        ) {
            "Both pets must be resting in the Tribe Sanctuary and at Adult stage (Lv. 20+) to fuse."
        }

        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
        val player = activeUser?.let { playersByUserId[it.userId] }
        val fusionCosts = PetFusionCatalog.fusionCost(resultRarity)
        if (player != null) {
            val personalMap = playerInventories.getOrPut(player.id) { mutableMapOf() }
            fusionCosts.forEach { (itemId, required) ->
                val have = personalMap[itemId] ?: 0L
                require(have >= required) {
                    "Need $required $itemId for Pet Fusion (have $have)."
                }
            }
            fusionCosts.forEach { (itemId, cost) ->
                personalMap[itemId] = (personalMap[itemId] ?: 0L) - cost
            }
        }

        petsById.remove(petAId)
        petsById.remove(petBId)
        custodyByPetId.remove(petAId)
        custodyByPetId.remove(petBId)

        val hybridEgg = Pet(
            id = "pet-${nextIdCounter++}",
            originTribeId = tribeId,
            name = cleanName,
            species = cleanSpecies,
            stage = PetStage.EGG,
            bondXp = 0L,
            hatchStepsRemaining = resultRarity.hatchSteps,
            level = 1,
            rarity = resultRarity,
            traits = inheritedTraits,
        )
        petsById[hybridEgg.id] = hybridEgg
        custodyByPetId[hybridEgg.id] = PetCustody(
            petId = hybridEgg.id,
            tribeId = tribeId,
            custodianPlayerId = null,
            role = PetCustodyRole.SANCTUARY,
        )
        val codexMap = fusionCodexByTribe.getOrPut(tribeId) { mutableMapOf() }
        val isNewDiscovery = !codexMap.containsKey(cleanSpecies)
        if (isNewDiscovery) {
            codexMap[cleanSpecies] = TribeFusionCodexEntry(
                tribeId = tribeId,
                resultSpecies = cleanSpecies,
                parentASpecies = petA.speciesInfo.speciesKey,
                parentBSpecies = petB.speciesInfo.speciesKey,
                discoveredByPlayerId = player?.id,
                discoveredAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
            )
        }

        val actorName = player?.displayName ?: "A Beast-Tamer"
        val summary = if (isNewDiscovery) {
            "$actorName discovered a mysterious new hybrid egg via Pet Fusion!"
        } else {
            "$actorName fused ${petA.name} & ${petB.name} into a ${cleanSpecies.replace('_', ' ')} Egg!"
        }
        logTribeActivity(
            tribeId = tribeId,
            actorPlayerId = player?.id,
            eventType = "pet_fused",
            summary = summary,
        )
        return hybridEgg
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun ascendTribePet(
        playerId: String,
        tribeId: String,
        petId: String,
        essenceKey: String,
        essenceCost: Int,
        shardCost: Int,
        updatedPet: Pet,
        updatedBondingSkill: PlayerSkill,
    ): Pet {
        val existing = petsById[petId] ?: error("Companion not found.")
        require(existing.originTribeId == tribeId) { "Companion does not belong to your tribe." }
        require(!existing.isAscended && existing.stage == PetStage.ADULT && existing.level >= PetProgression.MAX_PET_LEVEL) {
            "Only un-ascended Adult Lv.50 companions can Ascend."
        }
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        val shards = personalMap[ArenaRewardItem.StarlightShard.id] ?: 0L
        val essences = personalMap[essenceKey] ?: 0L
        require(shards >= shardCost && essences >= essenceCost) {
            "Insufficient Starlight Shards or Elemental Essence for Ascension."
        }
        personalMap[ArenaRewardItem.StarlightShard.id] = shards - shardCost
        personalMap[essenceKey] = essences - essenceCost

        petsById[petId] = updatedPet
        val skillMap = playerSkillsByPlayerId.getOrPut(playerId) { mutableMapOf() }
        skillMap[updatedBondingSkill.skillType] = updatedBondingSkill

        val speciesKey = updatedPet.speciesInfo.speciesKey
        val codexMap = fusionCodexByTribe.getOrPut(tribeId) { mutableMapOf() }
        val prevCodex = codexMap[speciesKey]
        codexMap[speciesKey] = prevCodex?.copy(ascendedDiscovered = true)
            ?: TribeFusionCodexEntry(
                tribeId = tribeId,
                resultSpecies = speciesKey,
                parentASpecies = speciesKey,
                parentBSpecies = speciesKey,
                discoveredByPlayerId = playerId,
                discoveredAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
                ascendedDiscovered = true,
            )

        val playerName = playersByUserId.values.firstOrNull { it.id == playerId }?.displayName ?: "A Tamer"
        logTribeActivity(
            tribeId = tribeId,
            actorPlayerId = playerId,
            eventType = "pet_ascended",
            summary = "$playerName Ascended ${updatedPet.name} (${updatedPet.speciesInfo.displayName})!",
        )
        return updatedPet
    }

    override fun observeWorldBoss(tribeId: String): Flow<TribeWorldBoss> =
        worldBossStream.filter { it.tribeId == tribeId }

    override suspend fun fastForwardExpeditionForSandbox(
        expeditionId: String,
        nowEpochMillis: Long,
    ) {
        val existing = expeditionsById[expeditionId] ?: return
        expeditionsById[expeditionId] = existing.copy(
            finishesAtEpochMillis = minOf(existing.finishesAtEpochMillis, nowEpochMillis),
        )
    }

    override suspend fun updateCombatGambit(
        playerId: String,
        gambit: CombatGambit,
    ) {
        val existing = playersByUserId.values.firstOrNull { it.id == playerId } ?: return
        playersByUserId[existing.userId] = existing.copy(combatGambit = gambit.sanitized())
    }

    override suspend fun updateHeroCustomization(
        playerId: String,
        bodyType: HeroBodyType,
        accentHex: String,
    ) {
        val existing = playersByUserId.values.firstOrNull { it.id == playerId } ?: return
        playersByUserId[existing.userId] = existing.copy(
            heroBodyType = bodyType,
            heroAccentHex = HeroCustomizationPalette.sanitizeAccentHex(accentHex),
        )
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun upsertPlayerHomestead(
        homestead: PlayerHomestead,
        updatedPersonalInventory: InventoryMap?,
        spentItemIds: Set<String>,
    ): PlayerHomestead {
        if (updatedPersonalInventory != null && spentItemIds.isNotEmpty()) {
            val personalMap = playerInventories.getOrPut(homestead.playerId) { mutableMapOf() }
            spentItemIds.forEach { itemId ->
                personalMap[itemId] = updatedPersonalInventory.quantityOf(itemId)
            }
        }
        val normalized = homestead.copy(
            cabinTier = homestead.cabinTier.coerceIn(1, HomesteadCatalog.MAX_CABIN_TIER),
            achievementPoints = homestead.achievementPoints.coerceAtLeast(0),
            cozyBedLevel = homestead.cozyBedLevel.coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL),
            alchemistShelfLevel = homestead.alchemistShelfLevel.coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL),
            explorersDeskLevel = homestead.explorersDeskLevel.coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL),
            petCushionLevel = homestead.petCushionLevel.coerceIn(1, HomesteadCatalog.MAX_FURNITURE_LEVEL),
            updatedAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
        )
        homesteadsByPlayerId[homestead.playerId] = normalized
        return normalized
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun upgradeHomesteadFurniture(
        playerId: String,
        furnitureType: HomesteadFurnitureType,
        pointCost: Int,
    ): Int {
        require(pointCost > 0) { "Point cost must be positive." }
        val existing = homesteadsByPlayerId[playerId] ?: PlayerHomestead(playerId = playerId)
        val currentLevel = existing.furnitureLevel(furnitureType)
        require(currentLevel < HomesteadCatalog.MAX_FURNITURE_LEVEL) {
            "${furnitureType.displayName} is already at maximum level."
        }
        require(existing.achievementPoints >= pointCost) {
            "Insufficient Achievement Points."
        }
        val nextLevel = currentLevel + 1
        homesteadsByPlayerId[playerId] = existing
            .copy(
                achievementPoints = existing.achievementPoints - pointCost,
                updatedAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
            )
            .withFurnitureLevel(furnitureType, nextLevel)
        return nextLevel
    }

    override suspend fun upsertOnboardingProgress(progress: PlayerOnboardingProgress) {
        onboardingByPlayerId[progress.playerId] = progress
    }

    override suspend fun upsertDailyChallenges(challenges: List<PlayerDailyChallenge>) {
        challenges.forEach { challenge ->
            val list = dailyChallengesByPlayerDate.getOrPut(challenge.playerId to challenge.challengeDate) {
                mutableListOf()
            }
            val idx = list.indexOfFirst { it.id == challenge.id || it.slot == challenge.slot }
            if (idx >= 0) {
                list[idx] = challenge
            } else {
                list.add(challenge)
            }
        }
    }

    override suspend fun claimDailyChallengeReward(
        playerId: String,
        challengeId: String,
        rewardItemId: String,
        updatedItemQuantity: Long,
    ) {
        val list = dailyChallengesByPlayerDate.values.firstOrNull { entries ->
            entries.any { it.id == challengeId && it.playerId == playerId }
        } ?: error("Daily challenge not found.")
        val idx = list.indexOfFirst { it.id == challengeId }
        val challenge = list[idx]
        require(challenge.isCompleted) { "Complete this challenge before claiming." }
        require(!challenge.claimed) { "Challenge reward already claimed." }
        list[idx] = challenge.copy(claimed = true)

        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        personalMap[rewardItemId] = updatedItemQuantity.coerceAtLeast(0L)
    }

    override suspend fun claimDailySupplyChest(
        playerId: String,
        tribeId: String,
        challengeDate: String,
        rewardItems: Map<String, Long>,
        currentPersonalInventory: InventoryMap,
        scoutingPoints: Long,
        currentTribeInventory: InventoryMap,
    ) {
        val list = dailyChallengesByPlayerDate[playerId to challengeDate] ?: emptyList()
        require(list.size == 3 && list.all { it.isCompleted }) {
            "Complete all 3 Daily Challenges before opening the Supply Chest."
        }
        require((playerId to challengeDate) !in dailyChestClaimsByPlayerDate) {
            "Daily Supply Chest already claimed today."
        }
        dailyChestClaimsByPlayerDate.add(playerId to challengeDate)
        grantPersonalRewards(
            playerId = playerId,
            tribeId = tribeId,
            rewardItems = rewardItems,
            currentPersonalInventory = currentPersonalInventory,
            scoutingPoints = scoutingPoints,
            currentTribeInventory = currentTribeInventory,
        )
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun recordUnlockedAchievements(
        playerId: String,
        achievements: List<UnlockedAchievement>,
        achievementPointsAwarded: Int,
    ) {
        var addedCount = 0
        achievements.forEach { entry ->
            val key = "${entry.scope.dbKey}:${entry.ownerId}:${entry.achievementKey}:${entry.tier.tierNumber}"
            if (!achievementsByCompositeKey.containsKey(key)) {
                achievementsByCompositeKey[key] = entry
                addedCount += 1
            }
        }
        if (addedCount > 0 && achievementPointsAwarded > 0) {
            val existing = homesteadsByPlayerId[playerId] ?: PlayerHomestead(playerId = playerId)
            homesteadsByPlayerId[playerId] = existing.copy(
                achievementPoints = existing.achievementPoints + achievementPointsAwarded,
                updatedAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
            )
        }
    }

    override suspend fun grantPersonalRewards(
        playerId: String,
        tribeId: String?,
        rewardItems: Map<String, Long>,
        currentPersonalInventory: InventoryMap,
        scoutingPoints: Long,
        currentTribeInventory: InventoryMap,
    ) {
        val personalMap = playerInventories.getOrPut(playerId) { mutableMapOf() }
        rewardItems.forEach { (itemId, qty) ->
            if (qty > 0L) {
                personalMap[itemId] = currentPersonalInventory.quantityOf(itemId) + qty
            }
        }
        if (tribeId != null && scoutingPoints > 0L) {
            val tribeMap = tribeInventories.getOrPut(tribeId) { mutableMapOf() }
            tribeMap[ItemKey.SCOUTING_POINTS.dbKey] =
                currentTribeInventory.quantityOf(ItemKey.SCOUTING_POINTS) + scoutingPoints
        }
    }

    override suspend fun sendTribeGift(
        tribeId: String,
        recipientPlayerId: String,
        itemKey: String,
        quantity: Long,
        message: String,
    ): TribeGift {
        throw IllegalStateException("Direct player-to-player item trading is disabled to preserve progression pacing.")
    }

    override suspend fun claimTribeGift(giftId: String): TribeGift {
        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
            ?: error("Not authenticated")
        val recipient = playersByUserId[activeUser.userId] ?: error("Player profile missing")
        val existing = giftsById[giftId] ?: error("Gift not found.")
        require(existing.recipientPlayerId == recipient.id) { "Only the recipient can claim this gift." }
        require(!existing.claimed) { "Gift has already been claimed." }
        require(memberships.any { it.tribeId == existing.tribeId && it.playerId == recipient.id }) {
            "Not a member of this tribe."
        }

        val claimed = existing.copy(claimed = true)
        giftsById[giftId] = claimed
        val recipientInv = playerInventories.getOrPut(recipient.id) { mutableMapOf() }
        recipientInv[claimed.itemKey] = (recipientInv[claimed.itemKey] ?: 0L) + claimed.quantity
        return claimed
    }

    override fun observeTribeGifts(tribeId: String, recipientPlayerId: String): Flow<TribeGift> =
        giftStream.filter { it.tribeId == tribeId && it.recipientPlayerId == recipientPlayerId && !it.claimed }

    override suspend fun contributeToTribeDailyQuest(
        tribeId: String,
        questDate: String,
        questKey: String,
        delta: Long,
    ): TribeDailyQuest {
        ensureTribeDailyQuests(tribeId, questDate)
        val list = tribeDailyQuestsByTribeDate.getValue(tribeId to questDate)
        val idx = list.indexOfFirst { it.questKey == questKey }
        require(idx >= 0) { "Tribe daily quest '$questKey' not found." }
        val existing = list[idx]
        val updated = existing.copy(
            progress = (existing.progress + delta.coerceAtLeast(0L)).coerceAtMost(existing.target),
        )
        list[idx] = updated
        tribeDailyQuestStream.tryEmit(updated)
        return updated
    }

    override suspend fun claimTribeDailyQuestReward(
        questId: String,
        rewardItems: Map<String, Long>,
    ): TribeDailyQuest {
        val activeUser = _sessionState.value as? AuthSessionState.Authenticated
            ?: error("Not authenticated")
        val player = playersByUserId[activeUser.userId] ?: error("Player profile missing")
        val list = tribeDailyQuestsByTribeDate.values.firstOrNull { entries ->
            entries.any { it.id == questId }
        } ?: error("Shared daily quest not found.")
        val idx = list.indexOfFirst { it.id == questId }
        val quest = list[idx]
        require(memberships.any { it.tribeId == quest.tribeId && it.playerId == player.id }) {
            "Not a member of this tribe."
        }
        require(quest.isCompleted) { "Shared Tribe Quest is not yet complete." }
        require(!quest.hasClaimed(player.id)) { "You have already claimed this Shared Tribe Quest reward." }

        val updated = quest.copy(claimedByPlayerIds = quest.claimedByPlayerIds + player.id)
        list[idx] = updated
        val personalMap = playerInventories.getOrPut(player.id) { mutableMapOf() }
        rewardItems.forEach { (itemId, qty) ->
            if (qty > 0L) {
                personalMap[itemId] = (personalMap[itemId] ?: 0L) + qty
            }
        }
        tribeDailyQuestStream.tryEmit(updated)
        return updated
    }

    override fun observeTribeDailyQuests(tribeId: String): Flow<TribeDailyQuest> =
        tribeDailyQuestStream.filter { it.tribeId == tribeId }

    @OptIn(ExperimentalTime::class)
    override suspend fun addSandboxTribeMember(
        tribeId: String,
        displayName: String,
    ): TribeMemberProfile {
        val cleanName = displayName.trim().ifBlank { "Willow" }
        val userId = "sandbox-demo-${cleanName.lowercase().replace(" ", "-")}-${nextIdCounter}"
        val demoPlayer = Player(
            id = "player-${nextIdCounter++}",
            userId = userId,
            displayName = cleanName,
            level = 3,
            xp = 420L,
            lastStepSyncEpochMillis = Clock.System.now().toEpochMilliseconds(),
        )
        playersByUserId[userId] = demoPlayer
        ensureDefaultSkills(demoPlayer.id)
        memberships.add(
            TribeMembership(
                tribeId = tribeId,
                playerId = demoPlayer.id,
                role = TribeMemberRole.MEMBER,
                contributedScoutingSteps = 1_250L,
            )
        )
        val demoHomestead = PlayerHomestead(
            playerId = demoPlayer.id,
            cabinTier = 2,
            achievementPoints = 2,
            cozyBedLevel = 2,
            explorersDeskLevel = 2,
            updatedAtEpochMillis = Clock.System.now().toEpochMilliseconds(),
        )
        homesteadsByPlayerId[demoPlayer.id] = demoHomestead
        return TribeMemberProfile(
            playerId = demoPlayer.id,
            displayName = demoPlayer.displayName,
            level = demoPlayer.level,
            role = TribeMemberRole.MEMBER,
            contributedScoutingSteps = 1_250L,
            homestead = demoHomestead,
        )
    }
}
