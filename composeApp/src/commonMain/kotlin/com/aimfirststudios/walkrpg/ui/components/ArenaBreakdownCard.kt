package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.ui.animation.AnimatedCounterText
import com.aimfirststudios.walkrpg.ui.animation.TactileActionButton
import com.aimfirststudios.walkrpg.ui.animation.TactileOutlinedActionButton
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.combat.ArenaMode
import com.kinhearth.domain.combat.ArenaSkirmishResolution
import com.kinhearth.domain.combat.SkirmishOutcome
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArenaBreakdownCard(
    resolution: ArenaSkirmishResolution,
    canFightAgain: Boolean,
    isBusy: Boolean,
    onFightAgain: () -> Unit,
    onBackToArena: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVictory = resolution.outcome == SkirmishOutcome.VICTORY
    val isWardenChip = resolution.outcome == SkirmishOutcome.WARDEN_CHIP
    val accent = when {
        isVictory -> KinhearthPalette.MossGreen
        isWardenChip -> KinhearthPalette.HearthAmber
        else -> KinhearthPalette.SunberryCoral
    }
    val headline = when {
        resolution.mode == ArenaMode.APEX_WARDEN && isVictory ->
            "🏆 Apex Warden Felled!"
        resolution.mode == ArenaMode.APEX_WARDEN ->
            "⚔️ Warden Weakened (${resolution.enemyRemainingHp} / ${resolution.enemyMaxHp} HP)"
        isVictory ->
            "⚔️ Bounty Victory!"
        else ->
            "🛡️ Defeated in Skirmish"
    }

    var revealedLootCount by remember(resolution.skirmishId) { mutableIntStateOf(0) }
    val glowPulse = remember(resolution.skirmishId) { Animatable(0f) }

    LaunchedEffect(resolution.skirmishId, resolution.lootEarned.size) {
        revealedLootCount = 0
        if (isVictory) {
            launch {
                glowPulse.snapTo(0.2f)
                glowPulse.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
                glowPulse.animateTo(0.55f, tween(600))
            }
        }
        for (i in 1..resolution.lootEarned.size) {
            delay(90L)
            revealedLootCount = i
        }
    }

    val borderColor = if (isVictory) {
        KinhearthPalette.HearthAmber.copy(alpha = (0.45f + 0.45f * glowPulse.value).coerceIn(0.45f, 0.95f))
    } else {
        accent.copy(alpha = 0.7f)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, borderColor),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isVictory) {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    KinhearthPalette.HearthAmber.copy(alpha = 0.14f * glowPulse.value),
                                    Color.Transparent,
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                    )
                    Text(
                        text = "${resolution.targetTitle} • ${resolution.turns.size} turns",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = KinhearthPalette.CardElevated,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "-${resolution.staminaSpent} 🔥",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Combat Damage & Stat Bonus Breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BreakdownStatBox(
                    label = "Damage Dealt",
                    value = resolution.totalDamageDealt,
                    accent = KinhearthPalette.HearthAmber,
                    modifier = Modifier.weight(1f),
                )
                BreakdownStatBox(
                    label = "Damage Taken",
                    value = resolution.totalDamageTaken,
                    accent = KinhearthPalette.SunberryCoral,
                    modifier = Modifier.weight(1f),
                )
                BreakdownStatBox(
                    label = "Mitigated",
                    value = resolution.totalDamageMitigated,
                    accent = KinhearthPalette.MossGreen,
                    modifier = Modifier.weight(1f),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (resolution.critCount > 0) {
                    BonusTriggerChip(
                        text = "💥 ${resolution.critCount} Might Crits",
                        color = KinhearthPalette.HearthAmber,
                    )
                }
                if (resolution.elementalBonusHits > 0) {
                    BonusTriggerChip(
                        text = "✨ +${resolution.totalElementalBonusDamage} Elemental Bonus (${resolution.elementalBonusHits} hits)",
                        color = KinhearthPalette.MossGreen,
                    )
                }
                if (resolution.blocksTriggered > 0) {
                    BonusTriggerChip(
                        text = "🛡️ ${resolution.blocksTriggered} Spirit Blocks",
                        color = KinhearthPalette.QuarrySlate,
                    )
                }
            }

            // Progression Unlocks / Respawn Notice
            resolution.unlockedNextBountyLevel?.let { nextLv ->
                Surface(
                    color = KinhearthPalette.MossGreenDark,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "🔓 Bounty Difficulty Lv. $nextLv Unlocked!",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            resolution.wardenRespawnedAtLevel?.let { respawnLv ->
                Surface(
                    color = KinhearthPalette.HearthAmberDark,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "👑 Warden Chest Claimed! Respawned at Lv. $respawnLv with higher HP & rewards.",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Exact Loot & XP Earned
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Rewards Earned (+${resolution.xpGained} Hero XP • +${resolution.combatSkillXpGained} Combat XP)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.Parchment,
                )
                if (resolution.lootEarned.isEmpty()) {
                    Text(
                        text = "No item drops on defeat — gear up or match elemental affinity and try again!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        resolution.lootEarned.forEachIndexed { index, stack ->
                            if (index < revealedLootCount) {
                                val info = ItemDisplayResolver.resolve(stack.itemKey)
                                StaggeredRewardPill(
                                    isVictory = isVictory,
                                    modifier = Modifier,
                                ) {
                                    Surface(
                                        color = if (isVictory) KinhearthPalette.HearthAmberDark.copy(alpha = 0.72f) else KinhearthPalette.CardElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = if (isVictory) BorderStroke(1.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.65f)) else null,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            info.sprite?.let { sprite ->
                                                Box(modifier = Modifier.size(22.dp)) {
                                                    SpriteStripAnimator(
                                                        spec = sprite,
                                                        modifier = Modifier.size(22.dp),
                                                        fallbackTint = KinhearthPalette.HearthAmber,
                                                        fallbackBadgeText = info.icon,
                                                        contentDescription = stack.displayName,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "+${stack.quantity} ${stack.displayName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = KinhearthPalette.HearthAmber,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TactileOutlinedActionButton(
                    onClick = onBackToArena,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Back to Arena")
                }
                TactileActionButton(
                    onClick = onFightAgain,
                    enabled = !isBusy && canFightAgain,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KinhearthPalette.HearthAmber,
                        contentColor = KinhearthPalette.DeepForestBg,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (canFightAgain) "Fight Again (25 🔥)" else "Need 25 🔥",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun StaggeredRewardPill(
    isVictory: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val popScale = remember { Animatable(0.72f) }
    val popAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { popAlpha.animateTo(1f, tween(130)) }
        popScale.animateTo(
            targetValue = if (isVictory) 1.0f else 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = popScale.value
            scaleY = popScale.value
            alpha = popAlpha.value
        },
    ) {
        content()
    }
}

@Composable
private fun BreakdownStatBox(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedCounterText(
                targetValue = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KinhearthPalette.MutedSage,
            )
        }
    }
}

@Composable
private fun BonusTriggerChip(
    text: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
