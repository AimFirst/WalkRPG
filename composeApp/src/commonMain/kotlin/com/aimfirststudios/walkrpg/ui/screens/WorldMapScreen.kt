package com.aimfirststudios.walkrpg.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimfirststudios.walkrpg.domain.engine.HexGridMath
import com.aimfirststudios.walkrpg.domain.engine.HexMasteryRules
import com.aimfirststudios.walkrpg.domain.engine.WorldMapGenerator
import com.aimfirststudios.walkrpg.domain.model.ExploredHex
import com.aimfirststudios.walkrpg.domain.model.FrontierHexPreview
import com.aimfirststudios.walkrpg.domain.model.HexBiome
import com.aimfirststudios.walkrpg.domain.model.HexCoordinate
import com.aimfirststudios.walkrpg.domain.model.PetExpedition
import com.aimfirststudios.walkrpg.ui.animation.AnimatedLongCounterText
import com.aimfirststudios.walkrpg.ui.animation.FloatingLevelUpPill
import com.aimfirststudios.walkrpg.ui.animation.ShimmerProgressBar
import com.aimfirststudios.walkrpg.ui.animation.TactileActionButton
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette

private const val BASE_HEX_RADIUS = 88f

@Composable
fun WorldMapScreen(
    exploredHexes: List<ExploredHex>,
    frontierHexes: List<FrontierHexPreview>,
    activeAdventureCoord: HexCoordinate,
    activeExpeditions: List<PetExpedition>,
    scoutingPoints: Long,
    isBusy: Boolean,
    onTravelToHex: (HexCoordinate) -> Unit,
    onUnlockFrontierHex: (FrontierHexPreview) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCoord by remember(activeAdventureCoord) { mutableStateOf(activeAdventureCoord) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val exploredByCoord = remember(exploredHexes) { exploredHexes.associateBy { it.coordinate } }
    val frontierByCoord = remember(frontierHexes) { frontierHexes.associateBy { it.coordinate } }
    val expeditionCounts = remember(activeExpeditions) {
        activeExpeditions.groupingBy { it.targetCoordinate }.eachCount()
    }

    val latestPan by rememberUpdatedState(panOffset)
    val latestZoom by rememberUpdatedState(zoom)
    val latestSize by rememberUpdatedState(canvasSize)
    val latestExplored by rememberUpdatedState(exploredByCoord)
    val latestFrontier by rememberUpdatedState(frontierByCoord)

    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KinhearthPalette.DeepForestBg),
    ) {
        // Top Map HUD Strip
        Surface(
            color = KinhearthPalette.CardPine,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Tribe Hex Atlas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.HearthAmber,
                    )
                    Text(
                        text = "${exploredHexes.size} Explored • ${frontierHexes.size} Adjacent Mist Tiles",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
                Surface(
                    color = KinhearthPalette.MossGreenDark,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    AnimatedLongCounterText(
                        targetValue = scoutingPoints,
                        prefix = "🧭 ",
                        suffix = " pts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = KinhearthPalette.MossGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Interactive Pan / Zoom Hex Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF162C22),
                            Color(0xFF0A1410),
                        )
                    )
                )
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (latestZoom * gestureZoom).coerceIn(0.55f, 2.2f)
                        zoom = nextZoom
                        panOffset = latestPan + pan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val cx = latestSize.width / 2f + latestPan.x
                        val cy = latestSize.height / 2f + latestPan.y
                        val worldX = (tapOffset.x - cx) / latestZoom
                        val worldY = (tapOffset.y - cy) / latestZoom
                        val tapped = HexGridMath.pixelToAxial(worldX, worldY, BASE_HEX_RADIUS)
                        if (latestExplored.containsKey(tapped) || latestFrontier.containsKey(tapped)) {
                            selectedCoord = tapped
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val origin = Offset(size.width / 2f + panOffset.x, size.height / 2f + panOffset.y)
                val hexRadius = BASE_HEX_RADIUS * zoom

                // Render outer fog frontier tiles first
                frontierHexes.forEach { preview ->
                    val pixel = HexGridMath.axialToPixel(preview.coordinate, hexRadius)
                    val center = Offset(origin.x + pixel.x, origin.y + pixel.y)
                    val isSelected = preview.coordinate == selectedCoord
                    val canAfford = scoutingPoints >= preview.scoutingCost

                    drawFrontierHexTile(
                        center = center,
                        radius = hexRadius * 0.94f,
                        preview = preview,
                        isSelected = isSelected,
                        canAfford = canAfford,
                        zoom = zoom,
                        textMeasurer = textMeasurer,
                    )
                }

                // Render unlocked explored hexes
                exploredHexes.forEach { hex ->
                    val pixel = HexGridMath.axialToPixel(hex.coordinate, hexRadius)
                    val center = Offset(origin.x + pixel.x, origin.y + pixel.y)
                    val isSelected = hex.coordinate == selectedCoord
                    val isActiveAdventure = hex.coordinate == activeAdventureCoord
                    val expeditionCount = expeditionCounts[hex.coordinate] ?: 0

                    drawExploredHexTile(
                        center = center,
                        radius = hexRadius * 0.94f,
                        hex = hex,
                        isSelected = isSelected,
                        isActiveAdventure = isActiveAdventure,
                        expeditionCount = expeditionCount,
                        zoom = zoom,
                        textMeasurer = textMeasurer,
                    )
                }
            }

            // Floating Map Controls (Center on Citadel, Zoom +, Zoom -)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalIconButton(
                    onClick = {
                        panOffset = Offset.Zero
                        zoom = 1f
                    },
                    modifier = Modifier.size(38.dp),
                ) {
                    Text("⌖", fontWeight = FontWeight.Bold)
                }
                FilledTonalIconButton(
                    onClick = { zoom = (zoom * 1.2f).coerceAtMost(2.2f) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Text("+", fontWeight = FontWeight.Bold)
                }
                FilledTonalIconButton(
                    onClick = { zoom = (zoom / 1.2f).coerceAtLeast(0.55f) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Text("-", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom Hex Inspector Card
        HexInspectorPanel(
            selectedExplored = exploredByCoord[selectedCoord],
            selectedFrontier = frontierByCoord[selectedCoord],
            activeAdventureCoord = activeAdventureCoord,
            expeditionCount = expeditionCounts[selectedCoord] ?: 0,
            scoutingPoints = scoutingPoints,
            isBusy = isBusy,
            onTravelHere = { coord -> onTravelToHex(coord) },
            onDispelMist = { preview -> onUnlockFrontierHex(preview) },
        )
    }
}

private fun DrawScope.drawExploredHexTile(
    center: Offset,
    radius: Float,
    hex: ExploredHex,
    isSelected: Boolean,
    isActiveAdventure: Boolean,
    expeditionCount: Int,
    zoom: Float,
    textMeasurer: TextMeasurer,
) {
    val path = buildHexPath(center, radius)
    val (fillTop, fillBottom, borderAccent) = hex.biome.mapColors()

    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(fillTop, fillBottom),
            startY = center.y - radius,
            endY = center.y + radius,
        ),
    )

    val borderColor = when {
        isSelected -> KinhearthPalette.Parchment
        isActiveAdventure -> KinhearthPalette.HearthAmber
        hex.isCitadel -> KinhearthPalette.HearthAmber.copy(alpha = 0.85f)
        else -> borderAccent.copy(alpha = 0.65f)
    }
    val borderWidth = when {
        isSelected -> 5f
        isActiveAdventure -> 4f
        else -> 2.2f
    }
    drawPath(
        path = path,
        color = borderColor,
        style = Stroke(width = borderWidth),
    )

    // Biome icon & Tier label
    val glyph = hex.biome.glyph()
    val glyphResult = textMeasurer.measure(
        text = glyph,
        style = TextStyle(fontSize = (20f * zoom).coerceIn(12f, 28f).sp),
    )
    drawText(
        textLayoutResult = glyphResult,
        topLeft = Offset(
            center.x - glyphResult.size.width / 2f,
            center.y - glyphResult.size.height * 0.85f,
        ),
    )

    val badgeLabel = if (hex.isCitadel) "CITADEL" else "T${hex.tier}"
    val labelResult = textMeasurer.measure(
        text = badgeLabel,
        style = TextStyle(
            color = KinhearthPalette.Parchment,
            fontSize = (11f * zoom).coerceIn(8f, 15f).sp,
            fontWeight = FontWeight.ExtraBold,
        ),
    )
    drawText(
        textLayoutResult = labelResult,
        topLeft = Offset(
            center.x - labelResult.size.width / 2f,
            center.y + 4f * zoom,
        ),
    )

    // Active Player Marker
    if (isActiveAdventure) {
        drawCircle(
            color = KinhearthPalette.HearthAmber,
            radius = 8f * zoom,
            center = Offset(center.x - radius * 0.42f, center.y - radius * 0.42f),
        )
        drawCircle(
            color = Color(0xFF1B1200),
            radius = 3.5f * zoom,
            center = Offset(center.x - radius * 0.42f, center.y - radius * 0.42f),
        )
    }

    // Active Expedition Pip
    if (expeditionCount > 0) {
        drawCircle(
            color = KinhearthPalette.SunberryCoral,
            radius = 7.5f * zoom,
            center = Offset(center.x + radius * 0.42f, center.y - radius * 0.42f),
        )
    }

    // 3-Star Hex Mastery Badge (1★ / 2★ / 3★)
    val masteryStars = hex.effectiveMasteryStars
    if (masteryStars > 0 && !hex.isCitadel) {
        val starResult = textMeasurer.measure(
            text = HexMasteryRules.starBadgeText(masteryStars),
            style = TextStyle(
                color = KinhearthPalette.HearthAmber,
                fontSize = (11f * zoom).coerceIn(8f, 15f).sp,
                fontWeight = FontWeight.ExtraBold,
            ),
        )
        drawText(
            textLayoutResult = starResult,
            topLeft = Offset(
                center.x - starResult.size.width / 2f,
                center.y + 19f * zoom,
            ),
        )
    }
}

