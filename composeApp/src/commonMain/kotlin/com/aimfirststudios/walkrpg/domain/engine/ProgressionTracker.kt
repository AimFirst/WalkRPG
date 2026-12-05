package com.aimfirststudios.walkrpg.domain.engine

import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.PlayerSkillsMap
import com.aimfirststudios.walkrpg.domain.model.ProgressionCounters
import com.aimfirststudios.walkrpg.domain.model.TribeFusionCodexEntry
import com.aimfirststudios.walkrpg.domain.model.TribeMembership
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.AchievementDefinition
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.AchievementTier
import com.kinhearth.domain.catalog.CraftingStation
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.DailyChallengeMetric
import com.kinhearth.domain.catalog.OnboardingCatalog
import com.kinhearth.domain.catalog.OnboardingObjectiveType
import com.kinhearth.domain.catalog.OnboardingReward
import com.kinhearth.domain.catalog.OnboardingStepDefinition
import kotlin.math.max

data class AchievementUnlockNotice(
    val definition: AchievementDefinition,
    val tier: AchievementTier,
)

data class ProgressionUpdateResult(
    val updatedOnboarding: PlayerOnboardingProgress,
    val onboardingChanged: Boolean,
    val completedOnboardingSteps: List<OnboardingStepDefinition>,
    val grantedOnboardingRewards: List<OnboardingReward>,
    val updatedDailyChallenges: List<PlayerDailyChallenge>,
    val changedDailyChallenges: List<PlayerDailyChallenge>,
    val updatedUnlockedAchievements: List<UnlockedAchievement>,
    val newlyUnlockedAchievements: List<UnlockedAchievement>,
    val achievementUnlockNotices: List<AchievementUnlockNotice>,
    val achievementPointsEarned: Int,
    val updatedCounters: ProgressionCounters,
)

object ProgressionTracker {

    fun processEvents(
        playerId: String,
        tribeId: String?,
        currentOnboarding: PlayerOnboardingProgress,
        currentDailyChallenges: List<PlayerDailyChallenge>,
        currentUnlockedAchievements: List<UnlockedAchievement>,
        currentCounters: ProgressionCounters,
        events: List<GameEvent>,
        nowEpochMillis: Long = 0L,
    ): ProgressionUpdateResult {
        var onboarding = currentOnboarding
        var onboardingChanged = false
        val completedSteps = mutableListOf<OnboardingStepDefinition>()
        val grantedRewards = mutableListOf<OnboardingReward>()

        var dailyChallenges = currentDailyChallenges
        val changedDailyById = linkedMapOf<String, PlayerDailyChallenge>()

        var unlocked = currentUnlockedAchievements
        val newlyUnlocked = mutableListOf<UnlockedAchievement>()
        val unlockNotices = mutableListOf<AchievementUnlockNotice>()
        var pointsEarned = 0
        var counters = currentCounters

        for (event in events) {
            val single = processEvent(
                playerId = playerId,
                tribeId = tribeId,
                currentOnboarding = onboarding,
                currentDailyChallenges = dailyChallenges,
                currentUnlockedAchievements = unlocked,
                currentCounters = counters,
                event = event,
                nowEpochMillis = nowEpochMillis,
            )
            onboarding = single.updatedOnboarding
            if (single.onboardingChanged) {
                onboardingChanged = true
            }
            completedSteps += single.completedOnboardingSteps
            grantedRewards += single.grantedOnboardingRewards

            dailyChallenges = single.updatedDailyChallenges
            single.changedDailyChallenges.forEach { changed ->
                changedDailyById[changed.id] = changed
            }

            unlocked = single.updatedUnlockedAchievements
            newlyUnlocked += single.newlyUnlockedAchievements
            unlockNotices += single.achievementUnlockNotices
            pointsEarned += single.achievementPointsEarned
            counters = single.updatedCounters
        }

        return ProgressionUpdateResult(
            updatedOnboarding = onboarding,
            onboardingChanged = onboardingChanged,
            completedOnboardingSteps = completedSteps,
            grantedOnboardingRewards = grantedRewards,
            updatedDailyChallenges = dailyChallenges,
            changedDailyChallenges = changedDailyById.values.toList(),
            updatedUnlockedAchievements = unlocked,
            newlyUnlockedAchievements = newlyUnlocked,
            achievementUnlockNotices = unlockNotices,
            achievementPointsEarned = pointsEarned,
            updatedCounters = counters,
        )
    }

