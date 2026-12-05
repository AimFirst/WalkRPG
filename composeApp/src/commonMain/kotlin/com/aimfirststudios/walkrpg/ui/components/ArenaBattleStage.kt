package com.aimfirststudios.walkrpg.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aimfirststudios.walkrpg.ui.animation.AnimatedCounterText
import com.aimfirststudios.walkrpg.ui.animation.TactileOutlinedActionButton
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.domain.combat.ArenaSkirmishResolution
import com.kinhearth.domain.combat.CombatActor
import com.kinhearth.domain.combat.CombatTurnEvent
import com.kinhearth.domain.combat.DamagePopupKind
import com.kinhearth.ui.sprites.AdventureSprites
import com.kinhearth.ui.sprites.HeroAnimationState
import com.kinhearth.ui.sprites.drawSpriteFrame
import com.kinhearth.ui.sprites.rememberSpriteBitmaps
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun ArenaBattleStage(
    resolution: ArenaSkirmishResolution,
    canFightAgain: Boolean,
    isBusy: Boolean,
    onFightAgain: () -> Unit,
    onDismiss: () -> Unit,
    onSkirmishPlaybackFinished: (ArenaSkirmishResolution) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var speedMultiplier by remember(resolution.skirmishId) { mutableIntStateOf(1) }
    var isSkipped by remember(resolution.skirmishId) { mutableStateOf(false) }
    var currentTurnIndex by remember(resolution.skirmishId) { mutableIntStateOf(-1) }
    var beatProgress by remember(resolution.skirmishId) { mutableFloatStateOf(0f) }
    var isFinished by remember(resolution.skirmishId) { mutableStateOf(resolution.turns.isEmpty()) }
    val latestOnPlaybackFinished by rememberUpdatedState(onSkirmishPlaybackFinished)

    LaunchedEffect(resolution.skirmishId, isFinished) {
        if (isFinished) {
            latestOnPlaybackFinished(resolution)
        }
    }

    val totalTurns = resolution.turns.size
    val baseBeatMillis = remember(resolution.skirmishId) {
        (8_000L / totalTurns.coerceAtLeast(1)).coerceIn(450L, 1_100L)
    }

    LaunchedEffect(resolution.skirmishId, isSkipped) {
        if (isSkipped || resolution.turns.isEmpty()) {
            currentTurnIndex = totalTurns - 1
            beatProgress = 1f
            isFinished = true
            return@LaunchedEffect
        }
        isFinished = false
        currentTurnIndex = -1
        delay(250L)

        for (idx in resolution.turns.indices) {
            if (isSkipped) break
            currentTurnIndex = idx
            val beatNanos = (baseBeatMillis / speedMultiplier.coerceAtLeast(1)) * 1_000_000L
            val startNanos = withFrameNanos { it }
            while (!isSkipped) {
                val frac = withFrameNanos { nowNanos ->
                    ((nowNanos - startNanos).toDouble() / beatNanos.toDouble()).toFloat().coerceIn(0f, 1f)
                }
                beatProgress = frac
                if (frac >= 1f) break
            }
        }
        currentTurnIndex = totalTurns - 1
        beatProgress = 1f
        isFinished = true
    }

    var elapsedSeconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { nowNanos ->
                elapsedSeconds = ((nowNanos - startNanos) / 1_000_000_000.0).toFloat()
            }
        }
    }

    val activeTurn: CombatTurnEvent? = if (currentTurnIndex in resolution.turns.indices) {
        resolution.turns[currentTurnIndex]
    } else {
        null
    }

    val displayedHeroHp = when {
        isFinished -> resolution.heroRemainingHp
        activeTurn != null && beatProgress >= 0.45f -> activeTurn.heroHpAfter
        currentTurnIndex > 0 -> resolution.turns[currentTurnIndex - 1].heroHpAfter
        else -> resolution.combatant.heroMaxHp
    }
    val displayedEnemyHp = when {
        isFinished -> resolution.enemyRemainingHp
        activeTurn != null && beatProgress >= 0.45f -> activeTurn.enemyHpAfter
        currentTurnIndex > 0 -> resolution.turns[currentTurnIndex - 1].enemyHpAfter
        else -> resolution.enemyStartingHp
    }

    val heroHpFraction by animateFloatAsState(
        targetValue = (displayedHeroHp.toFloat() / resolution.combatant.heroMaxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "heroHp",
    )
    val enemyHpFraction by animateFloatAsState(
        targetValue = (displayedEnemyHp.toFloat() / resolution.enemyMaxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "enemyHp",
    )

    val heroSpriteSet = remember(resolution.heroBodyType) {
        AdventureSprites.heroFor(resolution.heroBodyType)
    }
    val heroAccentColor = remember(resolution.heroAccentHex) {
        parseHexColor(resolution.heroAccentHex)
    }
    val specs = remember(resolution.skirmishId) {
        buildList {
            add(heroSpriteSet.idle)
            add(heroSpriteSet.act)
            add(resolution.targetSpriteSpec)
            resolution.partnerPetSpriteSpec?.let { add(it) }
        }
    }
    val bitmaps = rememberSpriteBitmaps(specs)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, KinhearthPalette.HearthAmber.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header: Turn Counter + 1x/2x + Skip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val shownTurn = (currentTurnIndex + 1).coerceIn(0, totalTurns)
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = if (isFinished) "Skirmish Complete" else "Turn $shownTurn / $totalTurns",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.HearthAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = speedMultiplier == 2,
                            onClick = { speedMultiplier = if (speedMultiplier == 1) 2 else 1 },
                            enabled = !isFinished,
                            label = { Text(if (speedMultiplier == 2) "2x Speed" else "1x Speed") },
                        )
                        TactileOutlinedActionButton(
                            onClick = { isSkipped = true },
                            enabled = !isFinished,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Skip", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Live Side-by-Side HP Bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CombatantHpColumn(
                        name = "Hero (100% Start)",
                        currentHp = displayedHeroHp,
                        maxHp = resolution.combatant.heroMaxHp,
                        fraction = heroHpFraction,
                        barColor = KinhearthPalette.MossGreen,
                        modifier = Modifier.weight(1f),
                    )
                    CombatantHpColumn(
                        name = resolution.targetTitle,
                        currentHp = displayedEnemyHp,
                        maxHp = resolution.enemyMaxHp,
                        fraction = enemyHpFraction,
                        barColor = KinhearthPalette.SunberryCoral,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Side-by-Side Sprite Battle Stage
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF1A2421), Color(0xFF28382F))
                            )
                        ),
                ) {
                    val stageWidthDp = maxWidth
                    val isHeroTurn = !isFinished && activeTurn?.actor == CombatActor.HERO
                    val isEnemyTurn = !isFinished && activeTurn?.actor == CombatActor.ENEMY
                    val impactWindow = !isFinished && beatProgress in 0.42f..0.72f

                    val heroLungePx = if (isHeroTurn) {
                        sin(beatProgress * PI).toFloat() * 18f
                    } else if (isEnemyTurn && impactWindow) {
                        -sin(((beatProgress - 0.42f) / 0.30f) * PI).toFloat() * 6f
                    } else {
                        0f
                    }

                    val enemyLungePx = if (isEnemyTurn) {
                        -sin(beatProgress * PI).toFloat() * 18f
                    } else if (isHeroTurn && impactWindow) {
                        sin(((beatProgress - 0.42f) / 0.30f) * PI).toFloat() * 6f
                    } else {
                        0f
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val groundY = size.height * 0.82f
                        drawRect(
                            color = Color(0xFF1B2B22),
                            topLeft = Offset(0f, groundY - 8f),
                            size = Size(size.width, size.height - groundY + 8f),
                        )

                        // Partner Pet behind Hero
                        val partnerSpec = resolution.partnerPetSpriteSpec
                        if (partnerSpec != null) {
                            val petCenterX = size.width * 0.14f + heroLungePx * 0.5f
                            val petSize = 38.dp.toPx().roundToInt().coerceAtLeast(1)
                            drawOval(
                                color = Color.Black.copy(alpha = 0.28f),
                                topLeft = Offset(petCenterX - 14f, groundY - 3f),
                                size = Size(28f, 7f),
                            )
                            drawSpriteFrame(
                                spec = partnerSpec,
                                imageBitmap = bitmaps[partnerSpec.resourceKey],
                                frameIndex = partnerSpec.frameIndexAt(elapsedSeconds),
                                dstOffset = IntOffset(
                                    x = (petCenterX - petSize * 0.5f).roundToInt(),
                                    y = (groundY - petSize).roundToInt(),
                                ),
                                dstSize = IntSize(petSize, petSize),
                                fallbackTint = KinhearthPalette.MossGreen,
                            )
                        }

                        // Hero Sprite
                        val heroCenterX = size.width * 0.28f + heroLungePx
                        val heroSize = 52.dp.toPx().roundToInt().coerceAtLeast(1)
                        val heroSpec = if (isHeroTurn && beatProgress < 0.7f) heroSpriteSet.act else heroSpriteSet.idle
                        drawOval(
                            color = heroAccentColor.copy(alpha = 0.5f),
                            topLeft = Offset(heroCenterX - 18f, groundY - 4f),
                            size = Size(36f, 8f),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                        drawSpriteFrame(
                            spec = heroSpec,
                            imageBitmap = bitmaps[heroSpec.resourceKey],
                            frameIndex = heroSpec.frameIndexAt(elapsedSeconds),
                            dstOffset = IntOffset(
                                x = (heroCenterX - heroSize * 0.5f).roundToInt(),
                                y = (groundY - heroSize).roundToInt(),
                            ),
                            dstSize = IntSize(heroSize, heroSize),
                            fallbackTint = heroAccentColor,
                        )
                        if (isEnemyTurn && impactWindow) {
                            drawCircle(
                                color = KinhearthPalette.SunberryCoral.copy(alpha = 0.32f),
                                radius = heroSize * 0.5f,
                                center = Offset(heroCenterX, groundY - heroSize * 0.5f),
                            )
                        }

                        // Enemy / Apex Warden Sprite
                        val enemyCenterX = size.width * 0.74f + enemyLungePx
                        val enemySize = if (resolution.targetSpriteSpec.frameWidthPx >= 48) {
                            66.dp.toPx().roundToInt().coerceAtLeast(1)
                        } else {
                            52.dp.toPx().roundToInt().coerceAtLeast(1)
                        }
                        drawOval(
                            color = Color.Black.copy(alpha = 0.30f),
                            topLeft = Offset(enemyCenterX - 22f, groundY - 3f),
                            size = Size(44f, 8f),
                        )
                        drawSpriteFrame(
                            spec = resolution.targetSpriteSpec,
                            imageBitmap = bitmaps[resolution.targetSpriteSpec.resourceKey],
                            frameIndex = resolution.targetSpriteSpec.frameIndexAt(elapsedSeconds),
                            dstOffset = IntOffset(
                                x = (enemyCenterX - enemySize * 0.5f).roundToInt(),
                                y = (groundY - enemySize).roundToInt(),
                            ),
                            dstSize = IntSize(enemySize, enemySize),
                            alpha = if (displayedEnemyHp <= 0) 0.3f else 1f,
                            fallbackTint = KinhearthPalette.SunberryCoral,
                        )
                        if (isHeroTurn && impactWindow) {
                            val flashColor = when (activeTurn.popupKind) {
                                DamagePopupKind.CRIT_GOLD -> KinhearthPalette.HearthAmber
                                DamagePopupKind.ELEMENTAL_BONUS -> Color(0xFF38BDF8)
                                else -> Color.White
                            }
                            drawCircle(
                                color = flashColor.copy(alpha = 0.35f),
                                radius = enemySize * 0.52f,
                                center = Offset(enemyCenterX, groundY - enemySize * 0.5f),
                            )
                        }
                    }

                    // Color-Coded Floating Damage Popup
                    if (!isFinished && activeTurn != null && beatProgress >= 0.42f) {
                        val rise = ((beatProgress - 0.42f) / 0.58f).coerceIn(0f, 1f)
                        val popupColor = when (activeTurn.popupKind) {
                            DamagePopupKind.NORMAL -> KinhearthPalette.Parchment
                            DamagePopupKind.CRIT_GOLD -> KinhearthPalette.HearthAmber
                            DamagePopupKind.ELEMENTAL_BONUS -> Color(0xFF38BDF8)
                            DamagePopupKind.BLOCK_MITIGATION -> Color(0xFF60A5FA)
                        }
                        val xFraction = if (activeTurn.actor == CombatActor.HERO) 0.64f else 0.16f
                        Surface(
                            color = KinhearthPalette.DeepForestBg.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, popupColor.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset {
                                    IntOffset(
                                        x = (stageWidthDp * xFraction).roundToPx(),
                                        y = (-68.dp.roundToPx()) - (rise * 26.dp.roundToPx()).roundToInt(),
                                    )
                                }
                                .graphicsLayer { alpha = (1f - rise * 0.6f).coerceIn(0f, 1f) },
                        ) {
                            Text(
                                text = activeTurn.label,
                                color = popupColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = isFinished) {
            ArenaBreakdownCard(
                resolution = resolution,
                canFightAgain = canFightAgain,
                isBusy = isBusy,
                onFightAgain = onFightAgain,
                onBackToArena = onDismiss,
            )
        }
    }
}

@Composable
private fun CombatantHpColumn(
    name: String,
    currentHp: Int,
    maxHp: Int,
    fraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = KinhearthPalette.Parchment,
            maxLines = 1,
        )
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = KinhearthPalette.CardElevated,
        )
        AnimatedCounterText(
            targetValue = currentHp,
            suffix = " / $maxHp HP",
            durationMillis = 240,
            style = MaterialTheme.typography.labelSmall,
            color = barColor,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