private fun DrawScope.drawFrontierHexTile(
    center: Offset,
    radius: Float,
    preview: FrontierHexPreview,
    isSelected: Boolean,
    canAfford: Boolean,
    zoom: Float,
    textMeasurer: TextMeasurer,
) {
    val path = buildHexPath(center, radius)
    drawPath(
        path = path,
        color = if (canAfford) Color(0xFF1F3036) else Color(0xFF161F23),
    )

    val strokeColor = when {
        isSelected -> KinhearthPalette.Parchment
        canAfford -> KinhearthPalette.MossGreen.copy(alpha = 0.75f)
        else -> KinhearthPalette.MutedSage.copy(alpha = 0.35f)
    }
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(
            width = if (isSelected) 4.5f else 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
        ),
    )

    val costShort = formatShortScoutingCost(preview.scoutingCost)
    val mistResult = textMeasurer.measure(
        text = "🌫️ T${preview.tier}",
        style = TextStyle(
            color = KinhearthPalette.MutedSage,
            fontSize = (12f * zoom).coerceIn(8f, 16f).sp,
            fontWeight = FontWeight.SemiBold,
        ),
    )
    drawText(
        textLayoutResult = mistResult,
        topLeft = Offset(
            center.x - mistResult.size.width / 2f,
            center.y - mistResult.size.height * 0.85f,
        ),
    )

    val costResult = textMeasurer.measure(
        text = costShort,
        style = TextStyle(
            color = if (canAfford) KinhearthPalette.MossGreen else KinhearthPalette.ErrorCrimson,
            fontSize = (11f * zoom).coerceIn(8f, 15f).sp,
            fontWeight = FontWeight.Bold,
        ),
    )
    drawText(
        textLayoutResult = costResult,
        topLeft = Offset(
            center.x - costResult.size.width / 2f,
            center.y + 4f * zoom,
        ),
    )
}

