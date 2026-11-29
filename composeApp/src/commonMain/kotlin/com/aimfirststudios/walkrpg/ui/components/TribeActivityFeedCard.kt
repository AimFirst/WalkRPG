package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.domain.model.TribeActivityEvent
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
@Composable
fun TribeActivityFeedCard(
    events: List<TribeActivityEvent>,
    isRealtimeConnected: Boolean,
    isLocalSandboxMode: Boolean,
    maxVisibleCount: Int = 25,
    maxListHeight: Dp = 250.dp,
    modifier: Modifier = Modifier,
) {
    val displayed = events.take(maxVisibleCount)
    val nowMillis = Clock.System.now().toEpochMilliseconds()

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
                Text(
                    text = "Tribe Chronicle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KinhearthPalette.HearthAmber,
                )
                Surface(
                    color = if (isRealtimeConnected || isLocalSandboxMode) {
                        KinhearthPalette.MossGreenDark
                    } else {
                        KinhearthPalette.CardElevated
                    },
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = when {
                            isLocalSandboxMode -> "● Live Local"
                            isRealtimeConnected -> "● Live Realtime"
                            else -> "○ Syncing"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRealtimeConnected || isLocalSandboxMode) {
                            KinhearthPalette.MossGreen
                        } else {
                            KinhearthPalette.MutedSage
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (displayed.isEmpty()) {
                Text(
                    text = "No Tribe milestones logged yet. Dispel mist on the World Map, hatch an egg, claim an expedition, or upgrade a village building!",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinhearthPalette.MutedSage,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(displayed, key = { it.id }) { event ->
                        Surface(
                            color = KinhearthPalette.CardElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = iconForEventType(event.eventType),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KinhearthPalette.Parchment,
                                    )
                                    Text(
                                        text = formatRelativeTime(event.createdAtEpochMillis, nowMillis),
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
    }
}

private fun iconForEventType(eventType: String): String = when (eventType) {
    "hex_unlocked" -> "🗺️"
    "pet_hatched" -> "🐣"
    "expedition_claimed" -> "🐾"
    "building_upgraded" -> "🏛️"
    "boss_defeated" -> "🐉"
    "pet_fused" -> "✨"
    "egg_discovered" -> "🥚"
    else -> "🔥"
}

private fun formatRelativeTime(eventMillis: Long, nowMillis: Long): String {
    if (eventMillis <= 0L) return "Just now"
    val diffSeconds = ((nowMillis - eventMillis) / 1_000L).coerceAtLeast(0L)
    return when {
        diffSeconds < 60L -> "Just now"
        diffSeconds < 3_600L -> "${diffSeconds / 60L}m ago"
        diffSeconds < 86_400L -> "${diffSeconds / 3_600L}h ago"
        else -> "${diffSeconds / 86_400L}d ago"
    }
}