    fun processEvent(
        playerId: String,
        tribeId: String?,
        currentOnboarding: PlayerOnboardingProgress,
        currentDailyChallenges: List<PlayerDailyChallenge>,
        currentUnlockedAchievements: List<UnlockedAchievement>,
        currentCounters: ProgressionCounters,
        event: GameEvent,
        nowEpochMillis: Long = 0L,
    ): ProgressionUpdateResult {
        val nextCounters = applyEventToCounters(currentCounters, event)

        // 1. Trailblazer's Path Onboarding
        var nextOnboarding = currentOnboarding
        var onboardingChanged = false
        val completedSteps = mutableListOf<OnboardingStepDefinition>()
        val grantedRewards = mutableListOf<OnboardingReward>()

        if (!currentOnboarding.completed) {
            val stepDef = OnboardingCatalog.stepAt(currentOnboarding.currentStepIndex)
            if (stepDef != null) {
                val delta = onboardingProgressDelta(stepDef.objectiveType, event)
                if (delta > 0L) {
                    val newProgress = (currentOnboarding.stepProgress + delta).coerceAtMost(stepDef.target)
                    if (newProgress >= stepDef.target) {
                        completedSteps += stepDef
                        grantedRewards += stepDef.reward
                        val isFinalStep = stepDef.stepIndex >= OnboardingCatalog.TOTAL_STEPS
                        nextOnboarding = currentOnboarding.copy(
                            currentStepIndex = if (isFinalStep) OnboardingCatalog.TOTAL_STEPS else stepDef.stepIndex + 1,
                            stepProgress = if (isFinalStep) stepDef.target else 0L,
                            completed = isFinalStep,
                            updatedAtEpochMillis = nowEpochMillis,
                        )
                        onboardingChanged = true
                    } else if (newProgress != currentOnboarding.stepProgress) {
                        nextOnboarding = currentOnboarding.copy(
                            stepProgress = newProgress,
                            updatedAtEpochMillis = nowEpochMillis,
                        )
                        onboardingChanged = true
                    }
                }
            }
        }

        // 2. Daily Challenges
        val changedDaily = mutableListOf<PlayerDailyChallenge>()
        val updatedDaily = currentDailyChallenges.map { challenge ->
            if (challenge.claimed || challenge.progress >= challenge.target) {
                challenge
            } else {
                val def = DailyChallengeCatalog.byKey(challenge.challengeKey)
                val delta = if (def != null) dailyProgressDelta(def.metric, event) else 0L
                if (delta > 0L) {
                    val nextProgress = (challenge.progress + delta).coerceAtMost(challenge.target)
                    if (nextProgress != challenge.progress) {
                        val updatedChallenge = challenge.copy(progress = nextProgress)
                        changedDaily += updatedChallenge
                        updatedChallenge
                    } else {
                        challenge
                    }
                } else {
                    challenge
                }
            }
        }

        // 3. Multi-Tier Personal & Tribe Achievements
        val existingKeys = currentUnlockedAchievements
            .map { "${it.scope.dbKey}:${it.ownerId}:${it.achievementKey}:${it.tier.tierNumber}" }
            .toMutableSet()
        val newlyUnlocked = mutableListOf<UnlockedAchievement>()
        val unlockNotices = mutableListOf<AchievementUnlockNotice>()

        for (def in AchievementCatalog.all) {
            val ownerId = when (def.scope) {
                AchievementScope.PLAYER -> playerId
                AchievementScope.TRIBE -> tribeId ?: continue
            }
            val currentMetric = nextCounters.metricValue(def.metric)
            for (tierSpec in def.tiers) {
                if (currentMetric < tierSpec.threshold) continue
                val compositeKey = "${def.scope.dbKey}:$ownerId:${def.key}:${tierSpec.tier.tierNumber}"
                if (compositeKey in existingKeys) continue

                existingKeys.add(compositeKey)
                newlyUnlocked += UnlockedAchievement(
                    id = "ach-$compositeKey",
                    scope = def.scope,
                    ownerId = ownerId,
                    achievementKey = def.key,
                    tier = tierSpec.tier,
                    unlockedAtEpochMillis = nowEpochMillis,
                )
                unlockNotices += AchievementUnlockNotice(definition = def, tier = tierSpec.tier)
            }
        }

        return ProgressionUpdateResult(
            updatedOnboarding = nextOnboarding,
            onboardingChanged = onboardingChanged,
            completedOnboardingSteps = completedSteps,
            grantedOnboardingRewards = grantedRewards,
            updatedDailyChallenges = updatedDaily,
            changedDailyChallenges = changedDaily,
            updatedUnlockedAchievements = currentUnlockedAchievements + newlyUnlocked,
            newlyUnlockedAchievements = newlyUnlocked,
            achievementUnlockNotices = unlockNotices,
            achievementPointsEarned = newlyUnlocked.size,
            updatedCounters = nextCounters,
        )
    }