private fun buildHexPath(center: Offset, radius: Float): Path {
    val vertices = HexGridMath.hexVertices(
        center = com.aimfirststudios.walkrpg.domain.engine.HexPoint(center.x, center.y),
        radius = radius,
    )
    return Path().apply {
        val first = vertices.first()
        moveTo(first.x, first.y)
        for (i in 1 until vertices.size) {
            lineTo(vertices[i].x, vertices[i].y)
        }
        close()
    }
}

private fun HexBiome.mapColors(): Triple<Color, Color, Color> = when (this) {
    HexBiome.CITADEL -> Triple(Color(0xFF5D4219), Color(0xFF3A280B), KinhearthPalette.HearthAmber)
    HexBiome.WHISPERING_WOODS -> Triple(Color(0xFF235337), Color(0xFF153422), KinhearthPalette.MossGreen)
    HexBiome.MOSSY_QUARRY -> Triple(Color(0xFF3A4D59), Color(0xFF24313A), KinhearthPalette.QuarrySlate)
    HexBiome.MISTY_BOG -> Triple(Color(0xFF344C3D), Color(0xFF1F2F28), Color(0xFF7FD19E))
    HexBiome.CRYSTAL_CAVERN -> Triple(Color(0xFF453068), Color(0xFF281A40), Color(0xFFC59BFF))
    HexBiome.FROSTPEAK_RIDGE -> Triple(Color(0xFF2A4F6B), Color(0xFF183145), Color(0xFF8BE0FF))
    HexBiome.EMBER_CALDERA -> Triple(Color(0xFF5E241B), Color(0xFF34110C), Color(0xFFFF7B3A))
    HexBiome.ASTRAL_SANCTUM -> Triple(Color(0xFF3B2466), Color(0xFF1E1138), Color(0xFFD2A3FF))
}

