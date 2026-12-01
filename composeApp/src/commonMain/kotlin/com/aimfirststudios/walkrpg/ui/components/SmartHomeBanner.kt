package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.CraftingJob
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.domain.model.PetStage
import com.aimfirststudios.walkrpg.domain.model.PlayerDailyChallenge
import com.aimfirststudios.walkrpg.domain.model.PlayerOnboardingProgress
import com.aimfirststudios.walkrpg.domain.model.TribePetWithCustody
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.DailyChallengeCatalog
import com.kinhearth.domain.catalog.OnboardingCatalog
import com.kinhearth.domain.catalog.OnboardingTargetTab
import com.kinhearth.domain.catalog.RecipeCatalog
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

enum class SmartBannerActionTarget {
    QUESTS_DAILY,
    QUESTS_TRAILBLAZER,
    HERO_FORGE,
    SANCTUARY,
    MAP,
    VILLAGE,
    CAMP_SYNC,
}

data class SmartBannerCardModel(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val target: SmartBannerActionTarget,
    val spriteSpec: SpriteSpec,
    val badgeText: String,
    val accentColor: Color,
    val progressCurrent: Long? = null,
    val progressTarget: Long? = null,
) {
    val progressFraction: Float?
        get() = if (progressCurrent != null && progressTarget != null && progressTarget > 0L) {
            (progressCurrent.toFloat() / progressTarget.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

object SmartHomeBannerResolver {
    const val EGG_NEAR_HATCH_THRESHOLD_STEPS: Int = 250

    fun resolve(
        onboardingProgress: PlayerOnboardingProgress?,
        dailyChallenges: List<PlayerDailyChallenge>,
        dailyChestClaimedToday: Boolean,
        activeCraftingJobs: List<CraftingJob>,
        tribePets: List<TribePetWithCustody>,
        activeExpeditions: List<PetExpedition>,
        nowEpochMillis: Long,
    ): SmartBannerCardModel? {
        val isChestReady = !dailyChestClaimedToday &&
            dailyChallenges.size == 3 &&
            dailyChallenges.all { it.isCompleted }
        if (isChestReady) {
            return SmartBannerCardModel(
                eyebrow = "DAILY SUPPLY CHEST READY",
                title = "3/3 Daily Challenges Complete!",
                subtitle = "Open your chest for ${DailyChallengeCatalog.supplyChestReward.summary}.",
                actionLabel = "Open Chest",
                target = SmartBannerActionTarget.QUESTS_DAILY,
                spriteSpec = DailyChallengeCatalog.supplyChestSprite,
                badgeText = "3/3",
                accentColor = KinhearthPalette.HearthAmber,
                progressCurrent = 3L,
                progressTarget = 3L,
            )
        }

        val readyDaily = dailyChallenges.firstOrNull { it.isCompleted && !it.claimed }
        if (readyDaily != null) {
            val def = DailyChallengeCatalog.byKey(readyDaily.challengeKey)
            if (def != null) {
                return SmartBannerCardModel(
                    eyebrow = "DAILY CHALLENGE COMPLETE",
                    title = def.title,
                    subtitle = "Ready to claim +${def.rewardQuantity} reward in Quests.",
                    actionLabel = "Claim",
                    target = SmartBannerActionTarget.QUESTS_DAILY,
                    spriteSpec = def.sprite,
                    badgeText = def.badgeIcon,
                    accentColor = KinhearthPalette.MossGreen,
                    progressCurrent = readyDaily.target,
                    progressTarget = readyDaily.target,
                )
            }
        }

        val readyCraft = activeCraftingJobs.firstOrNull { it.isReadyAt(nowEpochMillis) }
        if (readyCraft != null) {
            val recipe = RecipeCatalog.byId(readyCraft.recipeKey)
            if (recipe != null) {
                return SmartBannerCardModel(
                    eyebrow = "CRAFT READY TO CLAIM",
                    title = "${recipe.outputQuantity}x ${recipe.displayName}",
                    subtitle = "Finished at the ${recipe.station.displayName}. Claim it to earn +${recipe.craftingXpReward} Crafting XP!",
                    actionLabel = "Go to Forge",
                    target = SmartBannerActionTarget.HERO_FORGE,
                    spriteSpec = ItemDisplayResolver.resolve(recipe.outputItemId).sprite
                        ?: SpriteSpec("item_${recipe.outputItemId}", 2, 24, 24, 2),
                    badgeText = "⚒️",
                    accentColor = KinhearthPalette.HearthAmber,
                    progressCurrent = 1L,
                    progressTarget = 1L,
                )
            }
        }

        val readyExpedition = activeExpeditions.firstOrNull { it.isReadyAt(nowEpochMillis) }
        if (readyExpedition != null) {
            val petEntry = tribePets.firstOrNull { it.pet.id == readyExpedition.petId }
            val petName = petEntry?.pet?.name ?: "Companion"
            return SmartBannerCardModel(
                eyebrow = "EXPEDITION RETURNED",
                title = "$petName is back at the Sanctuary!",
                subtitle = "Claim expedition loot and Bond XP.",
                actionLabel = "Claim Loot",
                target = SmartBannerActionTarget.SANCTUARY,
                spriteSpec = petEntry?.pet?.sprite ?: DailyChallengeCatalog.supplyChestSprite,
                badgeText = "🧭",
                accentColor = KinhearthPalette.MossGreen,
                progressCurrent = 1L,
                progressTarget = 1L,
            )
        }

        val nearHatchPet = tribePets
            .map { it.pet }
            .firstOrNull { it.stage == PetStage.EGG && it.hatchStepsRemaining <= EGG_NEAR_HATCH_THRESHOLD_STEPS }
        if (nearHatchPet != null) {
            return SmartBannerCardModel(
                eyebrow = "EGG ALMOST READY TO HATCH",
                title = "${nearHatchPet.name} (${nearHatchPet.hatchStepsRemaining} steps left)",
                subtitle = "Sync a few more steps or equip this egg to hatch a new companion!",
                actionLabel = "View Pets",
                target = SmartBannerActionTarget.SANCTUARY,
                spriteSpec = nearHatchPet.sprite,
                badgeText = "🥚",
                accentColor = KinhearthPalette.SunberryCoral,
            )
        }

        if (onboardingProgress != null && !onboardingProgress.completed) {
            val step = OnboardingCatalog.stepAt(onboardingProgress.currentStepIndex)
            if (step != null) {
                val target = when (step.targetTab) {
                    OnboardingTargetTab.CAMP -> SmartBannerActionTarget.CAMP_SYNC
                    OnboardingTargetTab.MAP -> SmartBannerActionTarget.MAP
                    OnboardingTargetTab.SANCTUARY -> SmartBannerActionTarget.SANCTUARY
                    OnboardingTargetTab.HERO_FORGE -> SmartBannerActionTarget.HERO_FORGE
                    OnboardingTargetTab.VILLAGE -> SmartBannerActionTarget.VILLAGE
                }
                return SmartBannerCardModel(
                    eyebrow = "TRAILBLAZER'S PATH • STEP ${step.stepIndex}/${OnboardingCatalog.TOTAL_STEPS}",
                    title = step.title,
                    subtitle = "${step.description} Reward: ${step.reward.summary}",
                    actionLabel = step.actionLabel,
                    target = target,
                    spriteSpec = step.sprite,
                    badgeText = step.badgeIcon,
                    accentColor = KinhearthPalette.HearthAmber,
                    progressCurrent = onboardingProgress.stepProgress.coerceAtMost(step.target),
                    progressTarget = step.target,
                )
            }
        }

        val completedCount = dailyChallenges.count { it.isCompleted }.toLong()
        if (dailyChallenges.isNotEmpty() && !dailyChestClaimedToday) {
            return SmartBannerCardModel(
                eyebrow = "TODAY'S DAILY CHALLENGES",
                title = "$completedCount / ${dailyChallenges.size} Challenges Complete",
                subtitle = "Finish all 3 to unlock the Daily Supply Chest (${DailyChallengeCatalog.supplyChestReward.summary}).",
                actionLabel = "View Quests",
                target = SmartBannerActionTarget.QUESTS_DAILY,
                spriteSpec = DailyChallengeCatalog.supplyChestSprite,
                badgeText = "$completedCount/3",
                accentColor = KinhearthPalette.MossGreen,
                progressCurrent = completedCount,
                progressTarget = dailyChallenges.size.toLong(),
            )
        }

        return null
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun SmartHomeBannerCard(
    onboardingProgress: PlayerOnboardingProgress?,
    dailyChallenges: List<PlayerDailyChallenge>,
    dailyChestClaimedToday: Boolean,
    activeCraftingJobs: List<CraftingJob>,
    tribePets: List<TribePetWithCustody>,
    activeExpeditions: List<PetExpedition>,
    onAction: (SmartBannerActionTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nowMillis = Clock.System.now().toEpochMilliseconds()
    val banner = SmartHomeBannerResolver.resolve(
        onboardingProgress = onboardingProgress,
        dailyChallenges = dailyChallenges,
        dailyChestClaimedToday = dailyChestClaimedToday,
        activeCraftingJobs = activeCraftingJobs,
        tribePets = tribePets,
        activeExpeditions = activeExpeditions,
        nowEpochMillis = nowMillis,
    ) ?: return

    Card(
        colors = CardDefaults.cardColors(containerColor = KinhearthPalette.CardPine),
        border = BorderStroke(1.5.dp, banner.accentColor.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(46.dp),
                ) {
                    SpriteStripAnimator(
                        spec = banner.spriteSpec,
                        fallbackTint = banner.accentColor,
                        fallbackBadgeText = banner.badgeText,
                        contentDescription = banner.title,
                        modifier = Modifier
                            .size(46.dp)
                            .padding(5.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = banner.eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = banner.accentColor,
                    )
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                    )
                    Text(
                        text = banner.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }

                Button(
                    onClick = { onAction(banner.target) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = banner.accentColor,
                        contentColor = KinhearthPalette.DeepForestBg,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = banner.actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            val fraction = banner.progressFraction
            if (fraction != null && banner.progressCurrent != null && banner.progressTarget != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = banner.accentColor,
                        trackColor = KinhearthPalette.CardElevated,
                    )
                    Text(
                        text = "Progress: ${banner.progressCurrent} / ${banner.progressTarget}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }
        }
    }
}
