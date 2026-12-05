package com.aimfirststudios.walkrpg.ui.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

/**
 * Smoothly animates integer transitions (step counts, stamina, HP, levels) using [animateIntAsState].
 */
@Composable
fun AnimatedCounterText(
    targetValue: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    formatter: (Int) -> String = { it.toString() },
    durationMillis: Int = 420,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val animatedValue by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = "animatedCounter",
    )
    Text(
        text = "$prefix${formatter(animatedValue)}$suffix",
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
    )
}

/**
 * Long-backed counter helper that delegates to [AnimatedCounterText] for all values inside [Int] range.
 */
@Composable
fun AnimatedLongCounterText(
    targetValue: Long,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    formatter: (Long) -> String = { it.toString() },
    durationMillis: Int = 420,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    if (targetValue in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
        AnimatedCounterText(
            targetValue = targetValue.toInt(),
            modifier = modifier,
            prefix = prefix,
            suffix = suffix,
            formatter = { intVal -> formatter(intVal.toLong()) },
            durationMillis = durationMillis,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
        )
    } else {
        Text(
            text = "$prefix${formatter(targetValue)}$suffix",
            modifier = modifier,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
        )
    }
}
