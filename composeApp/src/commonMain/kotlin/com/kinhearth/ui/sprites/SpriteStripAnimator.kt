package com.kinhearth.ui.sprites

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.imageResource

/**
 * Smoothly steps through frames `0 until spec.frameCount` using [rememberInfiniteTransition].
 */
@Composable
fun rememberSpriteFrameIndex(spec: SpriteSpec): Int {
    if (spec.frameCount <= 1 || spec.fps <= 0 || spec.totalCycleDurationMillis <= 0) {
        return 0
    }
    val transition = rememberInfiniteTransition(label = "sprite_${spec.resourceKey}")
    val frameProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = spec.frameCount.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = spec.totalCycleDurationMillis,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "frame_${spec.resourceKey}",
    )
    return frameProgress.toInt().coerceIn(0, spec.frameCount - 1)
}

/**
 * Loads the [ImageBitmap] for [resourceKey] if registered in [SpriteRegistry], or returns `null`.
 */
@Composable
fun rememberSpriteImageBitmap(resourceKey: String): ImageBitmap? {
    val drawable = SpriteRegistry.drawableOrNull(resourceKey) ?: return null
    return imageResource(drawable)
}

/**
 * Pre-loads all registered sprite strips referenced by [specs] for use inside [Canvas] scenes.
 */
@Composable
fun rememberSpriteBitmaps(specs: Collection<SpriteSpec>): Map<String, ImageBitmap> {
    val keys = specs
        .asSequence()
        .map { it.resourceKey }
        .filter { SpriteRegistry.hasAsset(it) }
        .distinct()
        .sorted()
        .toList()

    if (keys.isEmpty()) return emptyMap()

    return buildMap(keys.size) {
        for (resourceKey in keys) {
            val drawable = SpriteRegistry.drawableOrNull(resourceKey) ?: continue
            val bitmap = key(resourceKey) { imageResource(drawable) }
            put(resourceKey, bitmap)
        }
    }
}

/**
 * Slices and draws frame [frameIndex] of [spec] from [imageBitmap] using [FilterQuality.None]
 * (nearest-neighbor pixel scaling), or draws a clean pixel-styled placeholder when [imageBitmap]
 * is missing or not yet decoded.
 */
fun DrawScope.drawSpriteFrame(
    spec: SpriteSpec,
    imageBitmap: ImageBitmap?,
    frameIndex: Int,
    dstOffset: IntOffset,
    dstSize: IntSize,
    flipHorizontal: Boolean = false,
    alpha: Float = 1f,
    fallbackTint: Color = Color(0xFF49AD6F),
    colorFilter: ColorFilter? = null,
) {
    if (dstSize.width <= 0 || dstSize.height <= 0 || alpha <= 0f) return

    val safeFrame = ((frameIndex % spec.frameCount) + spec.frameCount) % spec.frameCount
    // On WasmJS, imageResource can briefly emit a 1x1 placeholder bitmap before async decoding finishes.
    val isBitmapReady = imageBitmap != null &&
        imageBitmap.width >= spec.frameWidthPx &&
        imageBitmap.height >= spec.frameHeightPx

    if (!isBitmapReady) {
        drawMissingSpritePlaceholder(
            dstOffset = dstOffset,
            dstSize = dstSize,
            fallbackTint = if (colorFilter != null) Color(0xFF18241E) else fallbackTint,
            alpha = alpha,
            frameIndex = safeFrame,
            frameCount = spec.frameCount,
        )
        return
    }

    val availableFrames = (imageBitmap.width / spec.frameWidthPx).coerceAtLeast(1)
    val effectiveFrameCount = minOf(spec.frameCount, availableFrames)
    val clampedFrame = safeFrame % effectiveFrameCount
    val srcOffset = IntOffset(clampedFrame * spec.frameWidthPx, 0)
    val srcSize = IntSize(spec.frameWidthPx, spec.frameHeightPx)

    if (flipHorizontal) {
        val pivotX = dstOffset.x + dstSize.width / 2f
        val pivotY = dstOffset.y + dstSize.height / 2f
        withTransform({
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset(pivotX, pivotY))
        }) {
            drawImage(
                image = imageBitmap,
                srcOffset = srcOffset,
                srcSize = srcSize,
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = alpha,
                colorFilter = colorFilter,
                filterQuality = FilterQuality.None,
            )
        }
    } else {
        drawImage(
            image = imageBitmap,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = dstOffset,
            dstSize = dstSize,
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = FilterQuality.None,
        )
    }
}

