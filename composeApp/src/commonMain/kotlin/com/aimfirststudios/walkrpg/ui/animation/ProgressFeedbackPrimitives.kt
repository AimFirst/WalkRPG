package com.aimfirststudios.walkrpg.ui.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aimfirststudios.walkrpg.ui.theme.KinhearthPalette
import com.kinhearth.ui.sprites.SpriteStripAnimator
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Progress bar with smooth fill interpolation and a subtle shimmer highlight sweep when [shimmerTriggerKey] increments.
 */
@Composable
fun ShimmerProgressBar(
    progress: Float,
    barColor: Color,
    trackColor: Color,
    shimmerTriggerKey: Int = 0,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
) {
    val clampedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "shimmerBarProgress",
    )
    val shimmerOffset = remember { Animatable(-0.35f) }

    LaunchedEffect(shimmerTriggerKey) {
        if (shimmerTriggerKey > 0) {
            shimmerOffset.snapTo(-0.35f)
            shimmerOffset.animateTo(
                targetValue = 1.35f,
                animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2f))
            .background(trackColor),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillWidth = (size.width * clampedProgress).coerceIn(0f, size.width)
            if (fillWidth > 0f) {
                drawRect(
                    color = barColor,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                )
                val sweepPos = shimmerOffset.value
                if (shimmerTriggerKey > 0 && sweepPos in -0.34f..1.34f) {
                    val bandWidth = (size.width * 0.24f).coerceAtLeast(24f)
                    val bandStart = sweepPos * fillWidth - bandWidth * 0.5f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.55f),
                                KinhearthPalette.HearthAmber.copy(alpha = 0.45f),
                                Color.Transparent,
                            ),
                            startX = bandStart,
                            endX = bandStart + bandWidth,
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillWidth, size.height),
                    )
                }
            }
        }
    }
}

/**
 * Floating `+1 Level` pill that pops in, rises gently, and fades out when [triggerKey] increments.
 */
@Composable
fun FloatingLevelUpPill(
    triggerKey: Int,
    text: String = "+1 Level",
    accentColor: Color = KinhearthPalette.HearthAmber,
    modifier: Modifier = Modifier,
) {
    val anim = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            anim.snapTo(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
            )
        }
    }

    val p = anim.value
    if (triggerKey <= 0 || p <= 0f || p >= 1f) return

    val alpha = when {
        p < 0.15f -> (p / 0.15f).coerceIn(0f, 1f)
        p > 0.72f -> (1f - (p - 0.72f) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    val scale = if (p < 0.18f) 0.75f + (p / 0.18f) * 0.30f else 1.05f - ((p - 0.18f) * 0.05f)
    val risePx = with(LocalDensity.current) { (-22.dp).toPx() * p }

    Surface(
        color = KinhearthPalette.DeepForestBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accentColor),
        modifier = modifier.graphicsLayer {
            translationY = risePx
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/**
 * Non-blocking top slide-down Achievement / Quest Complete banner with icon spring bounce,
 * 2.5s auto-dismiss, and swipe-up dismissal.
 */
@Composable
fun AchievementQuestBannerHost(
    banner: AchievementQuestBannerEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragOffsetY by remember(banner?.bannerId) { mutableFloatStateOf(0f) }
    val iconScale = remember(banner?.bannerId) { Animatable(0.55f) }
    val haptics = rememberPlatformHaptics()
    val dismissThresholdPx = with(LocalDensity.current) { (-28.dp).toPx() }

    LaunchedEffect(banner?.bannerId) {
        val active = banner ?: return@LaunchedEffect
        dragOffsetY = 0f
        haptics.tick()
        iconScale.snapTo(0.55f)
        iconScale.animateTo(
            targetValue = 1.15f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
        iconScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
        delay(2_500L)
        if (banner.bannerId == active.bannerId) {
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = banner != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(180)),
        ) {
            val active = banner ?: return@AnimatedVisibility
            val accent = when (active.kind) {
                BannerNotificationKind.ACHIEVEMENT -> KinhearthPalette.HearthAmber
                BannerNotificationKind.DAILY_QUEST -> KinhearthPalette.MossGreen
                BannerNotificationKind.TRIBE_QUEST -> KinhearthPalette.MossGreen
                BannerNotificationKind.TRAILBLAZER -> KinhearthPalette.HearthAmber
            }
            val badgeLabel = when (active.kind) {
                BannerNotificationKind.ACHIEVEMENT -> "ACHIEVEMENT"
                BannerNotificationKind.DAILY_QUEST -> "DAILY QUEST"
                BannerNotificationKind.TRIBE_QUEST -> "TRIBE QUEST"
                BannerNotificationKind.TRAILBLAZER -> "TRAILBLAZER"
            }

            Surface(
                color = KinhearthPalette.CardPine.copy(alpha = 0.97f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                    .pointerInput(active.bannerId) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY <= dismissThresholdPx) {
                                    onDismiss()
                                } else {
                                    dragOffsetY = 0f
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragOffsetY = (dragOffsetY + dragAmount).coerceAtMost(0f)
                                if (dragOffsetY <= dismissThresholdPx) {
                                    onDismiss()
                                }
                            },
                        )
                    }
                    .clickable(onClick = onDismiss),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = KinhearthPalette.CardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = iconScale.value
                                scaleY = iconScale.value
                            },
                    ) {
                        SpriteStripAnimator(
                            spec = active.sprite,
                            fallbackTint = accent,
                            fallbackBadgeText = active.fallbackBadge,
                            contentDescription = active.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(5.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                        )
                        Text(
                            text = active.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KinhearthPalette.Parchment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = active.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = KinhearthPalette.MutedSage,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = "▲",
                        style = MaterialTheme.typography.labelSmall,
                        color = KinhearthPalette.MutedSage,
                    )
                }
            }
        }
    }
}
