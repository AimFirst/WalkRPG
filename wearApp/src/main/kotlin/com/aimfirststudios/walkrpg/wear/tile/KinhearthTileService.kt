package com.aimfirststudios.walkrpg.wear.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.DimensionBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.ChipColors
import androidx.wear.protolayout.material.CompactChip
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
import com.aimfirststudios.walkrpg.wear.data.WatchPhoneMessenger
import com.aimfirststudios.walkrpg.wear.data.WearStateStore
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future

class KinhearthTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest,
    ): ListenableFuture<TileBuilders.Tile> = serviceScope.future {
        val lastClicked = requestParams.currentState.lastClickableId
        val syncButtonLabel = if (lastClicked == CLICK_ID_SYNC_CASH_IN) {
            val delivered = WatchPhoneMessenger.requestPhoneSync(applicationContext)
            if (delivered) "Sync Sent!" else "Connect Phone"
        } else {
            "Sync & Cash In"
        }

        val snapshot = WatchPhoneMessenger.fetchLatestSnapshotFromDataClient(applicationContext)
            ?: WearStateStore.load(applicationContext)

        val layout = buildTileLayout(
            deviceParameters = requestParams.deviceConfiguration,
            snapshot = snapshot,
            syncButtonLabel = syncButtonLabel,
        )

        TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(FRESHNESS_INTERVAL_MILLIS)
            .setTileTimeline(
                TimelineBuilders.Timeline.Builder()
                    .addTimelineEntry(
                        TimelineBuilders.TimelineEntry.Builder()
                            .setLayout(LayoutElementBuilders.Layout.fromLayoutElement(layout))
                            .build()
                    )
                    .build()
            )
            .build()
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> = serviceScope.future {
        ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES_VERSION)
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildTileLayout(
        deviceParameters: DeviceParametersBuilders.DeviceParameters,
        snapshot: WearStateSnapshot,
        syncButtonLabel: String,
    ): LayoutElementBuilders.LayoutElement {
        val loadAction = ActionBuilders.LoadAction.Builder().build()
        val clickable = ModifiersBuilders.Clickable.Builder()
            .setId(CLICK_ID_SYNC_CASH_IN)
            .setOnClick(loadAction)
            .build()

        val primaryChip = CompactChip.Builder(
            this,
            syncButtonLabel,
            clickable,
            deviceParameters,
        )
            .setChipColors(
                ChipColors(
                    ColorBuilders.argb(COLOR_HEARTH_AMBER),
                    ColorBuilders.argb(COLOR_DARK_INK),
                )
            )
            .build()

        val contentColumn = LayoutElementBuilders.Column.Builder()
            .setWidth(DimensionBuilders.expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(
                Text.Builder(this, "${snapshot.partnerPetName} (${snapshot.partnerPetSpecies})")
                    .setTypography(Typography.TYPOGRAPHY_TITLE3)
                    .setColor(ColorBuilders.argb(COLOR_PARCHMENT))
                    .setMaxLines(1)
                    .build()
            )
            .addContent(
                Text.Builder(this, "${snapshot.partnerPetStage} • ${snapshot.currentHexName}")
                    .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                    .setColor(ColorBuilders.argb(COLOR_MOSS_GREEN))
                    .setMaxLines(2)
                    .build()
            )
            .addContent(
                Text.Builder(this, "${snapshot.todaySyncedSteps} steps synced")
                    .setTypography(Typography.TYPOGRAPHY_BODY2)
                    .setColor(ColorBuilders.argb(COLOR_PARCHMENT))
                    .setMaxLines(1)
                    .build()
            )
            .apply {
                if (snapshot.hasActiveOverdrive) {
                    addContent(
                        Text.Builder(
                            this@KinhearthTileService,
                            "⚡ OVERDRIVE ${snapshot.overdriveRemaining} stp • 2x XP",
                        )
                            .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                            .setColor(ColorBuilders.argb(COLOR_HEARTH_AMBER))
                            .setMaxLines(1)
                            .build()
                    )
                }
            }
            .build()

        return PrimaryLayout.Builder(deviceParameters)
            .setResponsiveContentInsetEnabled(true)
            .setPrimaryLabelTextContent(
                Text.Builder(this, "KINHEARTH")
                    .setTypography(Typography.TYPOGRAPHY_CAPTION2)
                    .setColor(ColorBuilders.argb(COLOR_HEARTH_AMBER))
                    .build()
            )
            .setContent(contentColumn)
            .setPrimaryChipContent(primaryChip)
            .build()
    }

    companion object {
        private const val RESOURCES_VERSION = "1"
        private const val FRESHNESS_INTERVAL_MILLIS = 15L * 60L * 1000L
        private const val CLICK_ID_SYNC_CASH_IN = "kinhearth_sync_cash_in"

        private const val COLOR_HEARTH_AMBER = 0xFFE8A444.toInt()
        private const val COLOR_MOSS_GREEN = 0xFF79C27B.toInt()
        private const val COLOR_PARCHMENT = 0xFFF3ECE0.toInt()
        private const val COLOR_DARK_INK = 0xFF161A16.toInt()
    }
}