private fun DrawScope.drawMissingSpritePlaceholder(
    dstOffset: IntOffset,
    dstSize: IntSize,
    fallbackTint: Color,
    alpha: Float,
    frameIndex: Int,
    frameCount: Int,
) {
    val x = dstOffset.x.toFloat()
    val y = dstOffset.y.toFloat()
    val w = dstSize.width.toFloat()
    val h = dstSize.height.toFloat()
    val px = (min(w, h) / 10f).coerceIn(1.5f, 4f)

    // Stepped pixel border
    drawRect(
        color = Color(0xFF0E1A14).copy(alpha = 0.85f * alpha),
        topLeft = Offset(x + px, y),
        size = Size((w - px * 2f).coerceAtLeast(1f), h),
    )
    drawRect(
        color = Color(0xFF0E1A14).copy(alpha = 0.85f * alpha),
        topLeft = Offset(x, y + px),
        size = Size(w, (h - px * 2f).coerceAtLeast(1f)),
    )

    // Inner tinted pixel badge body
    val innerW = (w - px * 2f).coerceAtLeast(1f)
    val innerH = (h - px * 2f).coerceAtLeast(1f)
    drawRect(
        color = fallbackTint.copy(alpha = 0.34f * alpha),
        topLeft = Offset(x + px, y + px),
        size = Size(innerW, innerH),
    )

    // Top-left bevel highlight
    drawRect(
        color = fallbackTint.copy(alpha = 0.68f * alpha),
        topLeft = Offset(x + px, y + px),
        size = Size(innerW, px),
    )
    drawRect(
        color = fallbackTint.copy(alpha = 0.68f * alpha),
        topLeft = Offset(x + px, y + px),
        size = Size(px, innerH),
    )

    // Subtle animated pixel pip at the bottom edge so fallback frames still feel alive
    if (frameCount > 1 && innerW >= px * 4f && innerH >= px * 4f) {
        val pipSize = px * 1.4f
        val pipX = x + px * 2f + ((innerW - px * 4f - pipSize) * (frameIndex.toFloat() / (frameCount - 1).coerceAtLeast(1)))
        val pipY = y + h - px * 2.5f
        drawRect(
            color = Color(0xFFFFE599).copy(alpha = 0.78f * alpha),
            topLeft = Offset(pipX, pipY),
            size = Size(pipSize, pipSize),
        )
    }
}

/**
 * Reusable composable that animates a horizontal PNG sprite strip described by [spec]
 * with nearest-neighbor pixel fidelity (`FilterQuality.None`) and safe missing-asset fallback.
 */
@Composable
fun SpriteStripAnimator(
    spec: SpriteSpec,
    modifier: Modifier = Modifier,
    flipHorizontal: Boolean = false,
    alpha: Float = 1f,
    fallbackTint: Color = Color(0xFF49AD6F),
    fallbackBadgeText: String? = null,
    colorFilter: ColorFilter? = null,
    contentDescription: String? = null,
) {
    val imageBitmap = rememberSpriteImageBitmap(spec.resourceKey)
    val frameIndex = rememberSpriteFrameIndex(spec)
    val hasLiveBitmap = imageBitmap != null &&
        imageBitmap.width >= spec.frameWidthPx &&
        imageBitmap.height >= spec.frameHeightPx

    val semanticsModifier = if (!contentDescription.isNullOrBlank()) {
        Modifier.semantics { semanticsContentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier.then(semanticsModifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas

            val aspect = spec.frameWidthPx.toFloat() / spec.frameHeightPx.toFloat()
            val targetWidth: Float
            val targetHeight: Float
            if (size.width / size.height > aspect) {
                targetHeight = size.height
                targetWidth = targetHeight * aspect
            } else {
                targetWidth = size.width
                targetHeight = targetWidth / aspect
            }

            val dstW = targetWidth.roundToInt().coerceAtLeast(1)
            val dstH = targetHeight.roundToInt().coerceAtLeast(1)
            val dstX = ((size.width - dstW) * 0.5f).roundToInt()
            val dstY = ((size.height - dstH) * 0.5f).roundToInt()

            drawSpriteFrame(
                spec = spec,
                imageBitmap = imageBitmap,
                frameIndex = frameIndex,
                dstOffset = IntOffset(dstX, dstY),
                dstSize = IntSize(dstW, dstH),
                flipHorizontal = flipHorizontal,
                alpha = alpha,
                fallbackTint = fallbackTint,
                colorFilter = colorFilter,
            )
        }

        if (!hasLiveBitmap && !fallbackBadgeText.isNullOrBlank()) {
            Text(
                text = fallbackBadgeText,
                color = Color(0xFFF6F4EC),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

/**
 * Convenience overload accepting any domain catalog definition or entity implementing [HasSprite].
 */
@Composable
fun SpriteStripAnimator(
    entity: HasSprite,
    modifier: Modifier = Modifier,
    flipHorizontal: Boolean = false,
    alpha: Float = 1f,
    fallbackTint: Color = Color(0xFF49AD6F),
    fallbackBadgeText: String? = null,
    colorFilter: ColorFilter? = null,
    contentDescription: String? = null,
) {
    SpriteStripAnimator(
        spec = entity.sprite,
        modifier = modifier,
        flipHorizontal = flipHorizontal,
        alpha = alpha,
        fallbackTint = fallbackTint,
        fallbackBadgeText = fallbackBadgeText,
        colorFilter = colorFilter,
        contentDescription = contentDescription,
    )
}
