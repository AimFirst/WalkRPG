package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.stats.HeroStatSummary
import com.kinhearth.domain.stats.StatBreakdown

@Composable
fun HeroStatBreakdownGrid(
    summary: HeroStatSummary,
    overdriveStepsRemaining: Int,
    onSelectStat: (StatBreakdown) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = summary.allBreakdowns.chunked(2)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth(),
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
                        text = "Hero Stats & Bonuses",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "Tap any stat to inspect every gear, homestead, achievement & pet bonus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }

            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { breakdown ->
                        StatBreakdownCard(
                            breakdown = breakdown,
                            onClick = { onSelectStat(breakdown) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        CombatReadinessSummaryTile(
                            summary = summary,
                            overdriveStepsRemaining = overdriveStepsRemaining,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBreakdownCard(
    breakdown: StatBreakdown,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sourceCount = breakdown.modifiers.size
    val hasModifiers = sourceCount > 0

    Surface(
        color = KinhearthPalette.CardElevated,
        shape = RoundedCornerShape(14.dp),
        border = if (hasModifiers) {
            BorderStroke(1.dp, KinhearthPalette.MossGreen.copy(alpha = 0.35f))
        } else {
            BorderStroke(1.dp, KinhearthPalette.DeepForestBg)
        },
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${breakdown.icon} ${breakdown.label}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KinhearthPalette.MutedSage,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = breakdown.totalDisplay,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = KinhearthPalette.Parchment,
            )

            Text(
                text = if (hasModifiers) {
                    val plural = if (sourceCount == 1) "source" else "sources"
                    "$sourceCount bonus $plural • Tap"
                } else {
                    "Base only • Tap"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (hasModifiers) KinhearthPalette.MossGreen else KinhearthPalette.MutedSage,
            )
        }
    }
}

@Composable
private fun CombatReadinessSummaryTile(
    summary: HeroStatSummary,
    overdriveStepsRemaining: Int,
    modifier: Modifier = Modifier,
) {
    val stats = summary.effectiveStats
    Surface(
        color = KinhearthPalette.DeepForestBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, KinhearthPalette.CardElevated),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "🛡️ Combat & Vitals",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = KinhearthPalette.HearthAmber,
            )
            Text(
                text = "${stats.baseAttack} ATK • ${stats.baseDefense} DEF",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = KinhearthPalette.Parchment,
            )
            val overdriveLabel = if (overdriveStepsRemaining > 0) {
                "${stats.maxHp} HP • ⚡${overdriveStepsRemaining} OD"
            } else {
                "${stats.maxHp} Max HP"
            }
            Text(
                text = overdriveLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (overdriveStepsRemaining > 0) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
            )
            Spacer(modifier = Modifier.weight(1f, fill = false))
        }
    }
}
