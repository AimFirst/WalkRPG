package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.presentation.WalkReport
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import kotlin.math.roundToLong

@Composable
fun AnimatedWalkReportCard(
    report: WalkReport,
    modifier: Modifier = Modifier,
) {
    val countProgress = remember(report.reportId) { Animatable(0f) }
    LaunchedEffect(report.reportId) {
        countProgress.snapTo(0f)
        countProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        )
    }

    val t = countProgress.value
    val shownSteps = (report.stepsWalked.toDouble() * t).roundToLong()
    val shownActions = (report.actionsResolved.toDouble() * t).roundToLong()
    val shownXp = (report.xpGained.toDouble() * t).roundToLong()
    val shownBossDmg = (report.worldBossDamageDealt.toDouble() * t).roundToLong()
    val isCelebration = report.leveledUpTo != null || report.bonusEggDiscovered || report.worldBossDefeated

    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isCelebration) 1.5.dp else 1.dp,
            color = if (isCelebration) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber.copy(alpha = 0.50f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (isCelebration && t > 0.15f) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(28.dp),
                ) {
                    val alpha = (0.45f + 0.55f * t).coerceIn(0f, 1f)
                    drawSparkle(
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.45f * t,
                        color = KinhearthPalette.HearthAmber.copy(alpha = alpha),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "Latest Walk • ${report.zoneName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )

                val levelTag = report.leveledUpTo?.let { " • LEVEL UP → Lv. $it!" } ?: ""
                val monsterTag = if (report.monstersDefeated > 0) " • ${report.monstersDefeated} foes defeated" else ""
                Text(
                    text = "$shownSteps steps → $shownActions actions • +$shownXp XP$monsterTag$levelTag",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )

                // Combat Gambit Highlights (Tier II+ potions & runes)
                if (report.potionsConsumedCount > 0 || report.elementalRuneActivations > 0 || report.defeatPenaltiesTriggered > 0) {
                    val parts = buildList {
                        if (report.elementalRuneActivations > 0) {
                            add("✨ ${report.elementalRuneActivations}x Rune Focus")
                        }
                        if (report.potionsConsumedCount > 0) {
                            add("🧪 ${report.potionsConsumedCount}x Auto-Potion (${report.defeatPenaltiesAvoided} saves)")
                        }
                        if (report.defeatPenaltiesTriggered > 0) {
                            add("⚠️ ${report.defeatPenaltiesTriggered}x Retreat Penalty")
                        }
                    }
                    Text(
                        text = "Tactics: ${parts.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (report.defeatPenaltiesTriggered > 0) {
                            KinhearthPalette.SunberryCoral
                        } else {
                            KinhearthPalette.MossGreen
                        },
                    )
                }

                if (report.partnerElementMatched) {
                    Text(
                        text = "🐾 Element Resonance: +${report.partnerElementYieldBonusPct}% Walk Yield • +${report.partnerBondBonusPct}% Pet Bond XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MossGreen,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (report.workoutMinutesSynced > 0 || report.overdriveStepsUsed > 0 || report.overdriveStepsRemaining > 0) {
                    val workoutPart = if (report.workoutMinutesSynced > 0) "${report.workoutMinutesSynced}m workout • " else ""
                    Text(
                        text = "⚡ Overdrive: $workoutPart${report.overdriveStepsUsed} steps boosted (${report.overdriveStepsRemaining} left)",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.HearthAmber,
                    )
                }

                if (report.bonusEggDiscovered) {
                    Text(
                        text = "🥚 Rare Sanctuary Egg discovered during this expedition!",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.SunberryCoral,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (report.worldBossDamageDealt > 0L) {
                    val defeatTag = if (report.worldBossDefeated) " — BOSS DEFEATED!" else ""
                    Text(
                        text = "🐉 World Boss Damage: -$shownBossDmg HP$defeatTag",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (report.worldBossDefeated) KinhearthPalette.MossGreen else KinhearthPalette.SunberryCoral,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (report.drops.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        report.drops.entries.forEach { (key, qty) ->
                            val shownQty = (qty.toDouble() * t).roundToLong().coerceAtLeast(if (qty > 0L && t > 0f) 1L else 0L)
                            Surface(
                                color = KinhearthPalette.MossGreenDark,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "+$shownQty ${key.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinhearthPalette.MossGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                if (report.skillXpGained.isNotEmpty()) {
                    val skillSummary = report.skillXpGained.entries.joinToString(" • ") { (skill, xp) ->
                        val shownSkillXp = (xp.toDouble() * t).roundToLong()
                        val lvlUp = report.leveledUpSkills[skill]?.let { " (Lv.$it!)" } ?: ""
                        "${skill.displayName} +${shownSkillXp}$lvlUp"
                    }
                    Text(
                        text = "Skills: $skillSummary",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.HearthAmber,
                    )
                }

                if (report.petHeadline != null) {
                    Text(
                        text = report.petHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.SunberryCoral,
                    )
                }
            }
        }
    }
}
