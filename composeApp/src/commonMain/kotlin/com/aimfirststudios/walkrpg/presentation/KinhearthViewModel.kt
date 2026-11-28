package com.aimfirststudios.walkrpg.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimfirststudios.walkrpg.config.PlatformAppConfig
import com.aimfirststudios.walkrpg.data.local.InMemorySandboxBackend
import com.aimfirststudios.walkrpg.data.supabase.SupabaseAuthRepository
import com.aimfirststudios.walkrpg.data.supabase.SupabaseClientFactory
import com.aimfirststudios.walkrpg.data.supabase.SupabaseKinhearthRepository
import com.aimfirststudios.walkrpg.domain.engine.GearUpgradeCalculator
import com.aimfirststudios.walkrpg.domain.engine.PetProgression
import com.aimfirststudios.walkrpg.domain.engine.StepResolver
import com.aimfirststudios.walkrpg.domain.model.GearSlot
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.StarterZone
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KinhearthViewModel(
    private val appConfig: PlatformAppConfig,
    private val platformStepSource: StepSource,
    private val platformStepBridge: PlatformStepBridge? = platformStepSource as? PlatformStepBridge,
    private val mockStepSource: MockStepSource = MockStepSource(),
    private val stepResolver: StepResolver = StepResolver(),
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

    private var authObserverJob: Job? = null
    private var pendingDisplayName: String = ""

    init {
        observeDebugSteps()
        observeHealthSensor()
        if (appConfig.isConfigured) {
            bindAuthSessionObserver(supabaseAuthRepository, isSandbox = false)
        }
    }

    private fun observeDebugSteps() {
        viewModelScope.launch {
            mockStepSource.pendingSteps.collect { pending ->
                _uiState.update { it.copy(pendingDebugSteps = pending) }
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
                        _uiState.update {
                            it.copy(
                                stage = ScreenStage.AUTH,
                                isLocalSandboxMode = isSandbox,
                                isBusy = false,
                                player = null,
                                activeTribe = null,
                                tribes = emptyList(),
                                tribePets = emptyList(),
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
        runGuarded {
            activeAuthRepository.signOut()
            if (appConfig.isConfigured) {
                activeAuthRepository = supabaseAuthRepository
                activeGameRepository = supabaseKinhearthRepository
                bindAuthSessionObserver(supabaseAuthRepository, isSandbox = false)
            }
        }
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

    fun selectStarterZone(zone: StarterZone) {
        _uiState.update { it.copy(selectedZone = zone) }
    }

    fun selectActiveTribe(tribeId: String) {
        runGuarded {
            refreshSnapshot(preferredTribeId = tribeId)
        }
    }

    fun addDebugSteps() {
        mockStepSource.addDebugSteps(MockStepSource.DEFAULT_DEBUG_STEP_BATCH)
        _uiState.update {
            it.copy(
                statusMessage = "+500 debug steps queued! Tap 'Cash In Steps' to resolve your walk.",
                errorMessage = null,
            )
        }
    }

    fun cashInSteps() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val membership = state.activeMembership ?: return

        runGuarded {
            val pendingDebugBefore = mockStepSource.pendingSteps.value
            val stepDelta = compositeStepSource.getNewStepsSince(player.lastStepSyncEpochMillis)
            if (stepDelta <= 0L) {
                _uiState.update {
                    it.copy(
                        statusMessage = "No new steps since your last check-in. Take a walk or tap '+500 Debug Steps'!",
                    )
                }
                return@runGuarded
            }

            val resolution = stepResolver.resolve(
                stepDelta = stepDelta,
                zone = state.selectedZone,
                player = player,
                activePartnerPet = state.activePartnerPet,
            )

            try {
                activeGameRepository.persistStepResolution(
                    player = player,
                    tribeId = tribe.id,
                    currentMembershipSteps = membership.contributedScoutingSteps,
                    currentPersonalInventory = state.personalInventory,
                    currentTribeInventory = state.tribeInventory,
                    result = resolution,
                )
            } catch (e: Throwable) {
                if (pendingDebugBefore > 0L) {
                    mockStepSource.restoreSteps(pendingDebugBefore)
                }
                throw e
            }

            refreshSnapshot(preferredTribeId = tribe.id)

            val petHeadline = resolution.petUpdate?.let { petUpdate ->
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

            val reaction = if (resolution.petUpdate?.didHatch == true) {
                CompanionReaction.HATCHED
            } else {
                CompanionReaction.TAP_BOUNCE
            }

            _uiState.update { current ->
                current.copy(
                    lastWalkReport = WalkReport(
                        zoneName = state.selectedZone.displayName,
                        stepsWalked = resolution.stepsProcessed,
                        actionsResolved = resolution.actionsResolved,
                        xpGained = resolution.xpGained,
                        leveledUpTo = resolution.updatedPlayer.level.takeIf { resolution.leveledUp },
                        drops = resolution.resourceDrops,
                        petHeadline = petHeadline,
                    ),
                    companionReaction = reaction,
                    companionReactionCount = current.companionReactionCount + 1,
                    statusMessage = "Cashed in ${resolution.stepsProcessed} steps across ${state.selectedZone.displayName}!",
                )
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

    fun feedActivePartnerSunberry() {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return
        val partner = state.activePartnerPet
        if (partner == null) {
            _uiState.update { it.copy(errorMessage = "Equip a Tribe companion first before feeding treats.") }
            return
        }
        if (partner.isEgg) {
            _uiState.update {
                it.copy(
                    errorMessage = "Walk ${partner.hatchStepsRemaining} more steps to hatch this egg before feeding Sunberries!",
                )
            }
            return
        }
        val sunberries = state.personalInventory.quantityOf(ItemKey.SUNBERRY)
        if (sunberries < 1L) {
            _uiState.update {
                it.copy(errorMessage = "You need at least 1 Sunberry from Whispering Woods or Mossy Quarry.")
            }
            return
        }

        runGuarded {
            val feedResult = PetProgression.feedSunberry(partner)
            activeGameRepository.feedPetSunberry(
                playerId = player.id,
                updatedSunberryCount = sunberries - 1L,
                updatedPet = feedResult.updatedPet,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            val headline = if (feedResult.didEvolve) {
                "${feedResult.updatedPet.name} loved the Sunberry and evolved into ${feedResult.updatedPet.stage.displayName}!"
            } else {
                "Fed 1 Sunberry to ${feedResult.updatedPet.name} (+${feedResult.bondXpGained} Bond XP)!"
            }
            _uiState.update { current ->
                current.copy(
                    statusMessage = headline,
                    companionReaction = CompanionReaction.FED_SUNBERRY,
                    companionReactionCount = current.companionReactionCount + 1,
                )
            }
        }
    }

    fun equipPartnerPet(petId: String) {
        val tribe = _uiState.value.activeTribe ?: return
        runGuarded {
            activeGameRepository.equipPartnerPet(tribeId = tribe.id, petId = petId)
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update { current ->
                current.copy(
                    statusMessage = "Companion equipped as your active walking partner!",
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

    fun upgradeGear(slot: GearSlot) {
        val state = _uiState.value
        val player = state.player ?: return
        val tribe = state.activeTribe ?: return

        val upgrade = when (slot) {
            GearSlot.BOOTS -> GearUpgradeCalculator.bootsUpgradeCost(player.bootsTier)
            GearSlot.WEAPON -> GearUpgradeCalculator.weaponUpgradeCost(player.weaponTier)
        }

        if (!state.personalInventory.canAfford(upgrade.costs)) {
            _uiState.update {
                it.copy(
                    errorMessage = "Need ${upgrade.oakWoodCost} Oak Wood and ${upgrade.riverStoneCost} River Stone to forge Tier ${upgrade.toTier} ${slot.displayName}.",
                )
            }
            return
        }

        val updatedInventory = state.personalInventory
            .withDelta(ItemKey.OAK_WOOD, -upgrade.oakWoodCost)
            .withDelta(ItemKey.RIVER_STONE, -upgrade.riverStoneCost)

        val nextBoots = if (slot == GearSlot.BOOTS) upgrade.toTier else player.bootsTier
        val nextWeapon = if (slot == GearSlot.WEAPON) upgrade.toTier else player.weaponTier

        runGuarded {
            activeGameRepository.upgradePlayerGear(
                player = player,
                updatedPersonalInventory = updatedInventory,
                updatedBootsTier = nextBoots,
                updatedWeaponTier = nextWeapon,
            )
            refreshSnapshot(preferredTribeId = tribe.id)
            _uiState.update {
                it.copy(statusMessage = "Forged Tier ${upgrade.toTier} ${slot.displayName}!")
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
            _uiState.update {
                it.copy(statusMessage = "Donated $amount ${itemKey.displayName} to ${tribe.name}'s Storehouse!")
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
        _uiState.update { current ->
            current.copy(
                stage = nextStage,
                isBusy = false,
                player = snapshot.player,
                tribes = snapshot.tribes,
                activeTribe = snapshot.activeTribe,
                activeMembership = snapshot.activeMembership,
                personalInventory = snapshot.personalInventory,
                tribeInventory = snapshot.tribeInventory,
                tribePets = snapshot.tribePets,
            )
        }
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
}
