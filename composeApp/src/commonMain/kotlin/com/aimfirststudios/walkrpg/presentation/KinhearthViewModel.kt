package com.aimfirststudios.walkrpg.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimfirststudios.walkrpg.config.PlatformAppConfig
import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.data.supabase.SupabaseAuthRepository
import com.aimfirststudios.walkrpg.data.supabase.SupabaseClientFactory
import com.aimfirststudios.walkrpg.data.supabase.SupabaseKinhearthRepository
import com.aimfirststudios.walkrpg.domain.engine.CampForagingResolver
import com.aimfirststudios.walkrpg.domain.engine.ExpeditionResolver
import com.aimfirststudios.walkrpg.domain.engine.GameEvent
import com.aimfirststudios.walkrpg.domain.engine.GameEventBus
import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.engine.LevelProgression
import com.aimfirststudios.walkrpg.domain.engine.PetActiveModifiers
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.PlayerStatsCalculator
import com.aimfirststudios.walkrpg.domain.engine.ProgressionTracker
import com.aimfirststudios.walkrpg.domain.engine.StaminaCalculator
import com.aimfirststudios.walkrpg.domain.engine.StepResolutionResult
import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.model.AdventureSource
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.CombatGambit
import com.aimfirststudios.walkrpg.domain.model.ExpeditionDuration
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.FrontierHexPreview
import com.aimfirststudios.walkrpg.domain.model.HatchedPetSummary
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.HeroBodyType
import com.aimfirststudios.walkrpg.domain.model.HeroCustomizationPalette
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.LootStack
import com.aimfirststudios.walkrpg.domain.model.Pet
import com.aimfirststudios.walkrpg.domain.model.PetCustodyRole
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.Player
import com.aimfirststudios.walkrpg.domain.model.PlayerHomestead
import com.aimfirststudios.walkrpg.domain.model.PlayerLoadout
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.ProgressionCounters
import com.aimfirststudios.walkrpg.domain.model.StarterZone
import com.aimfirststudios.walkrpg.domain.model.TribeBuildingsMap
import com.aimfirststudios.walkrpg.domain.repository.AuthRepository
import com.aimfirststudios.walkrpg.domain.repository.AuthSessionState
import com.aimfirststudios.walkrpg.domain.repository.KinhearthRepository
import com.aimfirststudios.walkrpg.domain.repository.KinhearthSnapshot
import com.aimfirststudios.walkrpg.domain.repository.SignUpOutcome
import com.aimfirststudios.walkrpg.domain.steps.CompositeStepSource
import com.aimfirststudios.walkrpg.domain.steps.HealthSensorState
import com.aimfirststudios.walkrpg.domain.steps.MockStepSource
import com.aimfirststudios.walkrpg.domain.steps.PlatformStepBridge
import com.aimfirststudios.walkrpg.domain.steps.StepSource
import com.aimfirststudios.walkrpg.domain.wear.NoOpWearSyncBridge
import com.aimfirststudios.walkrpg.domain.wear.WearCommand
import com.aimfirststudios.walkrpg.domain.wear.WearSyncBridge
import com.aimfirststudios.walkrpg.ui.animation.AchievementQuestBannerEvent
import com.aimfirststudios.walkrpg.ui.animation.BannerNotificationKind
import com.aimfirststudios.walkrpg.ui.animation.MilestoneCelebrationEvent
import com.aimfirststudios.walkrpg.ui.animation.toBurstPalette
import com.aimfirststudios.walkrpg.ui.components.buildingVisualTier
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import com.kinhearth.domain.adventure.AdventureEncounter
import com.kinhearth.domain.adventure.AdventureEncounterQueue
import com.kinhearth.domain.catalog.ArenaCatalog
import com.kinhearth.domain.catalog.ArenaProgressRules
import com.kinhearth.domain.catalog.ArenaRewardItem
import com.kinhearth.domain.catalog.BuildingCatalog
import com.kinhearth.domain.catalog.BuildingType
import com.kinhearth.domain.catalog.ConsumableCatalog
import com.kinhearth.domain.catalog.CraftingCalculator
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.DailyChallengeSlot
import com.kinhearth.domain.catalog.EquipmentCatalog
import com.kinhearth.domain.catalog.EquipmentSlot
import com.kinhearth.domain.catalog.HomesteadCatalog
import com.kinhearth.domain.catalog.HomesteadFurnitureType
import com.kinhearth.domain.catalog.OnboardingTargetTab
import com.kinhearth.domain.catalog.PetFusionCatalog
import com.kinhearth.domain.catalog.PetFusionValidation
import com.kinhearth.domain.catalog.PetRarity
import com.kinhearth.domain.catalog.PetSpeciesCatalog
import com.kinhearth.domain.catalog.PetTreatItem
import com.kinhearth.domain.catalog.ProgressionMaterialItem
import com.kinhearth.domain.catalog.RecipeCatalog
import com.kinhearth.domain.catalog.RuneCatalog
import com.kinhearth.domain.catalog.SharedTribeQuestCatalog
import com.kinhearth.domain.catalog.SkillType
import com.kinhearth.domain.catalog.WorldBossCatalog
import com.kinhearth.domain.combat.ArenaCombatResolver
import com.kinhearth.domain.combat.ArenaMode
import com.kinhearth.domain.combat.ArenaSkirmishResolution
import com.kinhearth.domain.combat.SkirmishOutcome
import com.kinhearth.ui.sprites.AdventureSprites
import kotlin.math.max
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class KinhearthViewModel(
    private val appConfig: PlatformAppConfig,
    private val platformStepSource: StepSource,
    private val platformStepBridge: PlatformStepBridge? = platformStepSource as? PlatformStepBridge,
    private val mockStepSource: MockStepSource = MockStepSource(),
    private val gameEventBus: GameEventBus = GameEventBus(),
    private val stepResolver: StepResolver = StepResolver(eventBus = gameEventBus),
    private val wearSyncBridge: WearSyncBridge = NoOpWearSyncBridge,
    private val externalSyncTrigger: Flow<Unit> = emptyFlow(),
    private val wearCommands: Flow<WearCommand> = emptyFlow(),
) : ViewModel() {

    private val sandboxBackend = InMemorySandboxBackend()

    private val supabaseClient by lazy { SupabaseClientFactory.create(appConfig) }
    private val supabaseAuthRepository: AuthRepository by lazy {
        SupabaseAuthRepository(supabaseClient, viewModelScope)
    }
    private val supabaseKinhearthRepository: KinhearthRepository by lazy {
        SupabaseKinhearthRepository(supabaseClient)
    }

    private var activeAuthRepository: AuthRepository = if (appConfig.isConfigured) {
        supabaseAuthRepository
    } else {
        sandboxBackend
    }

    private var activeGameRepository: KinhearthRepository = if (appConfig.isConfigured) {
        supabaseKinhearthRepository
    } else {
        sandboxBackend
    }

    private val compositeStepSource = CompositeStepSource(
        platformStepSource = platformStepSource,
        mockStepSource = mockStepSource,
    )

    private val _uiState = MutableStateFlow(
        KinhearthUiState(
            stage = if (appConfig.isConfigured) ScreenStage.LOADING_SESSION else ScreenStage.AUTH,
            isSupabaseConfigured = appConfig.isConfigured,
            isLocalSandboxMode = false,
        )
    )
    val uiState: StateFlow<KinhearthUiState> = _uiState.asStateFlow()

    private val _adventureEncounterEvents = MutableSharedFlow<AdventureEncounter>(extraBufferCapacity = 32)
    val adventureEncounterEvents: SharedFlow<AdventureEncounter> = _adventureEncounterEvents.asSharedFlow()

    private var authObserverJob: Job? = null
    private var autoSyncLoopJob: Job? = null
    private var realtimeActivityJob: Job? = null
    private var realtimeHexJob: Job? = null
    private var realtimeWorldBossJob: Job? = null
    private var realtimeGiftJob: Job? = null
    private var realtimeTribeQuestJob: Job? = null
    private var observedTribeId: String? = null
    private var pendingDisplayName: String = ""
    private var walkReportSequence: Long = 0L
    private var encounterBatchSequence: Long = 0L
    private var autoSyncRequestedThisSession: Boolean = false
    private var skirmishSeedSequence: Long = 0L
    private var celebrationSequence: Long = 0L
    private var bannerSequence: Long = 0L
    private val celebratedSkirmishIds: MutableSet<String> = mutableSetOf()
    private val pendingSkirmishHeroLevelUps: MutableMap<String, MilestoneCelebrationEvent.HeroLevelUp> = mutableMapOf()
    private val acknowledgedSummaryIds: MutableSet<String> = mutableSetOf()
    private val syncMutex = Mutex()

    init {
        observeDebugSteps()
        observeDebugWorkoutMinutes()
        observeHealthSensor()
        observeExternalSyncTrigger()
        observeWearCommands()
        if (appConfig.isConfigured) {
            bindAuthSessionObserver(supabaseAuthRepository, isSandbox = false)
        }
    }

    private fun observeExternalSyncTrigger() {
        viewModelScope.launch {
            externalSyncTrigger.collect {
                val current = _uiState.value
                if (current.stage == ScreenStage.MAIN_GAME) {
                    syncAdventureProgress(source = AdventureSource.AUTO_SYNC, silentWhenEmpty = true)
                }
            }
        }
    }

    private fun observeWearCommands() {
        viewModelScope.launch {
            wearCommands.collect { command ->
                val current = _uiState.value
                if (current.stage != ScreenStage.MAIN_GAME) return@collect
                when (command) {
                    WearCommand.SyncSteps -> {
                        syncAdventureProgress(source = AdventureSource.AUTO_SYNC, silentWhenEmpty = true)
                        publishWearSnapshot()
                    }
                }
            }
        }
    }

    private fun ensureAutoSyncLoop() {
        if (autoSyncLoopJob?.isActive == true) return
        autoSyncLoopJob = viewModelScope.launch {
            while (true) {
                delay(AUTO_SYNC_INTERVAL_MILLIS)
                if (_uiState.value.stage == ScreenStage.MAIN_GAME) {
                    syncAdventureProgress(source = AdventureSource.AUTO_SYNC, silentWhenEmpty = true)
                }
            }
        }
    }

    private fun stopAutoSyncLoop() {
        autoSyncLoopJob?.cancel()
        autoSyncLoopJob = null
        autoSyncRequestedThisSession = false
    }

    private fun observeDebugSteps() {
        viewModelScope.launch {
            mockStepSource.pendingSteps.collect { pending ->
                _uiState.update { it.copy(pendingDebugSteps = pending) }
            }
        }
    }

    private fun observeDebugWorkoutMinutes() {
        viewModelScope.launch {
            mockStepSource.pendingWorkoutMinutes.collect { pendingMinutes ->
                _uiState.update { it.copy(pendingDebugWorkoutMinutes = pendingMinutes) }
            }
        }
    }

    private fun observeHealthSensor() {
        val bridge = platformStepBridge ?: return
        viewModelScope.launch {
            runCatching { bridge.refreshStatus() }
            bridge.sensorState.collect { sensor ->
                _uiState.update { it.copy(healthSensorState = sensor) }
            }
        }
    }

    fun refreshHealthPermissions() {
        val bridge = platformStepBridge ?: return
        viewModelScope.launch {
            runCatching { bridge.refreshStatus() }
        }
    }

    fun requestHealthPermissions() {
        platformStepBridge?.requestPermissions()
    }

    private fun bindAuthSessionObserver(
        authRepo: AuthRepository,
        isSandbox: Boolean,
    ) {
        authObserverJob?.cancel()
        authObserverJob = viewModelScope.launch {
            authRepo.sessionState.collect { session ->
                when (session) {
                    AuthSessionState.Initializing -> {
                        _uiState.update {
                            it.copy(
                                stage = ScreenStage.LOADING_SESSION,
                                isLocalSandboxMode = isSandbox,
                            )
                        }
                    }

                    AuthSessionState.Unauthenticated -> {
                        stopRealtimeSubscriptions()
                        stopAutoSyncLoop()
                        celebratedSkirmishIds.clear()
                        pendingSkirmishHeroLevelUps.clear()
                        _uiState.update {
                            it.copy(
                                stage = ScreenStage.AUTH,
                                isLocalSandboxMode = isSandbox,
                                isBusy = false,
                                player = null,
                                playerSkills = PlayerSkillsMap(),
                                playerLoadout = PlayerLoadout.empty(),
                                activeTribe = null,
                                tribes = emptyList(),
                                tribeBuildings = TribeBuildingsMap(),
                                tribePets = emptyList(),
                                activeCraftingJobs = emptyList(),
                                exploredHexes = emptyList(),
                                activeExpeditions = emptyList(),
                                tribeActivityFeed = emptyList(),
                                activeWorldBoss = null,
                                tribeMembers = emptyList(),
                                playerHomestead = null,
                                incomingGifts = emptyList(),
                                sentGifts = emptyList(),
                                fusionCodex = emptyList(),
                                onboardingProgress = null,
                                dailyChallenges = emptyList(),
                                dailyChestClaimedToday = false,
                                currentChallengeDate = "",
                                unlockedAchievements = emptyList(),
                                progressionCounters = ProgressionCounters(),
                                sharedTribeQuests = emptyList(),
                                pendingAdventureEncounters = emptyList(),
                                celebrationQueue = emptyList(),
                                achievementBanners = emptyList(),
                                skillLevelUpCounts = emptyMap(),
                                isRealtimeConnected = false,
                            )
                        }
                    }

                    is AuthSessionState.Authenticated -> {
                        val fallbackName = pendingDisplayName.ifBlank {
                            session.email?.substringBefore('@') ?: "Trailblazer"
                        }
                        _uiState.update {
                            it.copy(
                                userEmail = session.email,
                                isLocalSandboxMode = isSandbox,
                            )
                        }
                        loadCurrentAccountSnapshot(
                            userId = session.userId,
                            fallbackDisplayName = fallbackName,
                        )
                    }
                }
            }
        }
    }

    fun signIn(email: String, password: String, displayName: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.length < 6) {
            _uiState.update {
                it.copy(errorMessage = "Enter a valid email and a password of at least 6 characters.")
            }
            return
        }
        if (!appConfig.isConfigured && !_uiState.value.isLocalSandboxMode) {
            _uiState.update {
                it.copy(
                    errorMessage = "SUPABASE_URL and SUPABASE_ANON_KEY in local.properties are still placeholders. Add your Supabase keys and rebuild, or use 'Start Local Desk Sandbox' below."
                )
            }
            return
        }

        pendingDisplayName = displayName.trim()
        runGuarded {
            activeAuthRepository.signInWithEmail(trimmedEmail, password)
        }
    }

    fun signUp(email: String, password: String, displayName: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.length < 6) {
            _uiState.update {
                it.copy(errorMessage = "Enter a valid email and a password of at least 6 characters.")
            }
            return
        }
        if (!appConfig.isConfigured && !_uiState.value.isLocalSandboxMode) {
            _uiState.update {
                it.copy(
                    errorMessage = "SUPABASE_URL and SUPABASE_ANON_KEY in local.properties are still placeholders. Add your Supabase keys and rebuild, or use 'Start Local Desk Sandbox' below."
                )
            }
            return
        }

        pendingDisplayName = displayName.trim()
        runGuarded {
            when (activeAuthRepository.signUpWithEmail(trimmedEmail, password)) {
                is SignUpOutcome.AuthenticatedImmediately -> {
                    _uiState.update {
                        it.copy(statusMessage = "Welcome to Kinhearth! Choose or found your Tribe.")
                    }
                }

                SignUpOutcome.EmailConfirmationRequired -> {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Account created! Check your email inbox to confirm, then sign in."
                        )
                    }
                }
            }
        }
    }

    fun enterLocalSandboxMode(displayName: String) {
        activeAuthRepository = sandboxBackend
        activeGameRepository = sandboxBackend
        pendingDisplayName = displayName.trim().ifBlank { "Trailblazer" }
        bindAuthSessionObserver(sandboxBackend, isSandbox = true)
        runGuarded {
            sandboxBackend.signInWithEmail(
                email = "${pendingDisplayName.lowercase().replace(" ", ".")}@sandbox.kinhearth",
                password = "sandbox-password",
            )
        }
    }

    fun signOut() {
        stopRealtimeSubscriptions()
        stopAutoSyncLoop()
        acknowledgedSummaryIds.clear()
        celebratedSkirmishIds.clear()
        pendingSkirmishHeroLevelUps.clear()
        _uiState.update {
            it.copy(
                lastAdventureSummary = null,
                isAdventureSummaryModalVisible = false,
                strideRemainderSteps = 0,
                celebrationQueue = emptyList(),
                achievementBanners = emptyList(),
                skillLevelUpCounts = emptyMap(),
            )
        }
        runGuarded {
            activeAuthRepository.signOut()
            if (appConfig.isConfigured) {
                activeAuthRepository = supabaseAuthRepository
                activeGameRepository = supabaseKinhearthRepository
                bindAuthSessionObserver(supabaseAuthRepository, isSandbox = false)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopRealtimeSubscriptions()
        stopAutoSyncLoop()
    }

    fun createTribe(tribeName: String) {
        val currentPlayer = _uiState.value.player ?: return
        runGuarded {
            val created = activeGameRepository.createTribeWithStarterEgg(currentPlayer, tribeName)
            refreshSnapshot(preferredTribeId = created.id)
            _uiState.update {
                it.copy(
                    statusMessage = "Founded '${created.name}' (Invite Code: ${created.inviteCode}) with a Mystery Egg in the Sanctuary!",
                )
            }
        }
    }

    fun joinTribe(inviteCode: String) {
        val currentPlayer = _uiState.value.player ?: return
        runGuarded {
            val joined = activeGameRepository.joinTribeByInviteCode(currentPlayer, inviteCode)
            refreshSnapshot(preferredTribeId = joined.id)
            _uiState.update {
                it.copy(statusMessage = "Joined Tribe '${joined.name}'!")
            }
        }
    }

    fun selectDestination(destination: MainDestination) {
        _uiState.update { it.copy(activeDestination = destination, errorMessage = null) }
    }

    fun selectCampSubTab(tab: CampSubTab) {
        _uiState.update {
            it.copy(
                activeDestination = MainDestination.CAMP,
                activeCampSubTab = tab,
                errorMessage = null,
            )
        }
    }

    fun selectHeroSubTab(tab: HeroSubTab) {
        _uiState.update {
            it.copy(
                activeDestination = MainDestination.HERO,
                activeHeroSubTab = tab,
                errorMessage = null,
            )
        }
    }

    fun navigateToOnboardingTarget(target: OnboardingTargetTab) {
        when (target) {
            OnboardingTargetTab.CAMP -> selectCampSubTab(CampSubTab.CAMP)
            OnboardingTargetTab.MAP -> selectDestination(MainDestination.MAP)
            OnboardingTargetTab.SANCTUARY -> selectDestination(MainDestination.SANCTUARY)
            OnboardingTargetTab.HERO_FORGE -> selectHeroSubTab(HeroSubTab.FORGE_ALCHEMY)
            OnboardingTargetTab.VILLAGE -> selectDestination(MainDestination.VILLAGE)
        }
    }

    fun selectStarterZone(zone: StarterZone) {
        val coord = when (zone) {
            StarterZone.WHISPERING_WOODS -> HexCoordinate.STARTER_WOODS
            StarterZone.MOSSY_QUARRY -> HexCoordinate.STARTER_QUARRY
            StarterZone.MISTFEN_HOLLOW -> HexCoordinate.STARTER_WOODS
        }
        _uiState.update { it.copy(selectedZone = zone, activeAdventureCoord = coord) }
    }

    fun selectAdventureHex(coordinate: HexCoordinate) {
        val state = _uiState.value
        val player = state.player
        val hex = state.exploredHexes.firstOrNull { it.coordinate == coordinate } ?: return
        if (hex.isCitadel) {
            _uiState.update {
                it.copy(errorMessage = "The Tribe Citadel is your safe haven—select a wild explored hex to adventure!")
            }
            return
        }
        _uiState.update {
            it.copy(
                activeAdventureCoord = coordinate,
                player = player?.copy(activeHexCoordinate = coordinate),
                pendingAdventureEncounters = emptyList(),
                statusMessage = "Now adventuring in ${hex.displayTitle} ${coordinate.label()}!",
                errorMessage = null,
            )
        }
        publishWearSnapshot()
        if (player != null) {
            viewModelScope.launch {
                runCatching {
                    activeGameRepository.updateActiveAdventureHex(player.id, coordinate)
                }
            }
        }
    }

    fun unlockFrontierHex(preview: FrontierHexPreview) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        val scoutingHave = state.tribeInventory.quantityOf(ItemKey.SCOUTING_POINTS)
        if (scoutingHave < preview.scoutingCost) {
            _uiState.update {
                it.copy(
                    errorMessage = "Need ${preview.scoutingCost} Tribe Scouting Points to dispel mist on ${preview.displayTitle} (have $scoutingHave).",
                )
            }
            return
        }

        runGuarded {
            activeGameRepository.unlockTribeHex(
                tribeId = tribe.id,
                coordinate = preview.coordinate,
                biome = preview.biome,
                tier = preview.tier,
                scoutingCost = preview.scoutingCost,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            val bonusNotice = recordGameEvents(
                listOf(
                    GameEvent.HexUnlocked(
                        coordinate = preview.coordinate,
                        biome = preview.biome,
                        tier = preview.tier,
                    )
                )
            )
            _uiState.update {
                it.copy(
                    activeAdventureCoord = preview.coordinate,
                    statusMessage = "Dispelled the mist! ${preview.displayTitle} is now open for adventures & expeditions.$bonusNotice",
                )
            }
        }
    }

    fun selectActiveTribe(tribeId: String) {
        runGuarded {
            refreshSnapshot(preferredTribeId = tribeId)
        }
    }

    fun addDebugSteps() {
        mockStepSource.addDebugSteps(MockStepSource.DEFAULT_DEBUG_STEP_BATCH)
        viewModelScope.launch {
            syncAdventureProgress(source = AdventureSource.DEBUG, silentWhenEmpty = false)
        }
    }

    fun addDebugWorkout() {
        mockStepSource.addDebugWorkoutMinutes(MockStepSource.DEFAULT_DEBUG_WORKOUT_MINUTES)
        viewModelScope.launch {
            syncAdventureProgress(source = AdventureSource.DEBUG, silentWhenEmpty = false)
        }
    }

    fun cashInSteps() {
        viewModelScope.launch {
            syncAdventureProgress(source = AdventureSource.AUTO_SYNC, silentWhenEmpty = false)
        }
    }

    fun consumeTrailblazersStew() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val stewCount = state.personalInventory.quantityOf(
            com.kinhearth.domain.catalog.StaminaConsumableItem.TrailblazersStew.id
        )
        if (stewCount < 1L) {
            _uiState.update {
                it.copy(errorMessage = "Brew Trailblazer's Stew in the Alchemy Lab to restore Campfire Stamina.")
            }
            return
        }

        runGuarded {
            val newStamina = activeGameRepository.consumeTrailblazersStew(
                playerId = player.id,
                cozyBedLevel = state.cozyBedLevel,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Enjoyed Trailblazer's Stew! Campfire Stamina restored to $newStamina.")
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun startBountySkirmish(contractId: String, selectedLevel: Int) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val contract = ArenaCatalog.bountyById(contractId) ?: return

        if (!ArenaProgressRules.canChallengeBountyLevel(player.arenaProgress, contractId, selectedLevel)) {
            _uiState.update {
                it.copy(errorMessage = "Defeat Lv. ${player.arenaProgress.maxUnlockedLevelFor(contractId)} first to unlock Lv. $selectedLevel.")
            }
            return
        }

        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val staminaSnap = StaminaCalculator.computeCurrentStamina(
            storedStamina = player.campfireStamina,
            staminaUpdatedAtEpochMillis = player.staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowMillis,
            cozyBedLevel = state.cozyBedLevel,
            stepRemainder = player.staminaStepRemainder,
            bonusMaxStamina = state.bonusMaxStamina,
        )
        if (staminaSnap.currentStamina < StaminaCalculator.SKIRMISH_STAMINA_COST) {
            _uiState.update {
                it.copy(
                    errorMessage = "Need ${StaminaCalculator.SKIRMISH_STAMINA_COST} Stamina to enter a Bounty Skirmish (have ${staminaSnap.currentStamina}). Walk steps or wait for campfire regen!",
                )
            }
            return
        }

        runGuarded {
            skirmishSeedSequence += 1L
            val resolution = ArenaCombatResolver.resolveBounty(
                contract = contract,
                selectedLevel = selectedLevel,
                player = player,
                playerSkills = state.playerSkills,
                playerLoadout = state.playerLoadout,
                tribeBuildings = state.tribeBuildings,
                unlockedAchievements = state.unlockedAchievements,
                activePartnerPet = state.activePartnerPet,
                exploredHexes = state.exploredHexes,
                collectionBonuses = state.collectionBonuses,
                seed = nowMillis xor skirmishSeedSequence,
            )
            persistAndSurfaceSkirmish(
                state = state,
                tribeId = tribe.id,
                staminaMax = staminaSnap.maxStamina,
                resolution = resolution,
            )
        }
    }

    @OptIn(ExperimentalTime::class)
    fun startApexWardenSkirmish(wardenKey: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val warden = ArenaCatalog.wardenByKey(wardenKey) ?: return

        if (!ArenaProgressRules.isWardenUnlocked(warden.tier, state.exploredHexes)) {
            _uiState.update {
                it.copy(errorMessage = "Achieve 3★ Mastery on any Tier ${warden.tier} hex to unlock ${warden.displayName}!")
            }
            return
        }

        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val staminaSnap = StaminaCalculator.computeCurrentStamina(
            storedStamina = player.campfireStamina,
            staminaUpdatedAtEpochMillis = player.staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowMillis,
            cozyBedLevel = state.cozyBedLevel,
            stepRemainder = player.staminaStepRemainder,
            bonusMaxStamina = state.bonusMaxStamina,
        )
        if (staminaSnap.currentStamina < StaminaCalculator.SKIRMISH_STAMINA_COST) {
            _uiState.update {
                it.copy(
                    errorMessage = "Need ${StaminaCalculator.SKIRMISH_STAMINA_COST} Stamina to challenge ${warden.displayName} (have ${staminaSnap.currentStamina}).",
                )
            }
            return
        }

        runGuarded {
            skirmishSeedSequence += 1L
            val resolution = ArenaCombatResolver.resolveApexWarden(
                warden = warden,
                player = player,
                playerSkills = state.playerSkills,
                playerLoadout = state.playerLoadout,
                tribeBuildings = state.tribeBuildings,
                unlockedAchievements = state.unlockedAchievements,
                activePartnerPet = state.activePartnerPet,
                exploredHexes = state.exploredHexes,
                collectionBonuses = state.collectionBonuses,
                seed = nowMillis xor skirmishSeedSequence,
            )
            persistAndSurfaceSkirmish(
                state = state,
                tribeId = tribe.id,
                staminaMax = staminaSnap.maxStamina,
                resolution = resolution,
            )
        }
    }

    fun dismissActiveSkirmish() {
        _uiState.update { it.copy(activeSkirmish = null) }
    }

    fun dismissCurrentCelebration() {
        _uiState.update { current ->
            if (current.celebrationQueue.isEmpty()) current
            else current.copy(celebrationQueue = current.celebrationQueue.drop(1))
        }
    }

    fun dismissCurrentBanner() {
        _uiState.update { current ->
            if (current.achievementBanners.isEmpty()) current
            else current.copy(achievementBanners = current.achievementBanners.drop(1))
        }
    }

    fun onArenaSkirmishPlaybackFinished(resolution: ArenaSkirmishResolution) {
        if (!celebratedSkirmishIds.add(resolution.skirmishId)) return
        if (resolution.mode == ArenaMode.APEX_WARDEN &&
            resolution.outcome == SkirmishOutcome.VICTORY &&
            resolution.enemyRemainingHp <= 0
        ) {
            enqueueCelebration(
                MilestoneCelebrationEvent.ApexWardenDefeated(
                    eventId = nextCelebrationId(),
                    wardenName = resolution.targetTitle,
                    defeatedLevel = resolution.targetLevel,
                    nextRespawnLevel = resolution.wardenRespawnedAtLevel ?: (resolution.targetLevel + 1),
                    rewards = resolution.lootEarned,
                    xpGained = resolution.xpGained,
                    palette = resolution.targetElement.toBurstPalette(),
                )
            )
        }
        pendingSkirmishHeroLevelUps.remove(resolution.skirmishId)?.let(::enqueueCelebration)
    }

    private fun nextCelebrationId(): Long = ++celebrationSequence

    private fun nextBannerId(): Long = ++bannerSequence

    private fun enqueueCelebration(event: MilestoneCelebrationEvent) {
        _uiState.update { current ->
            current.copy(celebrationQueue = current.celebrationQueue + event)
        }
    }

    private fun enqueueBanner(banner: AchievementQuestBannerEvent) {
        _uiState.update { current ->
            current.copy(achievementBanners = current.achievementBanners + banner)
        }
    }

    private fun bumpSkillLevelUpCounts(leveledSkills: Collection<SkillType>) {
        if (leveledSkills.isEmpty()) return
        _uiState.update { current ->
            val updated = current.skillLevelUpCounts.toMutableMap()
            leveledSkills.forEach { skill ->
                updated[skill] = (updated[skill] ?: 0) + 1
            }
            current.copy(skillLevelUpCounts = updated)
        }
    }

    private fun buildHeroLevelUpEvent(
        player: Player,
        newLevel: Int,
    ): MilestoneCelebrationEvent.HeroLevelUp {
        val levelsGained = (newLevel - player.level).coerceAtLeast(1)
        return MilestoneCelebrationEvent.HeroLevelUp(
            eventId = nextCelebrationId(),
            heroName = player.displayName,
            newLevel = newLevel,
            levelsGained = levelsGained,
            heroSprite = AdventureSprites.heroFor(player.heroBodyType).act,
            heroAccentHex = player.heroAccentHex,
            statHighlights = listOf(
                "+${10 * levelsGained} Max HP",
                "+${2 * levelsGained} Spirit",
            ),
        )
    }

    private fun buildPetMilestoneEvent(
        beforePet: Pet,
        afterPet: Pet,
    ): MilestoneCelebrationEvent.PetHatchedOrEvolved {
        val unlockedTraitName = afterPet.unlockedTraits
            .lastOrNull()
            ?.takeIf { afterPet.unlockedTraits.size > beforePet.unlockedTraits.size }
            ?.displayName
        return MilestoneCelebrationEvent.PetHatchedOrEvolved(
            eventId = nextCelebrationId(),
            petName = afterPet.name,
            speciesDisplayName = afterPet.speciesInfo.displayName,
            fromStage = beforePet.stage,
            toStage = afterPet.stage,
            fromSprite = beforePet.sprite,
            toSprite = afterPet.sprite,
            level = afterPet.level,
            unlockedTraitName = unlockedTraitName,
            palette = afterPet.element.toBurstPalette(),
        )
    }

    private suspend fun persistAndSurfaceSkirmish(
        state: KinhearthUiState,
        tribeId: String,
        staminaMax: Int,
        resolution: com.kinhearth.domain.combat.ArenaSkirmishResolution,
    ) {
        val player = state.player ?: return
        val updatedCombatSkill = state.playerSkills
            .withAddedXp(player.id, SkillType.SLAYING, resolution.combatSkillXpGained)
            .skillOf(player.id, SkillType.SLAYING)
        val combatLeveledUp = updatedCombatSkill.level > state.playerSkills.levelOf(SkillType.SLAYING)
        val newHeroLevel = LevelProgression.levelForTotalXp(player.xp + resolution.xpGained)
        if (newHeroLevel > player.level) {
            pendingSkirmishHeroLevelUps[resolution.skirmishId] = buildHeroLevelUpEvent(player, newHeroLevel)
        }

        activeGameRepository.persistArenaSkirmish(
            player = player,
            resolution = resolution,
            staminaCost = resolution.staminaSpent,
            maxStamina = staminaMax,
            cozyBedLevel = state.cozyBedLevel,
            currentPersonalInventory = state.personalInventory,
            updatedCombatSkill = updatedCombatSkill,
        )

        val isWin = resolution.outcome == SkirmishOutcome.VICTORY
        if (resolution.mode == ArenaMode.BOUNTY && isWin) {
            runCatching {
                val todayDate = DailyChallengeCatalog.todayDateString(
                    Clock.System.now().toEpochMilliseconds()
                )
                activeGameRepository.contributeToTribeDailyQuest(
                    tribeId = tribeId,
                    questDate = todayDate,
                    questKey = SharedTribeQuestCatalog.TribeBountiesQuest.key,
                    delta = 1L,
                )
            }
        }
        val progressionNotice = recordGameEvents(
            listOf(
                GameEvent.ArenaSkirmishCompleted(
                    mode = resolution.mode,
                    victory = isWin,
                    wardenDefeated = resolution.mode == ArenaMode.APEX_WARDEN && isWin,
                    damageDealt = resolution.totalDamageDealt.toLong(),
                )
            )
        )
        refreshSnapshot(preferredTribeId = tribeId)
        if (combatLeveledUp) {
            bumpSkillLevelUpCounts(listOf(SkillType.SLAYING))
        }

        val headline = when {
            resolution.mode == ArenaMode.APEX_WARDEN && isWin ->
                "Defeated ${resolution.targetTitle}! Opened Warden Chest (Respawned at Lv. ${resolution.wardenRespawnedAtLevel})!"
            resolution.mode == ArenaMode.APEX_WARDEN ->
                "Dealt ${resolution.totalDamageDealt} dmg to ${resolution.targetTitle} (${resolution.enemyRemainingHp}/${resolution.enemyMaxHp} HP left)!"
            isWin ->
                "Bounty Victory vs ${resolution.targetTitle}!"
            else ->
                "Defeated by ${resolution.targetTitle}. Upgrade gear or match elements and retry!"
        } + progressionNotice

        _uiState.update {
            it.copy(
                activeSkirmish = resolution,
                statusMessage = headline,
            )
        }
    }

    fun openLastAdventureSummary() {
        if (_uiState.value.lastAdventureSummary == null) return
        _uiState.update { it.copy(isAdventureSummaryModalVisible = true) }
    }

    fun dismissAdventureSummary() {
        val player = _uiState.value.player ?: return
        _uiState.update { current ->
            current.copy(
                isAdventureSummaryModalVisible = false,
                player = current.player?.copy(lastAdventureSummary = null),
            )
        }
        viewModelScope.launch {
            runCatching {
                activeGameRepository.dismissAdventureSummary(player.id)
            }
        }
    }

    fun consumeAdventureEncounter(encounterId: String) {
        _uiState.update { current ->
            current.copy(
                pendingAdventureEncounters = AdventureEncounterQueue.dequeue(
                    existingQueue = current.pendingAdventureEncounters,
                    consumedEncounterId = encounterId,
                ),
            )
        }
    }

    @OptIn(ExperimentalTime::class)
    suspend fun syncAdventureProgress(
        source: AdventureSource = AdventureSource.AUTO_SYNC,
        silentWhenEmpty: Boolean = true,
    ) {
        syncMutex.withLock {
            val state = _uiState.value
            val player = state.player ?: return@withLock
            val tribe = state.activeTribe ?: return@withLock
            val membership = state.activeMembership ?: return@withLock
            if (state.stage != ScreenStage.MAIN_GAME) return@withLock

            val targetHex = state.activeAdventureHex ?: ExploredHex(
                tribeId = tribe.id,
                coordinate = HexCoordinate.STARTER_WOODS,
                biome = HexBiome.WHISPERING_WOODS,
                tier = 1,
            )

            _uiState.update { it.copy(isAutoSyncing = true) }
            try {
                val pendingDebugBefore = mockStepSource.pendingSteps.value
                val pendingWorkoutBefore = mockStepSource.pendingWorkoutMinutes.value
                val physicalSteps = compositeStepSource.getNewStepsSince(player.lastStepSyncEpochMillis)
                val workoutMinutes = compositeStepSource.getWorkoutMinutesSince(player.lastStepSyncEpochMillis)

                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val tierMasteryBonuses = state.tierMasteryBonuses
                val stats = PlayerStatsCalculator.compute(
                    player = player,
                    skills = state.playerSkills,
                    loadout = state.playerLoadout,
                    tribeBuildings = state.tribeBuildings,
                    achievementBonuses = state.achievementBonuses,
                    homesteadPerks = state.homesteadPerks,
                    tierMasteryBonuses = tierMasteryBonuses,
                    collectionBonuses = state.collectionBonuses,
                )
                val stepDelta = physicalSteps

                if (stepDelta <= 0L && workoutMinutes <= 0) {
                    if (!silentWhenEmpty) {
                        _uiState.update {
                            it.copy(
                                statusMessage = "No new steps or workouts since your last sync. Take a walk to gather resources and recharge Stamina!",
                            )
                        }
                    }
                    return@withLock
                }

                val staminaUpdate = StaminaCalculator.applyStepSync(
                    storedStamina = player.campfireStamina,
                    staminaUpdatedAtEpochMillis = player.staminaUpdatedAtEpochMillis,
                    nowEpochMillis = nowMillis,
                    stepsSynced = stepDelta,
                    cozyBedLevel = state.cozyBedLevel,
                    stepRemainder = player.staminaStepRemainder,
                    bonusMaxStamina = state.bonusMaxStamina,
                )

                encounterBatchSequence += 1L
                val baseResolution = stepResolver.resolve(
                    stepDelta = stepDelta,
                    hex = targetHex,
                    player = player,
                    playerSkills = state.playerSkills,
                    loadout = state.playerLoadout,
                    tribeBuildings = state.tribeBuildings,
                    activePartnerPet = state.activePartnerPet,
                    workoutMinutes = workoutMinutes,
                    personalInventory = state.personalInventory,
                    achievementBonuses = state.achievementBonuses,
                    homesteadPerks = state.homesteadPerks,
                    tierMasteryBonuses = tierMasteryBonuses,
                    collectionBonuses = state.collectionBonuses,
                    encounterBatchId = "sync-${nowMillis}-${encounterBatchSequence}",
                    carryoverSteps = state.strideRemainderSteps,
                )

                // Passive Camp Foraging from benched pets assigned to foraging slots
                val sanctuaryLevel = state.tribeBuildings.levelOf(BuildingType.PET_SANCTUARY)
                val foragingResolution = CampForagingResolver.resolveWalk(
                    foragingPets = state.campForagingPets.map { it.pet },
                    stepDelta = stepDelta,
                    bondXpMultiplier = stats.petBondMultiplier,
                    sanctuaryLevel = sanctuaryLevel,
                )
                val mergedResourceDrops = if (foragingResolution.totalHerbsGathered > 0L) {
                    baseResolution.resourceDrops.toMutableMap().apply {
                        put(
                            ItemKey.SUNBERRY,
                            (get(ItemKey.SUNBERRY) ?: 0L) + foragingResolution.totalHerbsGathered,
                        )
                    }
                } else {
                    baseResolution.resourceDrops
                }
                val mergedBonusItemDrops = if (foragingResolution.totalEggShardsGathered > 0L) {
                    baseResolution.bonusItemDrops.toMutableMap().apply {
                        val shardId = ProgressionMaterialItem.EggShard.id
                        put(shardId, (get(shardId) ?: 0L) + foragingResolution.totalEggShardsGathered)
                    }
                } else {
                    baseResolution.bonusItemDrops
                }
                val resolution = if (foragingResolution.totalHerbsGathered > 0L || foragingResolution.totalEggShardsGathered > 0L) {
                    val extraStacks = buildList {
                        if (foragingResolution.totalHerbsGathered > 0L) {
                            add(
                                com.aimfirststudios.walkrpg.domain.model.LootStack(
                                    itemKey = ItemKey.SUNBERRY.dbKey,
                                    displayName = ItemKey.SUNBERRY.displayName,
                                    quantity = foragingResolution.totalHerbsGathered.toInt(),
                                    spriteKey = "icon_sunberry",
                                )
                            )
                        }
                        if (foragingResolution.totalEggShardsGathered > 0L) {
                            val shard = ProgressionMaterialItem.EggShard
                            add(
                                com.aimfirststudios.walkrpg.domain.model.LootStack(
                                    itemKey = shard.id,
                                    displayName = shard.displayName,
                                    quantity = foragingResolution.totalEggShardsGathered.toInt(),
                                    spriteKey = shard.sprite.resourceKey,
                                )
                            )
                        }
                    }
                    baseResolution.copy(
                        resourceDrops = mergedResourceDrops,
                        bonusItemDrops = mergedBonusItemDrops,
                        lootStacks = baseResolution.lootStacks + extraStacks,
                    )
                } else {
                    baseResolution
                }

                // Warm shared incubator eggs resting in the Tribe Sanctuary
                val incubatorUpdates = if (stepDelta > 0L) {
                    state.tribePets
                        .filter { it.custody.role == PetCustodyRole.SANCTUARY && it.pet.isEgg }
                        .map { entry ->
                            PetProgression.applyWalkSteps(
                                pet = entry.pet,
                                stepDelta = stepDelta,
                                hatchSpeedMultiplier = stats.petHatchSpeedMultiplier,
                                bondXpMultiplier = stats.petBondMultiplier,
                            )
                        }
                } else {
                    emptyList()
                }
                val foragingUpdatedPets = foragingResolution.outcomes.map { it.petUpdate.updatedPet }

                var discoveredEggSpeciesName: String? = null
                var discoveredEggSpeciesKey: String? = null
                if (resolution.bonusEggDiscovered) {
                    val eggSpecies = if (resolution.rareElementalEggDropEligible) {
                        HexMasteryRules.rareEggSpeciesForBiome(targetHex.biome, state.tribePets.size)
                    } else {
                        PetSpeciesCatalog.nextAdoptionSpecies(state.tribePets.size)
                    }
                    runCatching {
                        activeGameRepository.adoptSanctuaryEgg(
                            playerId = player.id,
                            tribeId = tribe.id,
                            species = eggSpecies.speciesKey,
                            updatedSunberryCount = state.personalInventory.quantityOf(ItemKey.SUNBERRY),
                        )
                        discoveredEggSpeciesName = eggSpecies.displayName
                        discoveredEggSpeciesKey = eggSpecies.speciesKey
                        activeGameRepository.logTribeActivity(
                            tribeId = tribe.id,
                            actorPlayerId = player.id,
                            eventType = "egg_discovered",
                            summary = "${player.displayName} found a rare ${eggSpecies.displayName} Egg in ${targetHex.displayTitle}!",
                        )
                    }
                }

                // Automatically apply World Boss damage from steps + combat power
                var bossDamageDealt = 0L
                var bossDefeatedNow = false
                val bossBefore = state.activeWorldBoss
                if (bossBefore != null && bossBefore.isActiveForDamageAt(nowMillis) && resolution.worldBossDamage > 0L) {
                    runCatching {
                        activeGameRepository.dealWorldBossDamage(
                            bossId = bossBefore.id,
                            damage = resolution.worldBossDamage,
                        )
                    }.onSuccess { updatedBoss ->
                        bossDamageDealt = minOf(resolution.worldBossDamage, bossBefore.currentHp)
                        bossDefeatedNow = !bossBefore.defeated && updatedBoss.defeated
                    }
                }

                val petHeadline = buildPetHeadline(
                    discoveredEggSpeciesName = discoveredEggSpeciesName,
                    resolution = resolution,
                    stepDelta = stepDelta,
                )

                val effectiveSource = if (source == AdventureSource.DEBUG) {
                    AdventureSource.DEBUG
                } else {
                    source
                }

                val incubatorHatchedPets = incubatorUpdates
                    .filter { it.didHatch }
                    .map { update ->
                        val hatched = update.updatedPet
                        HatchedPetSummary(
                            petId = hatched.id,
                            petName = hatched.name,
                            speciesKey = hatched.speciesInfo.speciesKey,
                            speciesDisplayName = hatched.speciesInfo.displayName,
                            spriteKey = hatched.sprite.resourceKey,
                            fromIncubator = true,
                        )
                    }

                val tickSummary = resolution.toAdventureSummary(
                    summaryId = "adv-${nowMillis}-${walkReportSequence + 1L}",
                    source = effectiveSource,
                    worldBossDamage = bossDamageDealt.toInt(),
                    worldBossName = bossBefore?.bossName?.takeIf { bossDamageDealt > 0L },
                    worldBossKey = bossBefore?.bossKey?.takeIf { bossDamageDealt > 0L },
                    worldBossDefeated = bossDefeatedNow,
                    incubatorHatchedPets = incubatorHatchedPets,
                    bonusEggSpecies = discoveredEggSpeciesName,
                    bonusEggSpeciesKey = discoveredEggSpeciesKey,
                    createdAtEpochMillis = nowMillis,
                )

                val isLargeBatch = AdventureEncounterQueue.isLargeBatch(resolution.encounters)
                val summaryToPersist: AdventureSummary? =
                    if (tickSummary.stepsWalked >= LOOT_SCROLL_MIN_STEPS.toInt() || isLargeBatch) {
                        tickSummary
                    } else {
                        null
                    }

                try {
                    activeGameRepository.persistStepResolution(
                        player = player,
                        tribeId = tribe.id,
                        currentMembershipSteps = membership.contributedScoutingSteps,
                        currentPersonalInventory = state.personalInventory,
                        currentTribeInventory = state.tribeInventory,
                        result = resolution,
                        resolvedHexCoordinate = targetHex.coordinate.takeIf { !targetHex.isCitadel },
                        adventureSummary = summaryToPersist,
                        staminaUpdate = staminaUpdate,
                    )
                } catch (e: Throwable) {
                    if (pendingDebugBefore > 0L) {
                        mockStepSource.restoreSteps(pendingDebugBefore)
                    }
                    if (pendingWorkoutBefore > 0) {
                        mockStepSource.restoreWorkoutMinutes(pendingWorkoutBefore)
                    }
                    if (!silentWhenEmpty) {
                        _uiState.update {
                            it.copy(errorMessage = formatUserFriendlyError(e))
                        }
                    }
                    return@withLock
                }

                val allPetUpdatesToPersist = (incubatorUpdates.map { it.updatedPet } + foragingUpdatedPets)
                if (allPetUpdatesToPersist.isNotEmpty()) {
                    runCatching {
                        activeGameRepository.updateIncubatorPets(allPetUpdatesToPersist)
                    }
                }
                if (resolution.stepsProcessed > 0L) {
                    runCatching {
                        activeGameRepository.contributeToTribeDailyQuest(
                            tribeId = tribe.id,
                            questDate = DailyChallengeCatalog.todayDateString(nowMillis),
                            questKey = SharedTribeQuestCatalog.TribeStepsQuest.key,
                            delta = resolution.stepsProcessed,
                        )
                    }
                }

                // Log hatched pets and hex mastery milestones to Tribe Chronicle
                if (resolution.petUpdate?.didHatch == true) {
                    val hatched = resolution.petUpdate.updatedPet
                    runCatching {
                        activeGameRepository.logTribeActivity(
                            tribeId = tribe.id,
                            actorPlayerId = player.id,
                            eventType = "pet_hatched",
                            summary = "${player.displayName} hatched ${hatched.name} (${hatched.species})!",
                        )
                    }
                }
                incubatorUpdates.filter { it.didHatch }.forEach { update ->
                    val hatched = update.updatedPet
                    runCatching {
                        activeGameRepository.logTribeActivity(
                            tribeId = tribe.id,
                            actorPlayerId = player.id,
                            eventType = "pet_hatched",
                            summary = "${player.displayName}'s steps hatched ${hatched.name} (${hatched.species}) in the Shared Incubator!",
                        )
                    }
                }
                if (resolution.masteryStarsGained > 0 && !targetHex.isCitadel) {
                    runCatching {
                        activeGameRepository.logTribeActivity(
                            tribeId = tribe.id,
                            actorPlayerId = player.id,
                            eventType = "hex_mastery",
                            summary = "${player.displayName} elevated ${targetHex.displayTitle} to ${resolution.hexMasteryStarsAfter}★ Mastery!",
                        )
                    }
                }

                _uiState.update { current ->
                    current.copy(todaySyncedSteps = current.todaySyncedSteps + resolution.stepsProcessed)
                }
                refreshSnapshot(preferredTribeId = tribe.id)

                val stepEvents = buildList {
                    addAll(resolution.emittedEvents)
                    incubatorUpdates.filter { it.didHatch }.forEach { update ->
                        add(
                            GameEvent.EggHatched(
                                petId = update.updatedPet.id,
                                species = update.updatedPet.species,
                            )
                        )
                    }
                    if (bossDamageDealt > 0L && bossBefore != null) {
                        add(
                            GameEvent.WorldBossDamaged(
                                bossId = bossBefore.id,
                                damage = bossDamageDealt,
                                bossDefeatedNow = bossDefeatedNow,
                            )
                        )
                    }
                }
                val progressionNotice = recordGameEvents(stepEvents)

                val reaction = if (resolution.petUpdate?.didHatch == true) {
                    CompanionReaction.HATCHED
                } else {
                    CompanionReaction.TAP_BOUNCE
                }

                if (resolution.leveledUp && resolution.updatedPlayer.level > player.level) {
                    enqueueCelebration(buildHeroLevelUpEvent(player, resolution.updatedPlayer.level))
                }
                if (resolution.leveledUpSkills.isNotEmpty()) {
                    bumpSkillLevelUpCounts(resolution.leveledUpSkills.keys)
                }
                val beforePartner = state.activePartnerPet
                val partnerUpdate = resolution.petUpdate
                if (beforePartner != null && partnerUpdate != null && (partnerUpdate.didHatch || partnerUpdate.didEvolve)) {
                    enqueueCelebration(buildPetMilestoneEvent(beforePartner, partnerUpdate.updatedPet))
                }
                incubatorUpdates.filter { it.didHatch }.forEach { update ->
                    val beforeEgg = state.tribePets.firstOrNull { it.pet.id == update.updatedPet.id }?.pet
                    if (beforeEgg != null) {
                        enqueueCelebration(buildPetMilestoneEvent(beforeEgg, update.updatedPet))
                    }
                }
                foragingResolution.outcomes.filter { it.petUpdate.didEvolve }.forEach { outcome ->
                    val beforePet = state.campForagingPets.firstOrNull { it.pet.id == outcome.petUpdate.updatedPet.id }?.pet
                    if (beforePet != null) {
                        enqueueCelebration(buildPetMilestoneEvent(beforePet, outcome.petUpdate.updatedPet))
                    }
                }

                val statusHeadline = when {
                    bossDefeatedNow && bossBefore != null ->
                        "Victory! Dealt $bossDamageDealt dmg and defeated ${bossBefore.bossName}! Claim your Boss Chest!"
                    resolution.masteryStarsGained > 0 ->
                        "${targetHex.displayTitle} reached ${resolution.hexMasteryStarsAfter}★ Mastery! (${HexMasteryRules.perkSummary(resolution.hexMasteryStarsAfter)})"
                    resolution.stepsProcessed > 0L && workoutMinutes > 0 ->
                        "Auto-synced ${resolution.stepsProcessed} steps & ${workoutMinutes}m workout!"
                    resolution.stepsProcessed > 0L ->
                        "Synced ${resolution.stepsProcessed} steps across ${targetHex.displayTitle}!"
                    else ->
                        "Logged ${workoutMinutes}m workout: +${resolution.overdriveStepsGranted} Overdrive Steps (2x XP & +25% Rare)!"
                } + progressionNotice

                walkReportSequence += 1L
                val playbackBatch = AdventureEncounterQueue.selectForPlayback(resolution.encounters)
                val marchVignette = if (resolution.stepsProcessed > 0L) {
                    MarchVignetteState(
                        vignetteId = walkReportSequence,
                        stepsWalked = resolution.stepsProcessed.toInt(),
                        staminaRecharged = staminaUpdate.stepRechargeGained,
                        lootHighlights = resolution.lootStacks.take(3),
                        masteryStarGained = resolution.masteryStarsGained > 0,
                        discoveredEggSpecies = discoveredEggSpeciesName,
                    )
                } else {
                    null
                }

                _uiState.update { current ->
                    current.copy(
                        strideRemainderSteps = resolution.remainderSteps.toInt(),
                        lastMarchVignette = marchVignette ?: current.lastMarchVignette,
                        lastStaminaRechargedFromSteps = staminaUpdate.stepRechargeGained,
                        lastAdventureSummary = summaryToPersist
                            ?: current.lastAdventureSummary
                            ?: tickSummary.takeIf { it.stepsWalked > 0 },
                        lastWalkReport = WalkReport(
                            reportId = walkReportSequence,
                            zoneName = targetHex.displayTitle,
                            stepsWalked = resolution.stepsProcessed,
                            actionsResolved = resolution.actionsResolved,
                            xpGained = resolution.xpGained,
                            leveledUpTo = resolution.updatedPlayer.level.takeIf { resolution.leveledUp },
                            drops = resolution.resourceDrops,
                            petHeadline = petHeadline,
                            monstersDefeated = 0,
                            skillXpGained = resolution.skillXpGained,
                            leveledUpSkills = resolution.leveledUpSkills,
                            workoutMinutesSynced = workoutMinutes,
                            overdriveStepsUsed = resolution.overdriveStepsUsed,
                            overdriveStepsRemaining = resolution.overdriveStepsRemaining,
                            bonusEggDiscovered = discoveredEggSpeciesName != null,
                            worldBossDamageDealt = bossDamageDealt,
                            worldBossDefeated = bossDefeatedNow,
                            staminaRecharged = staminaUpdate.stepRechargeGained,
                            partnerElementMatched = resolution.partnerElementMatched,
                            partnerElementYieldBonusPct = resolution.partnerElementYieldBonusPct,
                            partnerBondBonusPct = resolution.partnerBondBonusPct,
                        ),
                        pendingAdventureEncounters = AdventureEncounterQueue.enqueue(
                            existingQueue = current.pendingAdventureEncounters,
                            resolvedEncounters = resolution.encounters,
                        ),
                        companionReaction = reaction,
                        companionReactionCount = current.companionReactionCount + 1,
                        statusMessage = if (!silentWhenEmpty || summaryToPersist != null || resolution.masteryStarsGained > 0 || bossDefeatedNow) {
                            statusHeadline
                        } else {
                            current.statusMessage
                        },
                    )
                }
                playbackBatch.forEach { encounter ->
                    _adventureEncounterEvents.tryEmit(encounter)
                }
            } finally {
                _uiState.update { it.copy(isAutoSyncing = false) }
            }
        }
    }

    private fun buildPetHeadline(
        discoveredEggSpeciesName: String?,
        resolution: StepResolutionResult,
        stepDelta: Long,
    ): String? = when {
        discoveredEggSpeciesName != null ->
            "Rare discovery! Found a $discoveredEggSpeciesName Egg for the Tribe Incubator!"
        resolution.petUpdate != null && stepDelta > 0L -> resolution.petUpdate.let { petUpdate ->
            when {
                petUpdate.didHatch -> "${petUpdate.updatedPet.name} hatched from the Mystery Egg!"
                petUpdate.updatedPet.stage == PetStage.EGG ->
                    "Egg warmed by ${petUpdate.hatchStepsApplied} steps (${petUpdate.updatedPet.hatchStepsRemaining} left to hatch)."
                petUpdate.didEvolve ->
                    "${petUpdate.updatedPet.name} evolved into ${petUpdate.updatedPet.stage.displayName}!"
                else ->
                    "${petUpdate.updatedPet.name} gained +${petUpdate.bondXpGained} Bond XP."
            }
        }
        else -> null
    }

    fun claimWorldBossChest() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val boss = state.activeWorldBoss ?: return

        if (!boss.defeated) {
            _uiState.update {
                it.copy(errorMessage = "${boss.bossName} must be defeated before claiming the Boss Chest.")
            }
            return
        }
        if (boss.hasClaimedReward(player.id)) {
            _uiState.update {
                it.copy(errorMessage = "You already claimed this week's Boss Chest!")
            }
            return
        }

        val reward = WorldBossCatalog.chestRewardFor(boss)
        val newXp = player.xp + reward.xpBonus
        val updatedPlayer = player.copy(
            xp = newXp,
            level = LevelProgression.levelForTotalXp(newXp),
        )

        runGuarded {
            activeGameRepository.claimWorldBossReward(
                playerId = player.id,
                tribeId = tribe.id,
                bossId = boss.id,
                reward = reward,
                currentPersonalInventory = state.personalInventory,
                updatedPlayer = updatedPlayer,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            if (updatedPlayer.level > player.level) {
                enqueueCelebration(buildHeroLevelUpEvent(player, updatedPlayer.level))
            }
            val lootSummary = reward.materials.entries.joinToString(", ") { (key, qty) ->
                "+$qty ${key.displayName}"
            }
            _uiState.update {
                it.copy(
                    statusMessage = "Claimed Boss Chest: $lootSummary, +${reward.xpBonus} XP & a ${reward.bonusEggDisplayName} Mystery Egg!",
                )
            }
        }
    }

    fun fuseTribePets(
        petAId: String,
        petBId: String,
        customName: String,
    ) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        val petAEntry = state.tribePets.firstOrNull { it.pet.id == petAId }
        val petBEntry = state.tribePets.firstOrNull { it.pet.id == petBId }
        if (petAEntry == null || petBEntry == null) {
            _uiState.update { it.copy(errorMessage = "Select two Sanctuary Adults to fuse.") }
            return
        }

        when (val validation = PetFusionCatalog.validateFusion(petAEntry, petBEntry)) {
            is PetFusionValidation.Invalid -> {
                _uiState.update { it.copy(errorMessage = validation.reason) }
                return
            }

            is PetFusionValidation.Valid -> {
                val targetSpecies = validation.recipe.resultSpecies
                val fusionCosts = PetFusionCatalog.fusionCost(targetSpecies.rarity)
                if (!state.personalInventory.canAffordItems(fusionCosts)) {
                    val costSummary = fusionCosts.entries.joinToString(", ") { (itemId, qty) ->
                        "${qty}x ${ItemDisplayResolver.resolve(itemId).displayName}"
                    }
                    _uiState.update {
                        it.copy(
                            errorMessage = "Fusion requires $costSummary in your personal pack.",
                        )
                    }
                    return
                }
                val isAlreadyDiscovered = state.fusionCodex.any {
                    it.resultSpecies.equals(targetSpecies.speciesKey, ignoreCase = true)
                }
                val inheritedTraits = PetFusionCatalog.inheritTraits(petAEntry.pet, petBEntry.pet)
                val cleanName = customName.trim().ifBlank {
                    if (isAlreadyDiscovered) targetSpecies.defaultHatchedName else "Mystery Egg"
                }
                runGuarded {
                    activeGameRepository.fuseTribePets(
                        tribeId = tribe.id,
                        petAId = petAEntry.pet.id,
                        petBId = petBEntry.pet.id,
                        newName = cleanName,
                        resultSpecies = targetSpecies.speciesKey,
                        resultRarity = targetSpecies.rarity,
                        inheritedTraits = inheritedTraits,
                    )
                    val player = state.player
                    if (player != null) {
                        val bondingXp = if (targetSpecies.rarity == PetRarity.MYTHIC) 250L else 120L
                        val updatedSkills = state.playerSkills.withAddedXp(player.id, SkillType.BONDING, bondingXp)
                        val updatedBondingSkill = updatedSkills.skillOf(player.id, SkillType.BONDING)
                        activeGameRepository.savePlayerSkill(player.id, updatedBondingSkill)
                        if (updatedBondingSkill.level > state.playerSkills.levelOf(SkillType.BONDING)) {
                            bumpSkillLevelUpCounts(listOf(SkillType.BONDING))
                        }
                    }
                    refreshSnapshot(preferredTribeId = tribe.id)
                    val progressionNotice = recordGameEvents(
                        listOf(
                            GameEvent.PetsFused(
                                resultSpecies = targetSpecies.speciesKey,
                                isNewCodexDiscovery = !isAlreadyDiscovered,
                            )
                        )
                    )
                    val message = if (isAlreadyDiscovered) {
                        "Fusion complete! ${petAEntry.pet.name} & ${petBEntry.pet.name} became a ${targetSpecies.displayName} Egg ($cleanName) in the Shared Incubator!$progressionNotice"
                    } else {
                        "New Codex Discovery! ${petAEntry.pet.name} & ${petBEntry.pet.name} fused into a mysterious ${targetSpecies.rarity.displayName} Hybrid Egg in the Shared Incubator!$progressionNotice"
                    }
                    _uiState.update { current ->
                        current.copy(
                            statusMessage = message,
                            companionReaction = CompanionReaction.HATCHED,
                            companionReactionCount = current.companionReactionCount + 1,
                        )
                    }
                }
            }
        }
    }

    fun tapCompanion() {
        _uiState.update { current ->
            current.copy(
                companionReaction = CompanionReaction.TAP_BOUNCE,
                companionReactionCount = current.companionReactionCount + 1,
            )
        }
    }

    fun feedActivePartnerTreat(treatId: String = PetTreatItem.RawSunberry.id) {
        val partner = _uiState.value.activePartnerPet
        if (partner == null) {
            _uiState.update { it.copy(errorMessage = "Equip a Tribe companion first before feeding treats.") }
            return
        }
        feedPetTreat(petId = partner.id, treatId = treatId)
    }

    fun feedPetTreat(petId: String, treatId: String = PetTreatItem.RawSunberry.id) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val petEntry = state.tribePets.firstOrNull { it.pet.id == petId } ?: return
        val pet = petEntry.pet
        val treat = ConsumableCatalog.byId(treatId) ?: return

        if (pet.isEgg) {
            _uiState.update {
                it.copy(
                    errorMessage = "Walk ${pet.hatchStepsRemaining} more steps to hatch this egg before feeding treats!",
                )
            }
            return
        }
        if (petEntry.isOnExpedition) {
            _uiState.update {
                it.copy(errorMessage = "${pet.name} is currently out on an expedition.")
            }
            return
        }
        val ownedCount = state.personalInventory.quantityOf(treat.id)
        if (ownedCount < 1L) {
            _uiState.update {
                it.copy(errorMessage = "You need at least 1 ${treat.displayName} in your pack.")
            }
            return
        }

        val stats = PlayerStatsCalculator.compute(
            player = player,
            skills = state.playerSkills,
            loadout = state.playerLoadout,
            tribeBuildings = state.tribeBuildings,
            achievementBonuses = state.achievementBonuses,
            homesteadPerks = state.homesteadPerks,
        )
        val treatMultiplier = stats.petBondMultiplier + stats.alchemyTreatBonusPct
        val feedResult = PetProgression.feedTreat(
            pet = pet,
            treat = treat,
            bondXpMultiplier = treatMultiplier,
        )
        val updatedSkills = state.playerSkills.withAddedXp(
            playerId = player.id,
            skill = SkillType.BONDING,
            xpDelta = feedResult.beastTamingXpGained,
        )
        val updatedBeastSkill = updatedSkills.skillOf(player.id, SkillType.BONDING)

        runGuarded {
            activeGameRepository.feedPetTreat(
                playerId = player.id,
                treatItemId = treat.id,
                updatedTreatCount = ownedCount - 1L,
                updatedPet = feedResult.updatedPet,
                updatedBeastTamingSkill = updatedBeastSkill,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            if (feedResult.didEvolve) {
                enqueueCelebration(buildPetMilestoneEvent(pet, feedResult.updatedPet))
            }
            if (updatedBeastSkill.level > state.playerSkills.levelOf(SkillType.BONDING)) {
                bumpSkillLevelUpCounts(listOf(SkillType.BONDING))
            }
            val progressionNotice = recordGameEvents(
                listOf(
                    GameEvent.PetTreatFed(
                        petId = pet.id,
                        treatId = treat.id,
                        isFavoriteTreat = feedResult.isFavoriteTreat,
                    )
                )
            )
            val favTag = if (feedResult.isFavoriteTreat) " (★ 2x Favorite Treat!)" else ""
            val headline = when {
                feedResult.didEvolve ->
                    "${feedResult.updatedPet.name} loved the ${treat.displayName}$favTag and evolved into ${feedResult.updatedPet.stage.displayName} (Lv. ${feedResult.updatedPet.level})!"
                feedResult.didLevelUp ->
                    "${feedResult.updatedPet.name} leveled up to Lv. ${feedResult.updatedPet.level}$favTag (+${feedResult.bondXpGained} Bond XP)!"
                else ->
                    "Fed ${treat.displayName}$favTag to ${feedResult.updatedPet.name} (+${feedResult.bondXpGained} Bond XP, +${feedResult.beastTamingXpGained} Beast-Taming XP)!"
            } + progressionNotice
            _uiState.update { current ->
                current.copy(
                    statusMessage = headline,
                    companionReaction = CompanionReaction.FED_SUNBERRY,
                    companionReactionCount = current.companionReactionCount + 1,
                )
            }
        }
    }

    fun renamePet(petId: String, newName: String) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        val cleanName = newName.trim()
        if (cleanName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter a name for your companion.") }
            return
        }
        runGuarded {
            activeGameRepository.renamePet(petId = petId, newName = cleanName)
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Renamed companion to $cleanName!")
            }
        }
    }

    fun adoptSanctuaryEgg() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val sunberriesHave = state.personalInventory.quantityOf(ItemKey.SUNBERRY)
        if (sunberriesHave < EGG_ADOPTION_SUNBERRY_COST) {
            _uiState.update {
                it.copy(
                    errorMessage = "Need $EGG_ADOPTION_SUNBERRY_COST Sunberries in your pack to adopt a new Mystery Egg (have $sunberriesHave).",
                )
            }
            return
        }

        val speciesInfo = PetSpeciesCatalog.nextAdoptionSpecies(state.tribePets.size)
        runGuarded {
            activeGameRepository.adoptSanctuaryEgg(
                playerId = player.id,
                tribeId = tribe.id,
                species = speciesInfo.speciesKey,
                updatedSunberryCount = sunberriesHave - EGG_ADOPTION_SUNBERRY_COST,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(
                    statusMessage = "Placed a ${speciesInfo.element.displayName}-attuned ${speciesInfo.displayName} Egg into the Shared Incubator!",
                )
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun dispatchExpedition(
        petId: String,
        targetCoord: HexCoordinate,
        duration: ExpeditionDuration,
    ) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val petEntry = state.tribePets.firstOrNull { it.pet.id == petId } ?: return
        val pet = petEntry.pet
        if (!petEntry.isAvailableInSanctuary) {
            _uiState.update {
                it.copy(errorMessage = "Only pets resting in the Sanctuary can be sent on expeditions.")
            }
            return
        }
        if (pet.isEgg) {
            _uiState.update {
                it.copy(errorMessage = "Hatch ${pet.species} first before sending it on an expedition.")
            }
            return
        }
        val targetHex = state.exploredHexes.firstOrNull { it.coordinate == targetCoord && !it.isCitadel }
        if (targetHex == null) {
            _uiState.update {
                it.copy(errorMessage = "Select an unlocked wild hex to dispatch ${pet.name}.")
            }
            return
        }

        val startedAt = Clock.System.now().toEpochMilliseconds()
        val finishesAt = startedAt + ExpeditionResolver.effectiveDurationMillis(
            pet = pet,
            duration = duration,
            targetHexMasteryStars = targetHex.effectiveMasteryStars,
        )
        runGuarded {
            activeGameRepository.dispatchPetExpedition(
                tribeId = tribe.id,
                petId = pet.id,
                dispatchedByPlayerId = player.id,
                targetCoordinate = targetCoord,
                startedAtEpochMillis = startedAt,
                finishesAtEpochMillis = finishesAt,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            val progressionNotice = recordGameEvents(
                listOf(
                    GameEvent.ExpeditionDispatched(
                        petId = pet.id,
                        targetCoordinate = targetCoord,
                    )
                )
            )
            val bonusTag = if (ExpeditionResolver.isElementMatched(pet, targetHex.biome)) {
                " (+30% Element Match!)"
            } else {
                ""
            }
            _uiState.update {
                it.copy(
                    statusMessage = "Dispatched ${pet.name} to ${targetHex.displayTitle} for ${duration.label}$bonusTag!$progressionNotice",
                )
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun claimExpedition(expeditionId: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val expedition = state.activeExpeditions.firstOrNull { it.id == expeditionId } ?: return
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        if (!expedition.isReadyAt(nowMillis)) {
            val remaining = CraftingCalculator.formatCountdown(expedition.remainingSecondsAt(nowMillis))
            _uiState.update {
                it.copy(errorMessage = "Expedition still has $remaining remaining.")
            }
            return
        }

        val petEntry = state.tribePets.firstOrNull { it.pet.id == expedition.petId } ?: return
        val targetHex = state.exploredHexes.firstOrNull { it.coordinate == expedition.targetCoordinate }
            ?: ExploredHex(
                tribeId = tribe.id,
                coordinate = expedition.targetCoordinate,
                biome = HexBiome.WHISPERING_WOODS,
                tier = 1,
            )

        val reward = ExpeditionResolver.resolveReward(
            pet = petEntry.pet,
            targetHex = targetHex,
            durationHours = expedition.durationHours,
            sanctuaryLevel = state.tribeBuildings.levelOf(BuildingType.PET_SANCTUARY),
        )
        val updatedSkills = state.playerSkills.withAddedXp(
            playerId = player.id,
            skill = SkillType.BONDING,
            xpDelta = reward.beastTamingXpGained,
        )
        val updatedBeastSkill = updatedSkills.skillOf(player.id, SkillType.BONDING)

        runGuarded {
            activeGameRepository.claimPetExpedition(
                playerId = player.id,
                tribeId = tribe.id,
                expeditionId = expedition.id,
                updatedPet = reward.updatedPet,
                resourceDrops = reward.resourceDrops,
                currentPersonalInventory = state.personalInventory,
                updatedBeastTamingSkill = updatedBeastSkill,
            )
            runCatching {
                activeGameRepository.logTribeActivity(
                    tribeId = tribe.id,
                    actorPlayerId = player.id,
                    eventType = "expedition_claimed",
                    summary = "${player.displayName} claimed ${reward.updatedPet.name}'s expedition from ${targetHex.displayTitle} (+${reward.totalLootCount} loot)!",
                )
            }
            refreshSnapshot(preferredTribeId = tribe.id)
            if (reward.updatedPet.stage != petEntry.pet.stage) {
                enqueueCelebration(buildPetMilestoneEvent(petEntry.pet, reward.updatedPet))
            }
            if (updatedBeastSkill.level > state.playerSkills.levelOf(SkillType.BONDING)) {
                bumpSkillLevelUpCounts(listOf(SkillType.BONDING))
            }
            val lootSummary = reward.resourceDrops.entries.joinToString(", ") { (k, v) -> "+$v ${k.displayName}" }
            val matchTag = if (reward.elementMatched) " (+30% Element Bonus!)" else ""
            _uiState.update {
                it.copy(
                    statusMessage = "${reward.updatedPet.name} returned from ${targetHex.displayTitle}$matchTag: $lootSummary & +${reward.bondXpGained} Bond XP!",
                )
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun fastForwardSandboxExpedition(expeditionId: String) {
        val state = _uiState.value
        if (!state.isLocalSandboxMode) return
        val tribe = state.activeTribe ?: return
        runGuarded {
            activeGameRepository.fastForwardExpeditionForSandbox(
                expeditionId = expeditionId,
                nowEpochMillis = Clock.System.now().toEpochMilliseconds(),
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Expedition timer fast-forwarded for sandbox testing!")
            }
        }
    }

    fun equipPartnerPet(petId: String) {
        val tribe = _uiState.value.activeTribe ?: return
        runGuarded {
            activeGameRepository.equipPartnerPet(tribeId = tribe.id, petId = petId)
            refreshSnapshot(preferredTribeId = tribe.id)
            val progressionNotice = recordGameEvents(listOf(GameEvent.PartnerPetEquipped(petId)))
            _uiState.update { current ->
                current.copy(
                    statusMessage = "Companion equipped as your active walking partner!$progressionNotice",
                    companionReaction = CompanionReaction.TAP_BOUNCE,
                    companionReactionCount = current.companionReactionCount + 1,
                )
            }
        }
    }

    fun returnActivePartnerToSanctuary() {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        val partner = state.activePartnerPet ?: return
        runGuarded {
            activeGameRepository.returnPartnerPetToSanctuary(tribeId = tribe.id, petId = partner.id)
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Returned ${partner.name} to the Tribe Sanctuary.")
            }
        }
    }

    fun equipGearItem(itemKey: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val item = EquipmentCatalog.byId(itemKey) ?: return
        if (state.personalInventory.quantityOf(item.id) <= 0L) {
            _uiState.update {
                it.copy(errorMessage = "Craft ${item.displayName} in the Forge before equipping it.")
            }
            return
        }

        runGuarded {
            val previousEntry = state.playerLoadout.equippedEntry(item.slot)
            if (previousEntry != null && previousEntry.itemKey != item.id && previousEntry.socketedRuneIds.isNotEmpty()) {
                var runningInventory = state.personalInventory
                for (runeKey in previousEntry.socketedRuneIds) {
                    runningInventory = runningInventory.withDelta(runeKey, 1L)
                    activeGameRepository.setEquipmentRunes(
                        playerId = player.id,
                        slot = item.slot,
                        socketedRuneIds = emptyList(),
                        consumedRuneKey = null,
                        refundedRuneKey = runeKey,
                        updatedInventory = runningInventory,
                    )
                }
            }
            activeGameRepository.equipItem(
                playerId = player.id,
                slot = item.slot,
                itemKey = item.id,
            )
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            _uiState.update {
                it.copy(statusMessage = "Equipped ${item.displayName} in ${item.slot.displayName} slot!")
            }
        }
    }

    fun unequipGearSlot(slot: EquipmentSlot) {
        val state = _uiState.value
        val player = state.player ?: return
        val previousEntry = state.playerLoadout.equippedEntry(slot) ?: return

        runGuarded {
            if (previousEntry.socketedRuneIds.isNotEmpty()) {
                var runningInventory = state.personalInventory
                for (runeKey in previousEntry.socketedRuneIds) {
                    runningInventory = runningInventory.withDelta(runeKey, 1L)
                    activeGameRepository.setEquipmentRunes(
                        playerId = player.id,
                        slot = slot,
                        socketedRuneIds = emptyList(),
                        consumedRuneKey = null,
                        refundedRuneKey = runeKey,
                        updatedInventory = runningInventory,
                    )
                }
            }
            activeGameRepository.unequipSlot(playerId = player.id, slot = slot)
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            _uiState.update {
                it.copy(statusMessage = "Unequipped ${slot.displayName} slot.")
            }
        }
    }

    fun ascendPet(petId: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val petEntry = state.tribePets.firstOrNull { it.pet.id == petId } ?: return
        val pet = petEntry.pet

        if (!PetProgression.canAscend(pet)) {
            _uiState.update {
                it.copy(
                    errorMessage = "${pet.name} must reach Adult stage & Max Bond (Lv. ${PetProgression.MAX_PET_LEVEL}) before Ascending.",
                )
            }
            return
        }
        val costs = PetProgression.ascensionCost(pet.speciesInfo)
        if (!state.personalInventory.canAffordItems(costs)) {
            val summary = costs.entries.joinToString(", ") { (k, q) ->
                "${q}x ${ItemDisplayResolver.resolve(k).displayName}"
            }
            _uiState.update {
                it.copy(errorMessage = "Ascension requires $summary in your pack.")
            }
            return
        }

        val shardCost = (costs[ArenaRewardItem.StarlightShard.id] ?: 0L).toInt()
        val essenceEntry = costs.entries.firstOrNull { it.key != ArenaRewardItem.StarlightShard.id }
        val essenceKey = essenceEntry?.key ?: ProgressionMaterialItem.Tier3Essence.id
        val essenceCost = (essenceEntry?.value ?: 0L).toInt()
        val ascendedPet = PetProgression.ascend(pet)
        val updatedSkills = state.playerSkills.withAddedXp(player.id, SkillType.BONDING, 250L)
        val updatedBondingSkill = updatedSkills.skillOf(player.id, SkillType.BONDING)

        runGuarded {
            activeGameRepository.ascendTribePet(
                playerId = player.id,
                tribeId = tribe.id,
                petId = pet.id,
                essenceKey = essenceKey,
                essenceCost = essenceCost,
                shardCost = shardCost,
                updatedPet = ascendedPet,
                updatedBondingSkill = updatedBondingSkill,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            if (updatedBondingSkill.level > state.playerSkills.levelOf(SkillType.BONDING)) {
                bumpSkillLevelUpCounts(listOf(SkillType.BONDING))
            }
            enqueueCelebration(buildPetMilestoneEvent(pet, ascendedPet))
            _uiState.update {
                it.copy(
                    statusMessage = "✨ ${pet.name} Ascended! Unlocked +50% ${pet.speciesInfo.primaryStat.label} and ${pet.speciesInfo.ascendedTrait.displayName}!",
                )
            }
        }
    }

    fun socketRune(slot: EquipmentSlot, socketIndex: Int, runeId: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val equipped = state.playerLoadout.equippedEntry(slot) ?: return
        val equipmentItem = EquipmentCatalog.byId(equipped.itemKey) ?: return
        val rune = RuneCatalog.byId(runeId) ?: return
        if (socketIndex !in 0 until equipmentItem.runeSocketCount) {
            _uiState.update {
                it.copy(errorMessage = "${equipmentItem.displayName} does not have Rune Socket #${socketIndex + 1}.")
            }
            return
        }
        if (state.personalInventory.quantityOf(rune.id) < 1L) {
            _uiState.update {
                it.copy(errorMessage = "Craft ${rune.displayName} in the Forge first.")
            }
            return
        }
        val replacedRuneId = equipped.socketedRuneIds.getOrNull(socketIndex)
        if (replacedRuneId == rune.id) return

        val nextList = equipped.socketedRuneIds.toMutableList()
        if (socketIndex < nextList.size) {
            nextList[socketIndex] = rune.id
        } else {
            nextList.add(rune.id)
        }
        var updatedInv = state.personalInventory.withDelta(rune.id, -1L)
        if (replacedRuneId != null) {
            updatedInv = updatedInv.withDelta(replacedRuneId, 1L)
        }
        val updatedSkills = state.playerSkills.withAddedXp(player.id, SkillType.FORGING, 35L)
        val updatedForging = updatedSkills.skillOf(player.id, SkillType.FORGING)

        runGuarded {
            activeGameRepository.setEquipmentRunes(
                playerId = player.id,
                slot = slot,
                socketedRuneIds = nextList,
                consumedRuneKey = rune.id,
                refundedRuneKey = replacedRuneId,
                updatedInventory = updatedInv,
            )
            activeGameRepository.savePlayerSkill(player.id, updatedForging)
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            if (updatedForging.level > state.playerSkills.levelOf(SkillType.FORGING)) {
                bumpSkillLevelUpCounts(listOf(SkillType.FORGING))
            }
            _uiState.update {
                it.copy(statusMessage = "Socketed ${rune.displayName} into ${equipmentItem.displayName}!")
            }
        }
    }

    fun unsocketRune(slot: EquipmentSlot, socketIndex: Int) {
        val state = _uiState.value
        val player = state.player ?: return
        val equipped = state.playerLoadout.equippedEntry(slot) ?: return
        val removedRuneId = equipped.socketedRuneIds.getOrNull(socketIndex) ?: return
        val rune = RuneCatalog.byId(removedRuneId)
        val nextList = equipped.socketedRuneIds.toMutableList().apply { removeAt(socketIndex) }
        val updatedInv = state.personalInventory.withDelta(removedRuneId, 1L)

        runGuarded {
            activeGameRepository.setEquipmentRunes(
                playerId = player.id,
                slot = slot,
                socketedRuneIds = nextList,
                consumedRuneKey = null,
                refundedRuneKey = removedRuneId,
                updatedInventory = updatedInv,
            )
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            _uiState.update {
                it.copy(statusMessage = "Removed ${rune?.displayName ?: removedRuneId} and returned it to your pack.")
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun startCraft(recipeId: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val recipe = RecipeCatalog.byId(recipeId) ?: return
        val buildingLevel = state.tribeBuildings.levelOf(recipe.station.buildingType)

        if (buildingLevel < recipe.requiredBuildingLevel) {
            _uiState.update {
                it.copy(
                    errorMessage = "Requires ${recipe.station.displayName} Lv. ${recipe.requiredBuildingLevel} (currently Lv. $buildingLevel).",
                )
            }
            return
        }

        val itemCosts = recipe.allItemCosts
        if (!state.personalInventory.canAffordItems(itemCosts)) {
            _uiState.update {
                it.copy(errorMessage = "Insufficient personal materials or catalysts to craft ${recipe.displayName}.")
            }
            return
        }

        val updatedInventory = state.personalInventory.withSpentItems(itemCosts)
        val effectiveSeconds = CraftingCalculator.effectiveDurationSeconds(
            recipe = recipe,
            craftingSkillLevel = state.playerSkills.levelOf(SkillType.FORGING),
            stationBuildingLevel = buildingLevel,
            achievementCraftReductionPct = state.achievementBonuses.craftDurationReductionPct,
            homesteadAlchemyReductionPct = state.homesteadPerks.alchemyCraftSpeedReductionPct,
        )
        val startedAt = Clock.System.now().toEpochMilliseconds()
        val finishesAt = startedAt + (effectiveSeconds * 1000L)

        runGuarded {
            activeGameRepository.startCraftingJob(
                playerId = player.id,
                recipeKey = recipe.id,
                updatedPersonalInventory = updatedInventory,
                spentItemIds = itemCosts.keys,
                startedAtEpochMillis = startedAt,
                finishesAtEpochMillis = finishesAt,
            )
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            _uiState.update {
                it.copy(
                    statusMessage = "Started crafting ${recipe.displayName} (${CraftingCalculator.formatCountdown(effectiveSeconds)})!",
                )
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun claimCraft(jobId: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val job = state.activeCraftingJobs.firstOrNull { it.id == jobId } ?: return
        val recipe = RecipeCatalog.byId(job.recipeKey) ?: return
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        if (!job.isReadyAt(nowMillis)) {
            val remaining = CraftingCalculator.formatCountdown(job.remainingSecondsAt(nowMillis))
            _uiState.update {
                it.copy(errorMessage = "${recipe.displayName} still has $remaining remaining.")
            }
            return
        }

        val updatedOutputQty = state.personalInventory.quantityOf(recipe.outputItemId) + recipe.outputQuantity
        val updatedSkills = state.playerSkills.withAddedXp(
            playerId = player.id,
            skill = SkillType.FORGING,
            xpDelta = recipe.craftingXpReward,
        )
        val updatedCraftingSkill = updatedSkills.skillOf(player.id, SkillType.FORGING)

        runGuarded {
            activeGameRepository.claimCraftingJob(
                playerId = player.id,
                jobId = job.id,
                outputItemId = recipe.outputItemId,
                updatedOutputQuantity = updatedOutputQty,
                updatedCraftingSkill = updatedCraftingSkill,
            )
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            if (updatedCraftingSkill.level > state.playerSkills.levelOf(SkillType.FORGING)) {
                bumpSkillLevelUpCounts(listOf(SkillType.FORGING))
            }
            val progressionNotice = recordGameEvents(
                listOf(
                    GameEvent.ItemCrafted(
                        recipeId = recipe.id,
                        station = recipe.station,
                        category = recipe.category,
                        outputQuantity = recipe.outputQuantity,
                    )
                )
            )
            _uiState.update {
                it.copy(
                    statusMessage = "Claimed ${recipe.outputQuantity}x ${recipe.displayName} (+${recipe.craftingXpReward} Crafting XP)!$progressionNotice",
                )
            }
        }
    }

    fun upgradeTribeBuilding(building: BuildingType) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        val currentLevel = state.tribeBuildings.levelOf(building)
        if (currentLevel >= BuildingCatalog.MAX_LEVEL) {
            _uiState.update {
                it.copy(errorMessage = "${building.displayName} is already at maximum level (${BuildingCatalog.MAX_LEVEL}).")
            }
            return
        }

        val cost = BuildingCatalog.upgradeCost(building, currentLevel)
        if (!state.tribeInventory.canAffordItems(cost.allItemCosts)) {
            val missingSummary = cost.allItemCosts.entries.joinToString(", ") { (itemId, qty) ->
                "$qty ${ItemDisplayResolver.resolve(itemId).displayName}"
            }
            _uiState.update {
                it.copy(
                    errorMessage = "Tribe Storehouse needs $missingSummary to upgrade ${building.displayName}.",
                )
            }
            return
        }

        val previousVillageLevel = state.tribeBuildings.totalVillageLevel
        runGuarded {
            val newLevel = activeGameRepository.upgradeTribeBuilding(
                tribeId = tribe.id,
                buildingType = building,
                woodCost = cost.oakWood,
                stoneCost = cost.riverStone,
                oreCost = cost.ironOre,
                berryCost = cost.sunberry,
                starlightShardCost = cost.starlightShards,
            )
            val player = state.player
            if (player != null) {
                runCatching {
                    activeGameRepository.logTribeActivity(
                        tribeId = tribe.id,
                        actorPlayerId = player.id,
                        eventType = "building_upgraded",
                        summary = "${player.displayName} upgraded ${building.displayName} to Lv. $newLevel!",
                    )
                }
            }
            refreshSnapshot(preferredTribeId = tribe.id)
            val newVillageLevel = _uiState.value.tribeBuildings.totalVillageLevel
            if (newVillageLevel > previousVillageLevel) {
                val tier = buildingVisualTier(newLevel)
                enqueueCelebration(
                    MilestoneCelebrationEvent.TribeVillageLevelUp(
                        eventId = nextCelebrationId(),
                        tribeName = tribe.name,
                        newVillageLevel = newVillageLevel,
                        upgradedBuildingName = building.displayName,
                        buildingNewLevel = newLevel,
                        buildingSprite = BuildingCatalog.definitionFor(building).spriteForTier(tier.name),
                        perkSummary = BuildingCatalog.currentBuffSummary(building, newLevel),
                    )
                )
            }
            _uiState.update {
                it.copy(statusMessage = "Upgraded ${building.displayName} to Lv. $newLevel!")
            }
        }
    }

    fun donateResourceToTribe(itemKey: ItemKey, amount: Long) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        if (amount <= 0L) {
            _uiState.update { it.copy(errorMessage = "Enter a positive amount to donate.") }
            return
        }
        if (state.personalInventory.quantityOf(itemKey) < amount) {
            _uiState.update {
                it.copy(errorMessage = "You don't have $amount ${itemKey.displayName} in your pack.")
            }
            return
        }

        runGuarded {
            activeGameRepository.donateToTribe(
                tribeId = tribe.id,
                itemKey = itemKey,
                amount = amount,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            val progressionNotice = recordGameEvents(
                listOf(
                    GameEvent.ResourceDonated(
                        itemKey = itemKey,
                        amount = amount,
                    )
                )
            )
            _uiState.update {
                it.copy(statusMessage = "Donated $amount ${itemKey.displayName} to ${tribe.name}'s Storehouse!$progressionNotice")
            }
        }
    }

    fun donateItemToTribe(itemId: String, amount: Long) {
        val itemKey = ItemKey.fromDbKey(itemId)
        if (itemKey != null && itemKey in ItemKey.personalResources) {
            donateResourceToTribe(itemKey, amount)
            return
        }
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        if (amount <= 0L) {
            _uiState.update { it.copy(errorMessage = "Enter a positive amount to donate.") }
            return
        }
        val owned = state.personalInventory.quantityOf(itemId)
        val info = ItemDisplayResolver.resolve(itemId)
        if (owned < amount) {
            _uiState.update {
                it.copy(errorMessage = "You don't have $amount ${info.displayName} in your pack.")
            }
            return
        }

        runGuarded {
            activeGameRepository.donateItemToTribe(
                tribeId = tribe.id,
                itemId = itemId,
                amount = amount,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Donated $amount ${info.displayName} to ${tribe.name}'s Storehouse!")
            }
        }
    }

    fun assignPetToCampForaging(petId: String) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        val petEntry = state.tribePets.firstOrNull { it.pet.id == petId } ?: return
        if (petEntry.pet.isEgg) {
            _uiState.update { it.copy(errorMessage = "Hatch an egg before assigning it to Camp Foraging.") }
            return
        }
        if (state.campForagingPets.size >= state.maxCampForagingSlots) {
            _uiState.update {
                it.copy(errorMessage = "All ${state.maxCampForagingSlots} Camp Foraging slots are full. Upgrade Pet Sanctuary to unlock more slots.")
            }
            return
        }
        runGuarded {
            activeGameRepository.assignPetToCampForaging(tribe.id, petId)
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "${petEntry.pet.name} is now foraging for Sunberries and Egg Shards while you walk!")
            }
        }
    }

    fun removePetFromCampForaging(petId: String) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        val petEntry = state.tribePets.firstOrNull { it.pet.id == petId }
        runGuarded {
            activeGameRepository.removePetFromCampForaging(tribe.id, petId)
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "${petEntry?.pet?.name ?: "Companion"} returned from Camp Foraging to the Sanctuary.")
            }
        }
    }

    fun adoptSanctuaryEggWithShards() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val shardId = ProgressionMaterialItem.EggShard.id
        val shardOwned = state.personalInventory.quantityOf(shardId)
        val cost = CampForagingResolver.EGG_SHARD_ADOPTION_COST
        if (shardOwned < cost) {
            _uiState.update {
                it.copy(errorMessage = "Need $cost Egg Shards to incubate a Mystery Egg (have $shardOwned).")
            }
            return
        }
        val species = PetSpeciesCatalog.nextAdoptionSpecies(state.tribePets.size)
        runGuarded {
            val pet = activeGameRepository.adoptSanctuaryEggWithShards(
                playerId = player.id,
                tribeId = tribe.id,
                species = species.speciesKey,
                updatedEggShardCount = shardOwned - cost,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Incubated a ${pet.speciesInfo.displayName} Mystery Egg using $cost Egg Shards!")
            }
        }
    }

    fun claimSharedTribeQuest(questId: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val quest = state.sharedTribeQuests.firstOrNull { it.id == questId } ?: return
        if (!quest.canClaim(player.id)) {
            _uiState.update { it.copy(errorMessage = "This Shared Tribe Quest is not ready to claim yet.") }
            return
        }
        val def = SharedTribeQuestCatalog.byKey(quest.questKey) ?: return
        runGuarded {
            activeGameRepository.claimTribeDailyQuestReward(
                questId = quest.id,
                rewardItems = def.rewardItems,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            enqueueBanner(
                AchievementQuestBannerEvent(
                    bannerId = nextBannerId(),
                    kind = BannerNotificationKind.TRIBE_QUEST,
                    title = "Tribe Quest Complete!",
                    subtitle = "${def.title} • ${def.rewardSummary}",
                    sprite = def.sprite,
                    fallbackBadge = "TRIBE",
                )
            )
            _uiState.update {
                it.copy(statusMessage = "Claimed Shared Tribe Quest: ${def.rewardSummary}!")
            }
        }
    }

    fun updateCombatGambit(gambit: CombatGambit) {
        val state = _uiState.value
        val player = state.player ?: return
        val sanitized = gambit.sanitized()
        runGuarded {
            activeGameRepository.updateCombatGambit(playerId = player.id, gambit = sanitized)
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            _uiState.update {
                it.copy(
                    statusMessage = "Saved Combat Tactics (Elemental Focus: ${if (sanitized.prioritizeElementalAdvantage) "On" else "Off"}).",
                )
            }
        }
    }

    fun updateHeroCustomization(
        bodyType: HeroBodyType,
        accentHex: String,
    ) {
        val state = _uiState.value
        val player = state.player ?: return
        val sanitizedHex = HeroCustomizationPalette.sanitizeAccentHex(accentHex)
        runGuarded {
            activeGameRepository.updateHeroCustomization(
                playerId = player.id,
                bodyType = bodyType,
                accentHex = sanitizedHex,
            )
            refreshSnapshot(preferredTribeId = state.activeTribe?.id)
            _uiState.update {
                it.copy(
                    statusMessage = "Updated hero look (${bodyType.displayName} • $sanitizedHex).",
                )
            }
        }
    }

    fun upgradePlayerHomestead() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val current = state.playerHomestead ?: PlayerHomestead(playerId = player.id, cabinTier = 1)
        val upgradeCosts = HomesteadCatalog.allUpgradeCosts(current.cabinTier)
        if (upgradeCosts == null) {
            _uiState.update {
                it.copy(errorMessage = "Your Homestead is already at maximum tier (${HomesteadCatalog.MAX_CABIN_TIER}).")
            }
            return
        }
        if (!state.personalInventory.canAffordItems(upgradeCosts)) {
            val needed = upgradeCosts.entries.joinToString(", ") { (itemId, qty) ->
                "$qty ${ItemDisplayResolver.resolve(itemId).displayName}"
            }
            _uiState.update {
                it.copy(errorMessage = "Need $needed in your personal pack to upgrade your cabin.")
            }
            return
        }

        val updatedInventory = state.personalInventory.withSpentItems(upgradeCosts)
        val nextTier = current.cabinTier + 1
        val nextTierInfo = HomesteadCatalog.tierInfo(nextTier)

        runGuarded {
            activeGameRepository.upsertPlayerHomestead(
                homestead = current.copy(cabinTier = nextTier),
                updatedPersonalInventory = updatedInventory,
                spentItemIds = upgradeCosts.keys,
            )
            runCatching {
                activeGameRepository.logTribeActivity(
                    tribeId = tribe.id,
                    actorPlayerId = player.id,
                    eventType = "homestead_upgraded",
                    summary = "${player.displayName} upgraded their Homestead to Tier $nextTier (${nextTierInfo.title})!",
                )
            }
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Upgraded Homestead to ${nextTierInfo.title} (Tier $nextTier)!")
            }
        }
    }

    fun upgradeHomesteadFurniture(furnitureType: HomesteadFurnitureType) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val current = state.playerHomestead ?: PlayerHomestead(playerId = player.id)
        val def = HomesteadCatalog.furnitureFor(furnitureType)
        val currentLevel = current.furnitureLevel(furnitureType)
        val pointCost = def.upgradePointCost(currentLevel)
        if (pointCost == null) {
            _uiState.update {
                it.copy(errorMessage = "${furnitureType.displayName} is already at maximum level (${def.maxLevel}).")
            }
            return
        }
        if (current.achievementPoints < pointCost) {
            _uiState.update {
                it.copy(
                    errorMessage = "Need $pointCost Achievement Point(s) to upgrade ${furnitureType.displayName} (have ${current.achievementPoints}).",
                )
            }
            return
        }

        runGuarded {
            val newLevel = activeGameRepository.upgradeHomesteadFurniture(
                playerId = player.id,
                furnitureType = furnitureType,
                pointCost = pointCost,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(
                    statusMessage = "Upgraded ${furnitureType.displayName} to Lv. $newLevel (${def.activePerkSummary(newLevel)})!",
                )
            }
        }
    }

    fun claimDailyChallenge(challengeId: String) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe
        val challenge = state.dailyChallenges.firstOrNull { it.id == challengeId } ?: return
        val def = DailyChallengeCatalog.byKey(challenge.challengeKey) ?: return
        if (!challenge.isCompleted) {
            _uiState.update {
                it.copy(errorMessage = "Complete '${def.title}' before claiming its reward.")
            }
            return
        }
        if (challenge.claimed) {
            _uiState.update {
                it.copy(errorMessage = "'${def.title}' reward has already been claimed.")
            }
            return
        }

        val updatedQty = state.personalInventory.quantityOf(def.rewardItemId) + def.rewardQuantity
        val rewardInfo = ItemDisplayResolver.resolve(def.rewardItemId)
        runGuarded {
            activeGameRepository.claimDailyChallengeReward(
                playerId = player.id,
                challengeId = challenge.id,
                rewardItemId = def.rewardItemId,
                updatedItemQuantity = updatedQty,
            )
            refreshSnapshot(preferredTribeId = tribe?.id)
            _uiState.update {
                it.copy(
                    statusMessage = "Claimed Daily Challenge '${def.title}': +${def.rewardQuantity}x ${rewardInfo.displayName}!",
                )
            }
        }
    }

    fun claimDailySupplyChest() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        if (state.dailyChestClaimedToday) {
            _uiState.update { it.copy(errorMessage = "Today's Daily Supply Chest has already been claimed!") }
            return
        }
        if (!state.isDailyChestReady) {
            _uiState.update {
                it.copy(errorMessage = "Complete all 3 Daily Challenges to unlock the Daily Supply Chest.")
            }
            return
        }
        val reward = DailyChallengeCatalog.supplyChestReward
        runGuarded {
            activeGameRepository.claimDailySupplyChest(
                playerId = player.id,
                tribeId = tribe.id,
                challengeDate = state.currentChallengeDate.ifBlank { DailyChallengeCatalog.todayDateString() },
                rewardItems = reward.items,
                currentPersonalInventory = state.personalInventory,
                scoutingPoints = reward.scoutingPoints,
                currentTribeInventory = state.tribeInventory,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            val lootStacks = reward.items.entries.map { (itemId, qty) ->
                val info = ItemDisplayResolver.resolve(itemId)
                LootStack(
                    itemKey = itemId,
                    displayName = info.displayName,
                    quantity = qty.toInt(),
                    spriteKey = info.sprite?.resourceKey ?: "item_sunberry",
                )
            }
            enqueueCelebration(
                MilestoneCelebrationEvent.DailySupplyChestOpened(
                    eventId = nextCelebrationId(),
                    rewards = lootStacks,
                    scoutingPoints = reward.scoutingPoints,
                )
            )
            _uiState.update {
                it.copy(statusMessage = "Opened Daily Supply Chest: ${reward.summary}!")
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun recordGameEvents(events: List<GameEvent>): String {
        if (events.isEmpty()) return ""
        events.forEach { gameEventBus.publish(it) }

        val state = _uiState.value
        val player = state.player ?: return ""
        val tribeId = state.activeTribe?.id
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val currentOnboarding = state.onboardingProgress ?: PlayerOnboardingProgress(playerId = player.id)
        val previousDailyById = state.dailyChallenges.associateBy { it.id }

        val result = ProgressionTracker.processEvents(
            playerId = player.id,
            tribeId = tribeId,
            currentOnboarding = currentOnboarding,
            currentDailyChallenges = state.dailyChallenges,
            currentUnlockedAchievements = state.unlockedAchievements,
            currentCounters = state.progressionCounters,
            events = events,
            nowEpochMillis = nowMillis,
        )

        if (result.onboardingChanged) {
            activeGameRepository.upsertOnboardingProgress(result.updatedOnboarding)
        }
        if (result.changedDailyChallenges.isNotEmpty()) {
            activeGameRepository.upsertDailyChallenges(result.changedDailyChallenges)
        }
        if (result.newlyUnlockedAchievements.isNotEmpty()) {
            activeGameRepository.recordUnlockedAchievements(
                playerId = player.id,
                achievements = result.newlyUnlockedAchievements,
                achievementPointsAwarded = result.achievementPointsEarned,
            )
        }
        if (result.grantedOnboardingRewards.isNotEmpty()) {
            val aggregatedItems = mutableMapOf<String, Long>()
            var totalScouting = 0L
            result.grantedOnboardingRewards.forEach { reward ->
                reward.items.forEach { (id, qty) ->
                    aggregatedItems[id] = (aggregatedItems[id] ?: 0L) + qty
                }
                totalScouting += reward.scoutingPoints
            }
            activeGameRepository.grantPersonalRewards(
                playerId = player.id,
                tribeId = tribeId,
                rewardItems = aggregatedItems,
                currentPersonalInventory = state.personalInventory,
                scoutingPoints = totalScouting,
                currentTribeInventory = state.tribeInventory,
            )
        }

        _uiState.update { current ->
            current.copy(progressionCounters = result.updatedCounters)
        }
        if (
            result.onboardingChanged ||
            result.changedDailyChallenges.isNotEmpty() ||
            result.newlyUnlockedAchievements.isNotEmpty() ||
            result.grantedOnboardingRewards.isNotEmpty()
        ) {
            refreshSnapshot(preferredTribeId = tribeId)
        }

        result.completedOnboardingSteps.forEach { step ->
            enqueueBanner(
                AchievementQuestBannerEvent(
                    bannerId = nextBannerId(),
                    kind = BannerNotificationKind.TRAILBLAZER,
                    title = "Trailblazer Step ${step.stepIndex}/10 Complete!",
                    subtitle = "${step.title} • ${step.reward.summary}",
                    sprite = step.sprite,
                    fallbackBadge = step.badgeIcon,
                )
            )
        }
        result.achievementUnlockNotices.forEach { notice ->
            enqueueBanner(
                AchievementQuestBannerEvent(
                    bannerId = nextBannerId(),
                    kind = BannerNotificationKind.ACHIEVEMENT,
                    title = "${notice.definition.title} (${notice.tier.displayName})",
                    subtitle = "+1 AP • ${notice.definition.description}",
                    sprite = notice.definition.sprite,
                    fallbackBadge = notice.definition.icon,
                )
            )
        }
        result.changedDailyChallenges.forEach { updatedChallenge ->
            val wasCompleted = previousDailyById[updatedChallenge.id]?.isCompleted == true
            if (updatedChallenge.isCompleted && !wasCompleted) {
                DailyChallengeCatalog.byKey(updatedChallenge.challengeKey)?.let { def ->
                    enqueueBanner(
                        AchievementQuestBannerEvent(
                            bannerId = nextBannerId(),
                            kind = BannerNotificationKind.DAILY_QUEST,
                            title = "Daily Challenge Complete!",
                            subtitle = "${def.title} • Ready to claim",
                            sprite = def.sprite,
                            fallbackBadge = def.badgeIcon,
                        )
                    )
                }
            }
        }

        val highlights = buildList {
            result.completedOnboardingSteps.forEach { step ->
                add("Trailblazer Step ${step.stepIndex}/10 complete (${step.reward.summary})")
            }
            result.achievementUnlockNotices.forEach { notice ->
                add("Achievement Unlocked: ${notice.definition.title} ${notice.tier.displayName} (+1 AP)")
            }
        }
        return if (highlights.isEmpty()) "" else " • ${highlights.joinToString(" • ")}"
    }

    @Suppress("UNUSED_PARAMETER")
    fun sendTribeGift(
        recipientPlayerId: String,
        itemKey: String,
        quantity: Long,
        message: String,
    ) {
        _uiState.update {
            it.copy(
                errorMessage = "Direct player-to-player item trading is disabled. Complete Shared Daily Tribe Quests together instead!",
            )
        }
    }

    fun claimTribeGift(giftId: String) {
        val state = _uiState.value
        val tribe = state.activeTribe ?: return
        runGuarded {
            val claimed = activeGameRepository.claimTribeGift(giftId)
            refreshSnapshot(preferredTribeId = tribe.id)
            val info = ItemDisplayResolver.resolve(claimed.itemKey)
            _uiState.update {
                it.copy(statusMessage = "Claimed ${claimed.quantity}x ${info.displayName} from your Tribe Mailbox!")
            }
        }
    }

    fun addSandboxFamilyNeighbor(name: String = "Willow") {
        val state = _uiState.value
        if (!state.isLocalSandboxMode) return
        val tribe = state.activeTribe ?: return
        runGuarded {
            val created = activeGameRepository.addSandboxTribeMember(tribe.id, name)
            refreshSnapshot(preferredTribeId = tribe.id)
            if (created != null) {
                _uiState.update {
                    it.copy(statusMessage = "Added sandbox family neighbor '${created.displayName}' to ${tribe.name}!")
                }
            }
        }
    }

    fun dismissMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private suspend fun loadCurrentAccountSnapshot(
        userId: String,
        fallbackDisplayName: String,
        preferredTribeId: String? = null,
    ) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        runCatching {
            activeGameRepository.loadSnapshot(
                userId = userId,
                fallbackDisplayName = fallbackDisplayName,
                preferredTribeId = preferredTribeId,
            )
        }.onSuccess { snapshot ->
            applySnapshot(snapshot)
        }.onFailure { throwable ->
            _uiState.update {
                it.copy(
                    isBusy = false,
                    stage = ScreenStage.AUTH,
                    errorMessage = formatUserFriendlyError(throwable, fallback = "Unable to load player profile."),
                )
            }
        }
    }

    private suspend fun refreshSnapshot(preferredTribeId: String? = _uiState.value.activeTribe?.id) {
        val session = activeAuthRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        val fallbackName = _uiState.value.player?.displayName ?: "Trailblazer"
        val snapshot = activeGameRepository.loadSnapshot(
            userId = session.userId,
            fallbackDisplayName = fallbackName,
            preferredTribeId = preferredTribeId,
        )
        applySnapshot(snapshot)
    }

    private fun applySnapshot(snapshot: KinhearthSnapshot) {
        val nextStage = if (snapshot.activeTribe == null) {
            ScreenStage.TRIBE_ONBOARDING
        } else {
            ScreenStage.MAIN_GAME
        }
        val currentCoord = if (_uiState.value.stage == ScreenStage.MAIN_GAME) {
            _uiState.value.activeAdventureCoord
        } else {
            snapshot.player.activeHexCoordinate
        }
        val validCoord = snapshot.exploredHexes
            .firstOrNull { it.coordinate == currentCoord && !it.isCitadel }
            ?.coordinate
            ?: snapshot.exploredHexes.firstOrNull { it.coordinate == snapshot.player.activeHexCoordinate && !it.isCitadel }?.coordinate
            ?: snapshot.exploredHexes.firstOrNull { !it.isCitadel }?.coordinate
            ?: HexCoordinate.STARTER_WOODS

        val seededCounters = ProgressionTracker.seedCountersFromSnapshot(
            memberships = snapshot.memberships,
            playerSkills = snapshot.playerSkills,
            tribePets = snapshot.tribePets,
            exploredHexes = snapshot.exploredHexes,
            fusionCodex = snapshot.fusionCodex,
            lifetimeClaimedCrafts = snapshot.lifetimeClaimedCraftsCount,
            lifetimeDefeatedBosses = snapshot.lifetimeDefeatedBossesCount,
            existingCounters = _uiState.value.progressionCounters.takeIf {
                _uiState.value.player?.id == snapshot.player.id
            },
        )

        val incomingSummary = snapshot.player.lastAdventureSummary
        val shouldAutoOpen = incomingSummary != null &&
            incomingSummary.summaryId !in acknowledgedSummaryIds &&
            incomingSummary.stepsWalked >= LOOT_SCROLL_MIN_STEPS.toInt()
        if (shouldAutoOpen) {
            acknowledgedSummaryIds.add(incomingSummary.summaryId)
        }

        _uiState.update { current ->
            val samePlayer = current.player?.id == snapshot.player.id
            val retainedSummary = when {
                incomingSummary != null -> incomingSummary
                samePlayer -> current.lastAdventureSummary
                else -> null
            }
            val nextModalVisible = when {
                shouldAutoOpen -> true
                samePlayer -> current.isAdventureSummaryModalVisible
                else -> false
            }
            current.copy(
                stage = nextStage,
                isBusy = false,
                player = snapshot.player,
                lastAdventureSummary = retainedSummary,
                isAdventureSummaryModalVisible = nextModalVisible,
                strideRemainderSteps = if (samePlayer) current.strideRemainderSteps else 0,
                playerSkills = snapshot.playerSkills,
                playerLoadout = snapshot.playerLoadout,
                tribes = snapshot.tribes,
                activeTribe = snapshot.activeTribe,
                activeMembership = snapshot.activeMembership,
                personalInventory = snapshot.personalInventory,
                tribeInventory = snapshot.tribeInventory,
                tribeBuildings = snapshot.tribeBuildings,
                tribePets = snapshot.tribePets,
                activeCraftingJobs = snapshot.activeCraftingJobs,
                exploredHexes = snapshot.exploredHexes,
                activeAdventureCoord = validCoord,
                activeExpeditions = snapshot.activeExpeditions,
                tribeActivityFeed = snapshot.tribeActivityFeed,
                activeWorldBoss = snapshot.activeWorldBoss,
                tribeMembers = snapshot.tribeMembers,
                playerHomestead = snapshot.playerHomestead,
                incomingGifts = snapshot.incomingGifts,
                sentGifts = snapshot.sentGifts,
                fusionCodex = snapshot.fusionCodex,
                onboardingProgress = snapshot.onboardingProgress,
                dailyChallenges = snapshot.dailyChallenges,
                dailyChestClaimedToday = snapshot.dailyChestClaimedToday,
                currentChallengeDate = snapshot.currentChallengeDate,
                unlockedAchievements = snapshot.unlockedAchievements,
                progressionCounters = seededCounters,
                sharedTribeQuests = snapshot.sharedTribeQuests,
            )
        }

        val activeTribeId = snapshot.activeTribe?.id
        if (activeTribeId != null) {
            ensureRealtimeSubscriptions(activeTribeId, snapshot.player.id)
            if (nextStage == ScreenStage.MAIN_GAME) {
                ensureAutoSyncLoop()
                if (!autoSyncRequestedThisSession) {
                    autoSyncRequestedThisSession = true
                    viewModelScope.launch {
                        syncAdventureProgress(source = AdventureSource.AUTO_SYNC, silentWhenEmpty = true)
                    }
                }
            }
        } else {
            stopRealtimeSubscriptions()
            stopAutoSyncLoop()
        }
        publishWearSnapshot()
    }

    @OptIn(ExperimentalTime::class)
    private fun publishWearSnapshot() {
        val state = _uiState.value
        val player = state.player ?: return
        val partner = state.activePartnerPet
        val hex = state.activeAdventureHex
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        val staminaSnapshot = StaminaCalculator.computeCurrentStamina(
            storedStamina = player.campfireStamina,
            staminaUpdatedAtEpochMillis = player.staminaUpdatedAtEpochMillis,
            nowEpochMillis = nowMillis,
            cozyBedLevel = state.cozyBedLevel,
            stepRemainder = player.staminaStepRemainder,
            bonusMaxStamina = state.bonusMaxStamina,
        )
        val stepGoal = state.dailyChallenges
            .firstOrNull { it.slot == DailyChallengeSlot.WALKING }
            ?.target
            ?.toInt()
            ?.takeIf { it > 0 }
            ?: WearStateSnapshot.DEFAULT_STEP_GOAL

        wearSyncBridge.pushStateSnapshot(
            WearStateSnapshot(
                todaySteps = state.todaySyncedSteps.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                stepGoal = stepGoal,
                activeHexName = hex?.displayTitle ?: "Whispering Woods",
                partnerPetName = partner?.name ?: "No Partner",
                partnerPetSpecies = partner?.speciesInfo?.displayName ?: "Sanctuary",
                partnerPetStage = partner?.stage?.displayName ?: "Sanctuary",
                currentStamina = staminaSnapshot.currentStamina,
                maxStamina = staminaSnapshot.maxStamina,
                bountiesReady = staminaSnapshot.bountiesReady,
                masteryStars = hex?.effectiveMasteryStars ?: 0,
                overdriveRemaining = player.overdriveStepsRemaining.coerceAtLeast(0),
                updatedAtEpochMillis = nowMillis,
            )
        )
    }

    private fun ensureRealtimeSubscriptions(tribeId: String, playerId: String) {
        if (observedTribeId == tribeId && realtimeActivityJob?.isActive == true) {
            return
        }
        stopRealtimeSubscriptions()
        observedTribeId = tribeId
        _uiState.update { it.copy(isRealtimeConnected = true) }

        realtimeActivityJob = viewModelScope.launch {
            activeGameRepository.observeTribeActivity(tribeId)
                .catch {
                    _uiState.update { state -> state.copy(isRealtimeConnected = false) }
                }
                .collect { newEvent ->
                    _uiState.update { current ->
                        if (current.tribeActivityFeed.any { it.id == newEvent.id }) {
                            current
                        } else {
                            current.copy(
                                tribeActivityFeed = (listOf(newEvent) + current.tribeActivityFeed).take(40),
                                isRealtimeConnected = true,
                            )
                        }
                    }
                }
        }

        realtimeHexJob = viewModelScope.launch {
            activeGameRepository.observeExploredHexes(tribeId)
                .catch { /* Keep snapshot hexes if stream closes */ }
                .collect { updatedHex ->
                    _uiState.update { current ->
                        val existingIdx = current.exploredHexes.indexOfFirst {
                            it.coordinate == updatedHex.coordinate
                        }
                        if (existingIdx >= 0) {
                            val updatedList = current.exploredHexes.toMutableList()
                            updatedList[existingIdx] = updatedHex
                            current.copy(exploredHexes = updatedList)
                        } else {
                            current.copy(
                                exploredHexes = current.exploredHexes + updatedHex,
                            )
                        }
                    }
                }
        }

        realtimeWorldBossJob = viewModelScope.launch {
            activeGameRepository.observeWorldBoss(tribeId)
                .catch { /* Keep snapshot boss if stream closes */ }
                .collect { updatedBoss ->
                    _uiState.update { current ->
                        current.copy(activeWorldBoss = updatedBoss)
                    }
                }
        }

        realtimeGiftJob = viewModelScope.launch {
            activeGameRepository.observeTribeGifts(tribeId, playerId)
                .catch { /* Keep snapshot mailbox if stream closes */ }
                .collect { newGift ->
                    _uiState.update { current ->
                        if (current.incomingGifts.any { it.id == newGift.id }) {
                            current
                        } else {
                            current.copy(
                                incomingGifts = listOf(newGift) + current.incomingGifts,
                            )
                        }
                    }
                }
        }

        realtimeTribeQuestJob = viewModelScope.launch {
            activeGameRepository.observeTribeDailyQuests(tribeId)
                .catch { /* Keep snapshot tribe quests if stream closes */ }
                .collect { updatedQuest ->
                    _uiState.update { current ->
                        val updatedList = current.sharedTribeQuests
                            .filterNot { it.id == updatedQuest.id || it.questKey == updatedQuest.questKey }
                            .plus(updatedQuest)
                            .sortedBy { it.questKey }
                        current.copy(sharedTribeQuests = updatedList)
                    }
                }
        }
    }

    private fun stopRealtimeSubscriptions() {
        realtimeActivityJob?.cancel()
        realtimeHexJob?.cancel()
        realtimeWorldBossJob?.cancel()
        realtimeGiftJob?.cancel()
        realtimeTribeQuestJob?.cancel()
        realtimeActivityJob = null
        realtimeHexJob = null
        realtimeWorldBossJob = null
        realtimeGiftJob = null
        realtimeTribeQuestJob = null
        observedTribeId = null
    }

    private fun runGuarded(block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            runCatching {
                block()
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = formatUserFriendlyError(throwable),
                    )
                }
            }.onSuccess {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    private fun formatUserFriendlyError(
        throwable: Throwable,
        fallback: String = "Something went wrong.",
    ): String {
        val raw = throwable.message ?: return fallback
        val sanitized = raw.substringBefore("\nURL:").trim()
        return when {
            sanitized.contains("invalid_credentials", ignoreCase = true) ->
                "Invalid email or password. If you haven't registered yet, switch to 'Create Account' first."
            sanitized.contains("email_not_confirmed", ignoreCase = true) ->
                "Please confirm your email address using the link sent to your inbox, then sign in."
            sanitized.contains("user_already_exists", ignoreCase = true) ||
                sanitized.contains("already registered", ignoreCase = true) ->
                "An account with this email already exists. Switch to 'Sign In'."
            sanitized.contains("over_email_send_rate_limit", ignoreCase = true) ->
                "Too many confirmation emails sent recently. Please wait a minute and try again."
            sanitized.contains("signup_disabled", ignoreCase = true) ->
                "Email sign-ups are currently disabled in your Supabase project Auth settings."
            else -> sanitized.ifBlank { fallback }
        }
    }

    companion object {
        const val EGG_ADOPTION_SUNBERRY_COST: Long = 5L
        const val AUTO_SYNC_INTERVAL_MILLIS: Long = 15_000L
        const val LOOT_SCROLL_MIN_STEPS: Long = 100L
    }
}
