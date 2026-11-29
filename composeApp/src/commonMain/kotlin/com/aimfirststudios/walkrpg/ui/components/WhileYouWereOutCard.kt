package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.model.AdventureSummary
import com.aimfirststudios.walkrpg.domain.model.ItemDisplayResolver
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.SkillType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhileYouWereOutCard(
    summary: AdventureSummary,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMilestone = summary.leveledUpTo != null ||
        summary.masteryStarsGained > 0 ||
        summary.bonusEggSpecies != null ||
        summary.worldBossDefeated

    Card(
        colors = CardDefaults.cardColors(containerColor = KinhearthPalette.CardPine),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isMilestone) KinhearthPalette.HearthAmber else KinhearthPalette.MossGreen,
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📜 WHILE YOU WERE OUT • ${summary.source.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "${summary.stepsWalked} steps resolved in ${summary.zoneName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.Parchment,
                    )
                }
                if (summary.masteryStarsGained > 0) {
                    Surface(
                        color = KinhearthPalette.HearthAmberDark,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "${HexMasteryRules.starBadgeText(summary.hexMasteryStarsAfter)} Mastery!",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.HearthAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            val levelTag = summary.leveledUpTo?.let { " • Level Up → Lv. $it!" } ?: ""
            val monsterTag = if (summary.monstersDefeated > 0) " • ${summary.monstersDefeated} foes defeated" else ""
            val bossTag = if (summary.worldBossDamage > 0L) {
                if (summary.worldBossDefeated) " • Boss Defeated (-${summary.worldBossDamage} HP)!"
                else " • -${summary.worldBossDamage} Boss HP"
            } else {
                ""
            }
            Text(
                text = "+${summary.xpGained} XP (${summary.actionsResolved} actions)$monsterTag$bossTag$levelTag",
                style = MaterialTheme.typography.bodySmall,
                color = KinhearthPalette.MossGreen,
                fontWeight = FontWeight.SemiBold,
            )

            if (summary.itemsGathered.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    summary.itemsGathered.entries
                        .filter { it.value > 0L }
                        .forEach { (key, qty) ->
                            val info = ItemDisplayResolver.resolve(key)
                            Surface(
                                color = KinhearthPalette.MossGreenDark,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "${info.icon} +$qty ${info.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KinhearthPalette.MossGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                }
            }

            if (summary.skillXpGained.isNotEmpty()) {
                val skillText = summary.skillXpGained.entries.joinToString(" • ") { (rawSkill, xp) ->
                    val name = SkillType.fromDbKey(rawSkill)?.displayName ?: rawSkill
                    val lvlUp = summary.leveledUpSkills[rawSkill]?.let { " (Lv.$it!)" } ?: ""
                    "$name +$xp$lvlUp"
                }
                Text(
                    text = "Skills: $skillText",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.HearthAmber,
                )
            }

            if (summary.bonusEggSpecies != null) {
                Text(
                    text = "🥚 Discovered a ${summary.bonusEggSpecies} Egg for the Tribe Incubator!",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.SunberryCoral,
                )
            }

            if (!summary.petHeadline.isNullOrBlank()) {
                Text(
                    text = "🐾 ${summary.petHeadline}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KinhearthPalette.Parchment,
                )
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinhearthPalette.MossGreen,
                    contentColor = KinhearthPalette.DeepForestBg,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Collect & Dismiss",
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}
