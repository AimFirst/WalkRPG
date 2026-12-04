package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.ItemKey
import com.aimfirststudios.walkrpg.domain.model.TribeWorldBoss
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.catalog.WorldBossCatalog
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalTime::class)
@Composable
fun WorldBossCard(
    boss: TribeWorldBoss,
    playerId: String,
    isBusy: Boolean,
    onClaimChest: () -> Unit,
    compact: Boolean = false,
    recentDamageDealt: Long = 0L,
    recentDamageTriggerKey: Long = 0L,
    modifier: Modifier = Modifier,
) {
    var nowEpochMillis by remember(boss.id) { mutableLongStateOf(Clock.System.now().toEpochMilliseconds()) }
    var hitPulseCount by remember(boss.id) { mutableIntStateOf(0) }
    var lastObservedDamage by remember(boss.id) { mutableLongStateOf(boss.damageDealt) }

    LaunchedEffect(boss.id, boss.damageDealt) {
        if (boss.damageDealt > lastObservedDamage) {
            hitPulseCount++
        }
        lastObservedDamage = boss.damageDealt
    }

    LaunchedEffect(boss.id, recentDamageTriggerKey, recentDamageDealt) {
        if (recentDamageDealt > 0L) {
            hitPulseCount++
        }
    }

    LaunchedEffect(boss.id, boss.defeated, boss.weekEndsAtEpochMillis) {
        nowEpochMillis = Clock.System.now().toEpochMilliseconds()
        while (!boss.defeated && !boss.isExpiredAt(nowEpochMillis)) {
            delay(1_000L)
            nowEpochMillis = Clock.System.now().toEpochMilliseconds()
        }
    }

    val template = WorldBossCatalog.byKey(boss.bossKey)
    val reward = WorldBossCatalog.chestRewardFor(boss)
    val remainingSec = boss.remainingSecondsAt(nowEpochMillis)
    val isExpired = boss.isExpiredAt(nowEpochMillis)
    val hasClaimed = boss.hasClaimedReward(playerId)
    val canClaim = boss.canClaimReward(playerId)

    val borderColor = when {
        boss.defeated -> KinhearthPalette.MossGreen
        isExpired -> KinhearthPalette.MutedSage.copy(alpha = 0.5f)
        else -> KinhearthPalette.SunberryCoral.copy(alpha = 0.75f)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WorldBossAnimatedSprite(
                        template = template,
                        spriteSize = 96.dp,
                        defeated = boss.defeated,
                        hitPulseCount = hitPulseCount,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Weekly World Boss",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.SunberryCoral,
                            )
                            Surface(
                                color = KinhearthPalette.HearthAmberDark,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "Tier ${boss.tier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = KinhearthPalette.HearthAmber,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = boss.bossName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.Parchment,
                        )
                        Text(
                            text = "${template.title} • ${template.element.icon} ${template.element.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (boss.defeated) "Defeated!" else WorldBossCatalog.formatRemainingTime(remainingSec),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (boss.defeated) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                            )
                            if (recentDamageDealt > 0L) {
                                Surface(
                                    color = KinhearthPalette.ErrorCrimson.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "-$recentDamageDealt HP",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = KinhearthPalette.ErrorCrimson,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Weekly World Boss",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.SunberryCoral,
                        )
                        Text(
                            text = boss.bossName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KinhearthPalette.Parchment,
                        )
                        Text(
                            text = "${template.title} • ${template.element.icon} ${template.element.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            color = KinhearthPalette.HearthAmberDark,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "Tier ${boss.tier}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.HearthAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = if (boss.defeated) "Defeated!" else WorldBossCatalog.formatRemainingTime(remainingSec),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (boss.defeated) KinhearthPalette.MossGreen else KinhearthPalette.HearthAmber,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    WorldBossAnimatedSprite(
                        template = template,
                        spriteSize = 128.dp,
                        defeated = boss.defeated,
                        hitPulseCount = hitPulseCount,
                    )
                }

                if (recentDamageDealt > 0L) {
                    Surface(
                        color = KinhearthPalette.ErrorCrimson.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "Recent Strike: -$recentDamageDealt HP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.ErrorCrimson,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = template.lore,
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.Parchment,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "HP: ${boss.currentHp} / ${boss.maxHp}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (boss.defeated) KinhearthPalette.MossGreen else KinhearthPalette.Parchment,
                    )
                    Text(
                        text = "${boss.damageDealt} dmg dealt",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                LinearProgressIndicator(
                    progress = { boss.hpFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = if (boss.defeated) KinhearthPalette.MossGreen else KinhearthPalette.SunberryCoral,
                    trackColor = KinhearthPalette.CardElevated,
                )
            }

            when {
                boss.defeated && canClaim -> {
                    Surface(
                        color = KinhearthPalette.MossGreenDark,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Boss Chest Ready!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.MossGreen,
                            )
                            val wood = reward.materials[ItemKey.OAK_WOOD] ?: 0L
                            val stone = reward.materials[ItemKey.RIVER_STONE] ?: 0L
                            val ore = reward.materials[ItemKey.IRON_ORE] ?: 0L
                            val berry = reward.materials[ItemKey.SUNBERRY] ?: 0L
                            Text(
                                text = "+$wood Wood • +$stone Stone • +$ore Ore • +$berry Berries • +${reward.xpBonus} XP • ${reward.bonusEggDisplayName} Mystery Egg",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.Parchment,
                            )
                            Button(
                                onClick = onClaimChest,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KinhearthPalette.MossGreen,
                                    contentColor = KinhearthPalette.DeepForestBg,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Claim Boss Chest", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                boss.defeated && hasClaimed -> {
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "✓ Boss Chest Claimed",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.MossGreen,
                            )
                            Text(
                                text = "${boss.rewardClaimedBy.size} Tribe claim(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.MutedSage,
                            )
                        }
                    }
                }

                isExpired -> {
                    Text(
                        text = "This week's boss retreated. A new World Boss arrives on the next weekly cycle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }

                else -> {
                    Text(
                        text = "Walk & Cash In steps to deal automatic Tribe damage (Steps + Combat Power).",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }
        }
    }
}
