package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.adventure.AdventureEncounter
import com.kinhearth.domain.adventure.EncounterKind
import com.kinhearth.domain.catalog.EnemyCatalog
import com.kinhearth.domain.catalog.ResourceNodeCatalog
import com.kinhearth.ui.sprites.SpriteSpec
import com.kinhearth.ui.sprites.SpriteStripAnimator

data class StrideNextActionPreview(
    val kind: EncounterKind,
    val label: String,
    val spriteSpec: SpriteSpec,
    val accentColor: Color,
    val fallbackBadge: String,
)

fun resolveNextActionPreview(
    activeHex: ExploredHex,
    encounterQueue: List<AdventureEncounter>,
    stepsPerAction: Int,
): StrideNextActionPreview {
    val queuedNext = encounterQueue.getOrNull(1) ?: encounterQueue.firstOrNull()
    if (queuedNext != null) {
        val isCombat = queuedNext.kind == EncounterKind.COMBAT
        return StrideNextActionPreview(
            kind = queuedNext.kind,
            label = if (isCombat) "Monster" else "Harvest",
            spriteSpec = resolveEncounterSpriteSpec(queuedNext).copy(fps = 0),
            accentColor = if (isCombat) KinhearthPalette.SunberryCoral else KinhearthPalette.MossGreen,
            fallbackBadge = if (isCombat) "FOE" else "LOOT",
        )
    }

    val safeThreshold = stepsPerAction.coerceAtLeast(1).toLong()
    val encounterChance = WorldMapGenerator.scaledEncounterChance(activeHex.biome, activeHex.tier)
    val nextActionIdx = (activeHex.stepsInvested.coerceAtLeast(0L) / safeThreshold) + 1L
    val hashFraction = (((nextActionIdx * 2654435761L) and 0xFFFFL).toDouble() / 65536.0)
    val isCombat = encounterChance > 0.0 && hashFraction < encounterChance

    if (isCombat) {
        val enemy = EnemyCatalog.primaryMonsterForBiome(activeHex.biome)
        if (enemy != null) {
            return StrideNextActionPreview(
                kind = EncounterKind.COMBAT,
                label = "Monster",
                spriteSpec = enemy.sprite.copy(fps = 0),
                accentColor = KinhearthPalette.SunberryCoral,
                fallbackBadge = "FOE",
            )
        }
    }

    val node = ResourceNodeCatalog.byBiome(activeHex.biome) ?: ResourceNodeCatalog.OakTree
    return StrideNextActionPreview(
        kind = EncounterKind.HARVEST,
        label = "Harvest",
        spriteSpec = node.sprite.copy(fps = 0),
        accentColor = KinhearthPalette.MossGreen,
        fallbackBadge = "LOOT",
    )
}

@Composable
fun AdventureStrideMeter(
    partialSteps: Int,
    stepsPerAction: Int,
    bootsStepsReduction: Int,
    nextActionPreview: StrideNextActionPreview,
    isOverdriveActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val safeThreshold = stepsPerAction.coerceAtLeast(1)
    val clampedPartial = partialSteps.coerceIn(0, safeThreshold)
    val targetFraction = (clampedPartial.toFloat() / safeThreshold.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "strideMeterProgress",
    )
    val barColor = if (isOverdriveActive) KinhearthPalette.HearthAmber else nextActionPreview.accentColor

    Surface(
        color = KinhearthPalette.DeepForestBg.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, KinhearthPalette.CardElevated),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$clampedPartial / $safeThreshold steps",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                    )
                    if (bootsStepsReduction > 0) {
                        Surface(
                            color = KinhearthPalette.MossGreenDark,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "🥾 -$bootsStepsReduction",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = KinhearthPalette.MossGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = barColor,
                    trackColor = KinhearthPalette.CardElevated,
                )
            }

            Surface(
                color = KinhearthPalette.CardElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, nextActionPreview.accentColor.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpriteStripAnimator(
                        spec = nextActionPreview.spriteSpec,
                        fallbackTint = nextActionPreview.accentColor,
                        fallbackBadgeText = nextActionPreview.fallbackBadge,
                        contentDescription = "Next action: ${nextActionPreview.label}",
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = nextActionPreview.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = nextActionPreview.accentColor,
                    )
                }
            }
        }
    }
}
