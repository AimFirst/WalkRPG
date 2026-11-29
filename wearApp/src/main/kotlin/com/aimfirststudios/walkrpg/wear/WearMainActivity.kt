package com.aimfirststudios.walkrpg.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.tiles.TileService
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import com.aimfirststudios.walkrpg.wear.data.WatchPhoneMessenger
import com.aimfirststudios.walkrpg.wear.data.WearStateStore
import com.aimfirststudios.walkrpg.wear.tile.KinhearthTileService
import kotlinx.coroutines.launch

class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val snapshotState by WearStateStore.observe(applicationContext).collectAsState()
            val snapshot = snapshotState ?: WearStateSnapshot()

            LaunchedEffect(Unit) {
                WatchPhoneMessenger.fetchLatestSnapshotFromDataClient(applicationContext)
                TileService.getUpdater(applicationContext)
                    .requestUpdate(KinhearthTileService::class.java)
            }

            KinhearthWearCompanionScreen(
                snapshot = snapshot,
                onSyncAndCashIn = {
                    val delivered = WatchPhoneMessenger.requestPhoneSync(applicationContext)
                    TileService.getUpdater(applicationContext)
                        .requestUpdate(KinhearthTileService::class.java)
                    delivered
                },
            )
        }
    }
}

@Composable
private fun KinhearthWearCompanionScreen(
    snapshot: WearStateSnapshot,
    onSyncAndCashIn: suspend () -> Boolean,
) {
    val coroutineScope = rememberCoroutineScope()
    var syncStatus by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }

    val amber = Color(0xFFE8A444)
    val moss = Color(0xFF79C27B)
    val parchment = Color(0xFFF3ECE0)
    val darkSurface = Color(0xFF1E241E)

    MaterialTheme {
        Scaffold(
            timeText = { TimeText() },
        ) {
            ScalingLazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Text(
                        text = "Kinhearth",
                        style = MaterialTheme.typography.caption1,
                        color = amber,
                        fontWeight = FontWeight.Bold,
                    )
                }

                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${snapshot.partnerPetName} (${snapshot.partnerPetSpecies})",
                            style = MaterialTheme.typography.title3,
                            color = parchment,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${snapshot.partnerPetStage} • ${snapshot.currentHexName}",
                            style = MaterialTheme.typography.caption2,
                            color = moss,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                item {
                    Text(
                        text = "${snapshot.todaySyncedSteps} steps today",
                        style = MaterialTheme.typography.body2,
                        color = parchment,
                    )
                }

                if (snapshot.hasActiveOverdrive) {
                    item {
                        Text(
                            text = "⚡ Overdrive ${snapshot.overdriveRemaining} stp (2x XP)",
                            style = MaterialTheme.typography.caption2,
                            color = amber,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                item {
                    Chip(
                        onClick = {
                            if (isSending) return@Chip
                            isSending = true
                            coroutineScope.launch {
                                val ok = onSyncAndCashIn()
                                syncStatus = if (ok) {
                                    "Sync sent to phone!"
                                } else {
                                    "Phone not reachable"
                                }
                                isSending = false
                            }
                        },
                        enabled = !isSending,
                        colors = ChipDefaults.chipColors(
                            backgroundColor = amber,
                            contentColor = darkSurface,
                        ),
                        label = {
                            Text(
                                text = if (isSending) "Syncing..." else "Sync & Cash In",
                                fontWeight = FontWeight.Bold,
                            )
                        },
                    )
                }

                if (syncStatus != null) {
                    item {
                        Text(
                            text = syncStatus.orEmpty(),
                            style = MaterialTheme.typography.caption3,
                            color = moss,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
