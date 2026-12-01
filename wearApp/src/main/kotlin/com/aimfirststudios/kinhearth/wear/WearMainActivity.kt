package com.aimfirststudios.kinhearth.wear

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
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import androidx.wear.tiles.TileService
import com.aimfirststudios.kinhearth.wear.data.WatchPhoneMessenger
import com.aimfirststudios.kinhearth.wear.data.WearStateStore
import com.aimfirststudios.kinhearth.wear.tile.KinhearthTileService
import com.aimfirststudios.kinhearth.wear.tile.WearTileFormatter
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import kotlinx.coroutines.launch

class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val snapshot by WearStateStore.observe(applicationContext).collectAsState()

            LaunchedEffect(Unit) {
                WatchPhoneMessenger.fetchLatestSnapshotFromDataClient(applicationContext)
                TileService.getUpdater(applicationContext)
                    .requestUpdate(KinhearthTileService::class.java)
            }

            KinhearthWearCompanionScreen(
                snapshot = snapshot,
                onTriggerAutoMarch = {
                    val delivered = WatchPhoneMessenger.triggerAutoMarch(applicationContext)
                    TileService.getUpdater(applicationContext)
                        .requestUpdate(KinhearthTileService::class.java)
                    delivered
                },
                onSyncSteps = {
                    val delivered = WatchPhoneMessenger.requestPhoneSync(applicationContext)
                    TileService.getUpdater(applicationContext)
                        .requestUpdate(KinhearthTileService::class.java)
                    delivered
                },
                onOpenPhoneApp = {
                    WatchPhoneMessenger.openPhoneApp(applicationContext)
                },
            )
        }
    }
}

@Composable
private fun KinhearthWearCompanionScreen(
    snapshot: WearStateSnapshot,
    onTriggerAutoMarch: suspend () -> Boolean,
    onSyncSteps: suspend () -> Boolean,
    onOpenPhoneApp: suspend () -> Boolean,
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberTransformingLazyColumnState()
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }

    val hearthAmber = Color(0xFFE8A444)
    val mossGreen = Color(0xFF79C27B)
    val parchment = Color(0xFFF3ECE0)
    val mutedSage = Color(0xFFB8C2B4)
    val deepHearth = Color(0xFF161A16)
    val cardSurface = Color(0xFF242B24)

    val colorScheme = ColorScheme(
        primary = hearthAmber,
        onPrimary = deepHearth,
        secondary = mossGreen,
        onSecondary = deepHearth,
        surfaceContainer = cardSurface,
        onSurface = parchment,
        onSurfaceVariant = mutedSage,
        background = deepHearth,
        onBackground = parchment,
    )

    MaterialTheme(colorScheme = colorScheme) {
        AppScaffold(
            timeText = { TimeText() },
        ) {
            ScreenScaffold(scrollState = listState) { contentPadding ->
                TransformingLazyColumn(
                    state = listState,
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = snapshot.hexTitleWithStars,
                                style = MaterialTheme.typography.titleSmall,
                                color = hearthAmber,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = WearTileFormatter.formatStepsAgainstGoal(
                                    steps = snapshot.todaySteps,
                                    goal = snapshot.stepGoal,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = parchment,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    item {
                        Card(
                            onClick = {
                                if (isSending) return@Card
                                isSending = true
                                coroutineScope.launch {
                                    val delivered = onSyncSteps()
                                    feedbackMessage = if (delivered) {
                                        "Requested step sync"
                                    } else {
                                        "Phone not reachable"
                                    }
                                    isSending = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${snapshot.partnerPetName} (${snapshot.partnerPetSpecies})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = parchment,
                                )
                                Text(
                                    text = "${snapshot.partnerPetStage} • ${WearTileFormatter.formatStaminaLine(snapshot)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mossGreen,
                                )
                                if (snapshot.hasActiveOverdrive) {
                                    Text(
                                        text = "Overdrive ${snapshot.overdriveRemaining} stp (2x XP)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = hearthAmber,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                if (isSending || snapshot.isAutoMarching) return@Button
                                isSending = true
                                coroutineScope.launch {
                                    val delivered = onTriggerAutoMarch()
                                    feedbackMessage = if (delivered) {
                                        "Auto-March requested on phone!"
                                    } else {
                                        "Connect phone to start Auto-March"
                                    }
                                    isSending = false
                                }
                            },
                            enabled = !isSending && !snapshot.isAutoMarching,
                            colors = if (snapshot.isAutoMarching) {
                                ButtonDefaults.buttonColors(
                                    containerColor = mossGreen,
                                    contentColor = deepHearth,
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = hearthAmber,
                                    contentColor = deepHearth,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    text = when {
                                        snapshot.isAutoMarching -> "Auto-Marching"
                                        isSending -> "Sending..."
                                        else -> "Start Auto-March"
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                        )
                    }

                    item {
                        FilledTonalButton(
                            onClick = {
                                if (isSending) return@FilledTonalButton
                                isSending = true
                                coroutineScope.launch {
                                    val delivered = onSyncSteps()
                                    feedbackMessage = if (delivered) {
                                        "Step sync sent to phone"
                                    } else {
                                        "Phone not reachable"
                                    }
                                    isSending = false
                                }
                            },
                            enabled = !isSending,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(text = "Sync Steps")
                            },
                        )
                    }

                    item {
                        FilledTonalButton(
                            onClick = {
                                if (isSending) return@FilledTonalButton
                                isSending = true
                                coroutineScope.launch {
                                    val delivered = onOpenPhoneApp()
                                    feedbackMessage = if (delivered) {
                                        "Opening Kinhearth on phone"
                                    } else {
                                        "Phone not reachable"
                                    }
                                    isSending = false
                                }
                            },
                            enabled = !isSending,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(text = "Open Phone App")
                            },
                        )
                    }

                    if (feedbackMessage != null) {
                        item {
                            Text(
                                text = feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = mossGreen,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
