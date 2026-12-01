package com.aimfirststudios.kinhearth.wear.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.DimensionBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.PrimaryLayoutMargins
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.aimfirststudios.kinhearth.wear.WearMainActivity
import com.aimfirststudios.kinhearth.wear.data.WatchPhoneMessenger
import com.aimfirststudios.kinhearth.wear.data.WearStateStore
import com.aimfirststudios.walkrpg.wear.contract.WearStateSnapshot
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
        val autoMarchFeedback = if (lastClicked == CLICK_ID_TRIGGER_AUTO_MARCH) {
            val delivered = WatchPhoneMessenger.triggerAutoMarch(applicationContext)
            if (delivered) "March Sent!" else "Connect Phone"
        } else {
            null
        }

        val snapshot = WatchPhoneMessenger.fetchLatestSnapshotFromDataClient(applicationContext)
            ?: WearStateStore.load(applicationContext)

        val layout = buildTileLayout(
            deviceParameters = requestParams.deviceConfiguration,
            snapshot = snapshot,
            autoMarchFeedback = autoMarchFeedback,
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
        autoMarchFeedback: String?,
    ): LayoutElementBuilders.LayoutElement {
        val openAppAction = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(packageName)
                    .setClassName(WearMainActivity::class.java.name)
                    .build()
            )
            .build()

        val openAppClickable = ModifiersBuilders.Clickable.Builder()
            .setId(CLICK_ID_OPEN_APP)
            .setOnClick(openAppAction)
            .build()

        val autoMarchAction = ModifiersBuilders.Clickable.Builder()
            .setId(CLICK_ID_TRIGGER_AUTO_MARCH)
            .setOnClick(ActionBuilders.LoadAction.Builder().build())
            .build()

        val kinhearthColors = ColorScheme(
            primary = COLOR_HEARTH_AMBER.argb,
            onPrimary = COLOR_DARK_INK.argb,
            secondary = COLOR_MOSS_GREEN.argb,
            onSecondary = COLOR_DARK_INK.argb,
            surfaceContainer = COLOR_SURFACE.argb,
            onSurface = COLOR_PARCHMENT.argb,
            onSurfaceVariant = COLOR_MUTED_SAGE.argb,
            background = COLOR_DEEP_HEARTH.argb,
            onBackground = COLOR_PARCHMENT.argb,
        )

        return materialScope(
            context = this,
            deviceConfiguration = deviceParameters,
            allowDynamicTheme = false,
            defaultColorScheme = kinhearthColors,
        ) {
            primaryLayout(
                titleSlot = {
                    text(
                        text = snapshot.hexTitleWithStars.layoutString,
                        typography = Typography.TITLE_SMALL,
                        color = COLOR_HEARTH_AMBER.argb,
                        maxLines = 1,
                    )
                },
                mainSlot = {
                    LayoutElementBuilders.Column.Builder()
                        .setWidth(DimensionBuilders.expand())
                        .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                        .setModifiers(
                            ModifiersBuilders.Modifiers.Builder()
                                .setClickable(openAppClickable)
                                .build()
                        )
                        .addContent(
                            text(
                                text = WearTileFormatter.formatStepCount(snapshot.todaySteps).layoutString,
                                typography = Typography.TITLE_MEDIUM,
                                color = COLOR_PARCHMENT.argb,
                                maxLines = 1,
                            )
                        )
                        .addContent(
                            text(
                                text = WearTileFormatter.formatPartnerLine(snapshot).layoutString,
                                typography = Typography.BODY_SMALL,
                                color = COLOR_MOSS_GREEN.argb,
                                maxLines = 1,
                            )
                        )
                        .addContent(
                            text(
                                text = WearTileFormatter.formatStaminaLine(snapshot).layoutString,
                                typography = Typography.LABEL_SMALL,
                                color = COLOR_MUTED_SAGE.argb,
                                maxLines = 1,
                            )
                        )
                        .build()
                },
                bottomSlot = {
                    if (snapshot.isAutoMarching) {
                        textEdgeButton(
                            onClick = openAppClickable,
                            colors = ButtonColors(
                                containerColor = COLOR_MOSS_GREEN.argb,
                                labelColor = COLOR_DARK_INK.argb,
                            ),
                            labelContent = {
                                text(
                                    text = "Auto-Marching".layoutString,
                                    typography = Typography.LABEL_MEDIUM,
                                    color = COLOR_DARK_INK.argb,
                                    maxLines = 1,
                                )
                            },
                        )
                    } else {
                        val buttonText = autoMarchFeedback ?: "Auto-March"
                        textEdgeButton(
                            onClick = autoMarchAction,
                            colors = ButtonColors(
                                containerColor = COLOR_HEARTH_AMBER.argb,
                                labelColor = COLOR_DARK_INK.argb,
                            ),
                            labelContent = {
                                text(
                                    text = buttonText.layoutString,
                                    typography = Typography.LABEL_MEDIUM,
                                    color = COLOR_DARK_INK.argb,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                },
                onClick = openAppClickable,
                margins = PrimaryLayoutMargins.MAX_PRIMARY_LAYOUT_MARGIN,
            )
        }
    }

    companion object {
        private const val RESOURCES_VERSION = "1"
        private const val FRESHNESS_INTERVAL_MILLIS = 15L * 60L * 1000L
        private const val CLICK_ID_OPEN_APP = "kinhearth_open_companion"
        private const val CLICK_ID_TRIGGER_AUTO_MARCH = "kinhearth_trigger_auto_march"

        private const val COLOR_HEARTH_AMBER = 0xFFE8A444.toInt()
        private const val COLOR_MOSS_GREEN = 0xFF79C27B.toInt()
        private const val COLOR_PARCHMENT = 0xFFF3ECE0.toInt()
        private const val COLOR_MUTED_SAGE = 0xFFB8C2B4.toInt()
        private const val COLOR_SURFACE = 0xFF242B24.toInt()
        private const val COLOR_DEEP_HEARTH = 0xFF161A16.toInt()
        private const val COLOR_DARK_INK = 0xFF161A16.toInt()
    }
}
