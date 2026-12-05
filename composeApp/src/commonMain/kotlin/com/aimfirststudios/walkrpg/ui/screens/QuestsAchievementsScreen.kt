package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.ProgressionCounters
import com.aimfirststudios.walkrpg.domain.model.UnlockedAchievement
import com.aimfirststudios.walkrpg.ui.animation.AnimatedCounterText
import com.aimfirststudios.walkrpg.ui.animation.TactileActionButton
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.AchievementCatalog
import com.kinhearth.domain.catalog.AchievementDefinition
import com.kinhearth.domain.catalog.AchievementScope
import com.kinhearth.domain.catalog.AchievementStatBonuses
import com.kinhearth.domain.catalog.AchievementTier
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.OnboardingCatalog
import com.kinhearth.domain.catalog.OnboardingTargetTab
import com.kinhearth.ui.sprites.SpriteStripAnimator

private enum class QuestsTab(val label: String) {
    DAILY("Daily"),
    TRAILBLAZER("Trailblazer"),
    ACHIEVEMENTS("Achievements"),
}

@Composable
fun QuestsAchievementsScreen(
    playerId: String,
    tribeId: String?,
    onboardingProgress: PlayerOnboardingProgress?,
    dailyChallenges: List<PlayerDailyChallenge>,
    dailyChestClaimedToday: Boolean,
    sharedTribeQuests: List<com.aimfirststudios.walkrpg.domain.model.TribeDailyQuest> = emptyList(),
    unlockedAchievements: List<UnlockedAchievement>,
    achievementBonuses: AchievementStatBonuses,
    achievementPoints: Int,
    progressionCounters: ProgressionCounters,
    isBusy: Boolean,
    onClaimDailyChallenge: (String) -> Unit,
    onClaimDailySupplyChest: () -> Unit,
    onClaimSharedTribeQuest: (String) -> Unit = {},
    onNavigateToOnboardingTarget: (OnboardingTargetTab) -> Unit,
    onOpenHomestead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(QuestsTab.DAILY) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            QuestsTab.entries.forEachIndexed { index, tab ->
                SegmentedButton(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = QuestsTab.entries.size,
                    ),
                ) {
                    Text(tab.label)
                }
            }
        }

        when (selectedTab) {
            QuestsTab.DAILY -> {
                DailyChallengesTabContent(
                    playerId = playerId,
                    dailyChallenges = dailyChallenges,
                    dailyChestClaimedToday = dailyChestClaimedToday,
                    sharedTribeQuests = sharedTribeQuests,
                    isBusy = isBusy,
                    onClaimDailyChallenge = onClaimDailyChallenge,
                    onClaimDailySupplyChest = onClaimDailySupplyChest,
                    onClaimSharedTribeQuest = onClaimSharedTribeQuest,
                )
            }

            QuestsTab.TRAILBLAZER -> {
                TrailblazerPathTabContent(
                    onboardingProgress = onboardingProgress,
                    onNavigateToTarget = onNavigateToOnboardingTarget,
                )
            }

            QuestsTab.ACHIEVEMENTS -> {
                AchievementsTabContent(
                    playerId = playerId,
                    tribeId = tribeId,
                    unlockedAchievements = unlockedAchievements,
                    achievementBonuses = achievementBonuses,
                    achievementPoints = achievementPoints,
                    progressionCounters = progressionCounters,
                    onOpenHomestead = onOpenHomestead,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DailyChallengesTabContent(
    playerId: String,
    dailyChallenges: List<PlayerDailyChallenge>,
    dailyChestClaimedToday: Boolean,
    sharedTribeQuests: List<com.aimfirststudios.walkrpg.domain.model.TribeDailyQuest> = emptyList(),
    isBusy: Boolean,
    onClaimDailyChallenge: (String) -> Unit,
    onClaimDailySupplyChest: () -> Unit,
    onClaimSharedTribeQuest: (String) -> Unit = {},
) {
    val completedCount = dailyChallenges.count { it.isCompleted }
    val chestReady = !dailyChestClaimedToday && dailyChallenges.size == 3 && completedCount == 3
    val chestReward = DailyChallengeCatalog.supplyChestReward

    if (sharedTribeQuests.isNotEmpty()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = if (sharedTribeQuests.any { it.canClaim(playerId) }) BorderStroke(1.5.dp, KinhearthPalette.MossGreen) else null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Shared Daily Tribe Quests (Co-op)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.MossGreen,
                )
                Text(
                    text = "Every Tribe member's steps and bounty wins advance these goals together to unlock Starlight Shards and Pet Treats for everyone.",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.MutedSage,
                )

                sharedTribeQuests.forEach { quest ->
                    val def = com.kinhearth.domain.catalog.SharedTribeQuestCatalog.byKey(quest.questKey)
                    val title = def?.title ?: quest.questKey
                    val desc = def?.description ?: ""
                    val rewardSummary = def?.rewardSummary ?: ""
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (def != null) {
                                    SpriteStripAnimator(
                                        spec = def.sprite,
                                        fallbackTint = KinhearthPalette.MossGreen,
                                        fallbackBadgeText = "TRIBE",
                                        contentDescription = title,
                                        modifier = Modifier.size(40.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = KinhearthPalette.Parchment,
                                    )
                                    if (desc.isNotEmpty()) {
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinhearthPalette.MutedSage,
                                        )
                                    }
                                    if (rewardSummary.isNotEmpty()) {
                                        Text(
                                            text = "Reward each member: $rewardSummary",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinhearthPalette.HearthAmber,
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { quest.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                color = if (quest.isCompleted) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                                trackColor = KinhearthPalette.CardPine,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${quest.progress} / ${quest.target}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = KinhearthPalette.Parchment,
                                )
                                TactileActionButton(
                                    onClick = { onClaimSharedTribeQuest(quest.id) },
                                    enabled = !isBusy && quest.canClaim(playerId),
                                ) {
                                    Text(
                                        when {
                                            quest.hasClaimed(playerId) -> "Claimed ✓"
                                            quest.canClaim(playerId) -> "Claim Reward"
                                            else -> "In Progress"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (chestReady) BorderStroke(1.5.dp, KinhearthPalette.HearthAmber) else null,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val chestGlowScale = if (chestReady) {
                val transition = rememberInfiniteTransition(label = "supplyChestReady")
                val pulse by transition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.07f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "chestScale",
                )
                pulse
            } else {
                1.0f
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    border = if (chestReady) BorderStroke(1.5.dp, KinhearthPalette.HearthAmber) else null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(52.dp)
                        .graphicsLayer {
                            scaleX = chestGlowScale
                            scaleY = chestGlowScale
                        },
                ) {
                    SpriteStripAnimator(
                        spec = DailyChallengeCatalog.supplyChestSprite,
                        fallbackTint = KinhearthPalette.HearthAmber,
                        fallbackBadgeText = "$completedCount/3",
                        contentDescription = "Daily Supply Chest",
                        modifier = Modifier
                            .size(52.dp)
                            .padding(6.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Supply Chest ($completedCount/3)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Reward: ${chestReward.summary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.Parchment,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (completedCount.toFloat() / 3f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = KinhearthPalette.HearthAmber,
                trackColor = KinhearthPalette.CardElevated,
            )

            TactileActionButton(
                onClick = onClaimDailySupplyChest,
                enabled = !isBusy && chestReady,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinhearthPalette.HearthAmber,
                    contentColor = KinhearthPalette.DeepForestBg,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    when {
                        dailyChestClaimedToday -> "Supply Chest Claimed Today ✓"
                        chestReady -> "Open Daily Supply Chest!"
                        else -> "Complete ${3 - completedCount} More Challenge(s) to Unlock"
                    }
                )
            }
        }
    }

    if (dailyChallenges.isEmpty()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(
                text = "Today's challenges are preparing. Check back after syncing!",
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MutedSage,
                modifier = Modifier.padding(16.dp),
            )
        }
        return
    }

    dailyChallenges.sortedBy { it.slot.slotNumber }.forEach { challenge ->
        val def = DailyChallengeCatalog.byKey(challenge.challengeKey) ?: return@forEach
        val rewardDisplay = ItemDisplayResolver.resolve(def.rewardItemId).displayName
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = if (challenge.isCompleted && !challenge.claimed) {
                BorderStroke(1.5.dp, KinhearthPalette.MossGreen)
            } else {
                null
            },
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp),
                    ) {
                        SpriteStripAnimator(
                            entity = def,
                            fallbackTint = if (challenge.isCompleted) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                            fallbackBadgeText = def.badgeIcon,
                            contentDescription = def.title,
                            modifier = Modifier
                                .size(42.dp)
                                .padding(4.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${def.slot.label.uppercase()} • ${def.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.Parchment,
                        )
                        Text(
                            text = def.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        Text(
                            text = "Reward: +${def.rewardQuantity}x $rewardDisplay",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { challenge.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = if (challenge.isCompleted) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                    trackColor = KinhearthPalette.CardElevated,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${challenge.progress.coerceAtMost(challenge.target)} / ${challenge.target}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                    when {
                        challenge.claimed -> {
                            Text(
                                text = "Claimed ✓",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.MossGreen,
                            )
                        }

                        challenge.isCompleted -> {
                            TactileActionButton(
                                onClick = { onClaimDailyChallenge(challenge.id) },
                                enabled = !isBusy,
                            ) {
                                Text("Claim Reward")
                            }
                        }

                        else -> {
                            Text(
                                text = "In Progress",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.MutedSage,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrailblazerPathTabContent(
    onboardingProgress: PlayerOnboardingProgress?,
    onNavigateToTarget: (OnboardingTargetTab) -> Unit,
) {
    val currentStepIndex = onboardingProgress?.currentStepIndex ?: 1
    val isCompleted = onboardingProgress?.completed == true
    val completedStepsCount = if (isCompleted) OnboardingCatalog.TOTAL_STEPS else (currentStepIndex - 1).coerceAtLeast(0)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Trailblazer's Path ($completedStepsCount/${OnboardingCatalog.TOTAL_STEPS})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.HearthAmber,
            )
            Text(
                text = if (isCompleted) {
                    "You've mastered every pillar of Kinhearth! Keep chasing Daily Challenges and Achievements."
                } else {
                    "Follow this guided 10-step expedition to unlock starter gear, treats, and Scouting Points."
                },
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MutedSage,
            )
            LinearProgressIndicator(
                progress = { completedStepsCount.toFloat() / OnboardingCatalog.TOTAL_STEPS.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = KinhearthPalette.MossGreen,
                trackColor = KinhearthPalette.CardElevated,
            )
        }
    }

    OnboardingCatalog.steps.forEach { step ->
        val stepDone = isCompleted || step.stepIndex < currentStepIndex
        val stepActive = !isCompleted && step.stepIndex == currentStepIndex
        val progress = when {
            stepDone -> step.target
            stepActive -> (onboardingProgress?.stepProgress ?: 0L).coerceAtMost(step.target)
            else -> 0L
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (stepActive) KinhearthPalette.CardPine else MaterialTheme.colorScheme.surface,
            ),
            border = if (stepActive) BorderStroke(1.5.dp, KinhearthPalette.HearthAmber) else null,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp),
                    ) {
                        SpriteStripAnimator(
                            entity = step,
                            fallbackTint = when {
                                stepDone -> KinhearthPalette.MossGreen
                                stepActive -> KinhearthPalette.HearthAmber
                                else -> KinhearthPalette.MutedSage
                            },
                            fallbackBadgeText = step.badgeIcon,
                            contentDescription = step.title,
                            modifier = Modifier
                                .size(40.dp)
                                .padding(4.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Step ${step.stepIndex}: ${step.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                stepDone -> KinhearthPalette.MossGreen
                                stepActive -> KinhearthPalette.HearthAmber
                                else -> KinhearthPalette.MutedSage
                            },
                        )
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (stepActive || stepDone) KinhearthPalette.Parchment else KinhearthPalette.MutedSage,
                        )
                        Text(
                            text = "Reward: ${step.reward.summary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }
                    if (stepDone) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.MossGreen,
                        )
                    }
                }

                if (stepActive) {
                    LinearProgressIndicator(
                        progress = { (progress.toFloat() / step.target.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = KinhearthPalette.HearthAmber,
                        trackColor = KinhearthPalette.CardElevated,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$progress / ${step.target}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        TactileActionButton(onClick = { onNavigateToTarget(step.targetTab) }) {
                            Text(step.actionLabel)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AchievementsTabContent(
    playerId: String,
    tribeId: String?,
    unlockedAchievements: List<UnlockedAchievement>,
    achievementBonuses: AchievementStatBonuses,
    achievementPoints: Int,
    progressionCounters: ProgressionCounters,
    onOpenHomestead: () -> Unit,
) {
    val activeBadges = achievementBonuses.activeSummaryBadges()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Permanent Stat Bonuses",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Each achievement tier grants +1 Achievement Point for Homestead upgrades.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = KinhearthPalette.HearthAmberDark,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    AnimatedCounterText(
                        targetValue = achievementPoints,
                        prefix = "⭐ ",
                        suffix = " AP",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.HearthAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (activeBadges.isEmpty()) {
                Text(
                    text = "Unlock your first Bronze tier below to activate permanent passive bonuses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    activeBadges.forEach { badge ->
                        Surface(
                            color = KinhearthPalette.MossGreenDark,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, KinhearthPalette.MossGreen.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = KinhearthPalette.MossGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenHomestead,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Spend Achievement Points in Homestead →")
            }
        }
    }

    Text(
        text = "Personal Achievements",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = KinhearthPalette.HearthAmber,
    )

    AchievementCatalog.personalAchievements.forEach { def ->
        AchievementProgressCard(
            definition = def,
            ownerId = playerId,
            unlockedAchievements = unlockedAchievements,
            currentCounter = progressionCounters.metricValue(def.metric),
        )
    }

    Text(
        text = "Tribe Achievements",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = KinhearthPalette.MossGreen,
    )

    AchievementCatalog.tribeAchievements.forEach { def ->
        AchievementProgressCard(
            definition = def,
            ownerId = tribeId ?: "",
            unlockedAchievements = unlockedAchievements,
            currentCounter = progressionCounters.metricValue(def.metric),
        )
    }
}

@Composable
private fun AchievementProgressCard(
    definition: AchievementDefinition,
    ownerId: String,
    unlockedAchievements: List<UnlockedAchievement>,
    currentCounter: Long,
) {
    val unlockedTiers = unlockedAchievements
        .filter {
            it.scope == definition.scope &&
                it.achievementKey == definition.key &&
                (ownerId.isBlank() || it.ownerId == ownerId)
        }
        .map { it.tier }
        .toSet()
    val nextTier = definition.tiers.firstOrNull { it.tier !in unlockedTiers }
    val targetThreshold = nextTier?.threshold ?: definition.tiers.last().threshold
    val fraction = (currentCounter.toFloat() / targetThreshold.toFloat()).coerceIn(0f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    SpriteStripAnimator(
                        entity = definition,
                        fallbackTint = if (unlockedTiers.isNotEmpty()) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
                        fallbackBadgeText = definition.icon,
                        contentDescription = definition.title,
                        modifier = Modifier
                            .size(44.dp)
                            .padding(5.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = definition.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                    )
                    Text(
                        text = definition.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                    Text(
                        text = "Bonus per Tier: ${definition.tiers.first().bonusLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                definition.tiers.forEach { tierSpec ->
                    val earned = tierSpec.tier in unlockedTiers
                    val tierColor = when (tierSpec.tier) {
                        AchievementTier.BRONZE -> Color(0xFFCD7F32)
                        AchievementTier.SILVER -> Color(0xFFC0C9D4)
                        AchievementTier.GOLD -> KinhearthPalette.HearthAmber
                        AchievementTier.MYTHIC -> Color(0xFFD0A9F5)
                    }
                    Surface(
                        color = if (earned) tierColor.copy(alpha = 0.22f) else KinhearthPalette.CardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (earned) tierColor else KinhearthPalette.MutedSage.copy(alpha = 0.25f),
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = tierSpec.tier.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (earned) tierColor else KinhearthPalette.MutedSage,
                            )
                            Text(
                                text = "${tierSpec.threshold}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (earned) KinhearthPalette.Parchment else KinhearthPalette.MutedSage,
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = if (definition.scope == AchievementScope.PLAYER) KinhearthPalette.HearthAmber else KinhearthPalette.MossGreen,
                trackColor = KinhearthPalette.CardElevated,
            )

            Text(
                text = if (nextTier != null) {
                    "Progress: $currentCounter / ${nextTier.threshold} for ${nextTier.tier.displayName}"
                } else {
                    "All 4 tiers mastered! ($currentCounter total)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.MutedSage,
            )
        }
    }
}