    fun seedCountersFromSnapshot(
        memberships: List<TribeMembership>,
        playerSkills: PlayerSkillsMap,
        tribePets: List<TribePetWithCustody>,
        exploredHexes: List<ExploredHex>,
        fusionCodex: List<TribeFusionCodexEntry>,
        lifetimeClaimedCrafts: Long,
        lifetimeDefeatedBosses: Long,
        existingCounters: ProgressionCounters? = null,
    ): ProgressionCounters {
        val totalMembershipSteps = memberships.sumOf { it.contributedScoutingSteps.coerceAtLeast(0L) }
        val hatchedPetsInTribe = tribePets.count { it.pet.stage != PetStage.EGG }.toLong()
        val nonStarterHexes = exploredHexes.count { !it.isCitadel }.toLong()
        val codexCount = fusionCodex.size.toLong()
        val estimatedCombatMonsters = (playerSkills.xpOf(com.kinhearth.domain.catalog.SkillType.SLAYING) / 18L)

        return ProgressionCounters(
            totalStepsWalked = max(totalMembershipSteps, existingCounters?.totalStepsWalked ?: 0L),
            eggsHatched = max(hatchedPetsInTribe, existingCounters?.eggsHatched ?: 0L),
            itemsCrafted = max(lifetimeClaimedCrafts, existingCounters?.itemsCrafted ?: 0L),
            monstersDefeated = max(estimatedCombatMonsters, existingCounters?.monstersDefeated ?: 0L),
            hexesUnlocked = max(nonStarterHexes, existingCounters?.hexesUnlocked ?: 0L),
            worldBossesDefeated = max(lifetimeDefeatedBosses, existingCounters?.worldBossesDefeated ?: 0L),
            fusionSpeciesDiscovered = max(codexCount, existingCounters?.fusionSpeciesDiscovered ?: 0L),
        )
    }