private fun HexBiome.glyph(): String = when (this) {
    HexBiome.CITADEL -> "🏰"
    HexBiome.WHISPERING_WOODS -> "🌲"
    HexBiome.MOSSY_QUARRY -> "🪨"
    HexBiome.MISTY_BOG -> "🌿"
    HexBiome.CRYSTAL_CAVERN -> "💎"
    HexBiome.FROSTPEAK_RIDGE -> "❄️"
    HexBiome.EMBER_CALDERA -> "🌋"
    HexBiome.ASTRAL_SANCTUM -> "✨"
}

private fun formatShortScoutingCost(cost: Long): String =
    if (cost >= 1_000L) "${cost / 1_000L}k pts" else "$cost pts"

@Composable
private fun HexInspectorPanel(
    selectedExplored: ExploredHex?,
    selectedFrontier: FrontierHexPreview?,
    activeAdventureCoord: HexCoordinate,
    expeditionCount: Int,
    scoutingPoints: Long,
    isBusy: Boolean,
    onTravelHere: (HexCoordinate) -> Unit,
    onDispelMist: (FrontierHexPreview) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, KinhearthPalette.CardElevated),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                selectedExplored != null -> {
                    val isHere = selectedExplored.coordinate == activeAdventureCoord
                    val lootMult = WorldMapGenerator.tierLootMultiplier(selectedExplored.tier)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedExplored.biome.glyph()} ${selectedExplored.displayTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = KinhearthPalette.Parchment,
                            )
                            Text(
                                text = "Coords ${selectedExplored.coordinate.label()} • Tier ${selectedExplored.tier} Biome",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinhearthPalette.MutedSage,
                            )
                        }
                        if (isHere) {
                            Surface(
                                color = KinhearthPalette.HearthAmberDark,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = "Walking Here",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = KinhearthPalette.HearthAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = selectedExplored.biome.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinhearthPalette.Parchment,
                    )

                    if (!selectedExplored.isCitadel) {
                        val favored = selectedExplored.biome.favoredElement
                        val expTag = if (expeditionCount > 0) " • $expeditionCount pet(s) scouting" else ""
                        val stars = selectedExplored.effectiveMasteryStars
                        val nextTarget = HexMasteryRules.nextStarThreshold(stars)
                        var previousStars by remember(selectedExplored.coordinate) { mutableIntStateOf(stars) }
                        var masteryBurstCount by remember(selectedExplored.coordinate) { mutableIntStateOf(0) }
                        LaunchedEffect(stars) {
                            if (stars > previousStars) {
                                masteryBurstCount += 1
                            }
                            previousStars = stars
                        }
                        Text(
                            text = "Loot x${formatOneDecimal(lootMult)} • Favored Pet: ${favored?.icon ?: ""} ${favored?.displayName ?: "Any"}$expTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MossGreen,
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Mastery ${HexMasteryRules.starTrackText(stars)} • ${HexMasteryRules.perkSummary(stars)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (stars > 0) KinhearthPalette.HearthAmber else KinhearthPalette.MutedSage,
                                )
                                ShimmerProgressBar(
                                    progress = HexMasteryRules.progressTowardNextStar(selectedExplored.stepsInvested),
                                    barColor = KinhearthPalette.HearthAmber,
                                    trackColor = KinhearthPalette.CardElevated,
                                    shimmerTriggerKey = masteryBurstCount,
                                    height = 6.dp,
                                )
                            }
                            FloatingLevelUpPill(
                                triggerKey = masteryBurstCount,
                                text = "+1★ Mastery!",
                                accentColor = KinhearthPalette.HearthAmber,
                                modifier = Modifier.align(Alignment.TopEnd),
                            )
                        }
                        Text(
                            text = if (nextTarget != null) {
                                "${selectedExplored.stepsInvested} / $nextTarget steps to ${stars + 1}★"
                            } else {
                                "${selectedExplored.stepsInvested} steps • Max 3★ Mastery"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                        )
                        TactileActionButton(
                            onClick = { onTravelHere(selectedExplored.coordinate) },
                            enabled = !isBusy && !isHere,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (isHere) "Currently Active Adventure Hex" else "Travel Here to Adventure")
                        }
                    } else {
                        Text(
                            text = "Tap any wild explored hex to set your walking trail, or tap a dashed mist tile to expand your Tribe's frontier.",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.HearthAmber,
                        )
                    }
                }

                selectedFrontier != null -> {
                    val canAfford = scoutingPoints >= selectedFrontier.scoutingCost
                    val favored = selectedFrontier.biome.favoredElement

                    Text(
                        text = "🌫️ Fog-Covered ${selectedFrontier.displayTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KinhearthPalette.QuarrySlate,
                    )
                    Text(
                        text = "Coords ${selectedFrontier.coordinate.label()} • Favored Pet Element: ${favored?.icon ?: ""} ${favored?.displayName ?: "Any"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                    Text(
                        text = "Unlock Cost: ${selectedFrontier.scoutingCost} Scouting Points (Tribe has $scoutingPoints)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (canAfford) KinhearthPalette.MossGreen else KinhearthPalette.ErrorCrimson,
                    )
                    TactileActionButton(
                        onClick = { onDispelMist(selectedFrontier) },
                        enabled = !isBusy && canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KinhearthPalette.MossGreen,
                            contentColor = Color(0xFF062915),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Dispel Mist (${selectedFrontier.scoutingCost} pts)")
                    }
                }
            }
        }
    }
}

private fun formatOneDecimal(value: Double): String {
    val tenths = kotlin.math.round(value * 10.0).toInt()
    return "${tenths / 10}.${tenths % 10}"
}