    private fun applyEventToCounters(
        counters: ProgressionCounters,
        event: GameEvent,
    ): ProgressionCounters = when (event) {
        is GameEvent.StepsResolved -> counters.copy(
            totalStepsWalked = counters.totalStepsWalked + event.stepsWalked.coerceAtLeast(0L),
            monstersDefeated = counters.monstersDefeated + event.monstersDefeated.coerceAtLeast(0),
        )

        is GameEvent.EggHatched -> counters.copy(
            eggsHatched = counters.eggsHatched + 1L,
        )

        is GameEvent.ItemCrafted -> counters.copy(
            itemsCrafted = counters.itemsCrafted + 1L,
        )

        is GameEvent.HexUnlocked -> counters.copy(
            hexesUnlocked = counters.hexesUnlocked + 1L,
        )

        is GameEvent.WorldBossDamaged -> if (event.bossDefeatedNow) {
            counters.copy(worldBossesDefeated = counters.worldBossesDefeated + 1L)
        } else {
            counters
        }

        is GameEvent.PetsFused -> if (event.isNewCodexDiscovery) {
            counters.copy(fusionSpeciesDiscovered = counters.fusionSpeciesDiscovered + 1L)
        } else {
            counters
        }

        is GameEvent.ArenaSkirmishCompleted -> if (event.victory) {
            counters.copy(monstersDefeated = counters.monstersDefeated + 1L)
        } else {
            counters
        }

        is GameEvent.PartnerPetEquipped,
        is GameEvent.ResourceDonated,
        is GameEvent.ExpeditionDispatched,
        is GameEvent.PetTreatFed -> counters
    }

    private fun onboardingProgressDelta(
        objectiveType: OnboardingObjectiveType,
        event: GameEvent,
    ): Long = when (objectiveType) {
        OnboardingObjectiveType.WALK_STEPS_IN_WOODS ->
            if (event is GameEvent.StepsResolved && event.biome == HexBiome.WHISPERING_WOODS) {
                event.stepsWalked.coerceAtLeast(0L)
            } else {
                0L
            }

        OnboardingObjectiveType.EQUIP_PARTNER_PET ->
            if (event is GameEvent.PartnerPetEquipped) 1L else 0L

        OnboardingObjectiveType.HATCH_EGG ->
            if (event is GameEvent.EggHatched) 1L else 0L

        OnboardingObjectiveType.CRAFT_GEAR ->
            if (event is GameEvent.ItemCrafted && event.station == CraftingStation.BLACKSMITH) 1L else 0L

        OnboardingObjectiveType.DONATE_TO_STOREHOUSE ->
            if (event is GameEvent.ResourceDonated && event.amount > 0L) 1L else 0L

        OnboardingObjectiveType.DISPEL_MIST_HEX ->
            if (event is GameEvent.HexUnlocked) 1L else 0L

        OnboardingObjectiveType.DISPATCH_EXPEDITION ->
            if (event is GameEvent.ExpeditionDispatched) 1L else 0L

        OnboardingObjectiveType.FEED_FAVORITE_TREAT ->
            if (event is GameEvent.PetTreatFed && event.isFavoriteTreat) 1L else 0L

        OnboardingObjectiveType.DEAL_WORLD_BOSS_DAMAGE ->
            if (event is GameEvent.WorldBossDamaged) event.damage.coerceAtLeast(0L) else 0L

        OnboardingObjectiveType.FUSE_ADULT_PETS ->
            if (event is GameEvent.PetsFused) 1L else 0L
    }

    private fun dailyProgressDelta(
        metric: DailyChallengeMetric,
        event: GameEvent,
    ): Long = when (metric) {
        DailyChallengeMetric.STEPS_WALKED ->
            if (event is GameEvent.StepsResolved) event.stepsWalked.coerceAtLeast(0L) else 0L

        DailyChallengeMetric.MONSTERS_DEFEATED -> when (event) {
            is GameEvent.ArenaSkirmishCompleted -> if (event.victory) 1L else 0L
            is GameEvent.StepsResolved -> event.monstersDefeated.coerceAtLeast(0).toLong()
            else -> 0L
        }

        DailyChallengeMetric.ITEMS_CRAFTED ->
            if (event is GameEvent.ItemCrafted) 1L else 0L

        DailyChallengeMetric.TREATS_FED ->
            if (event is GameEvent.PetTreatFed) 1L else 0L

        DailyChallengeMetric.MATERIALS_DONATED ->
            if (event is GameEvent.ResourceDonated) event.amount.coerceAtLeast(0L) else 0L

        DailyChallengeMetric.WORLD_BOSS_DAMAGE ->
            if (event is GameEvent.WorldBossDamaged) event.damage.coerceAtLeast(0L) else 0L
    }
}
