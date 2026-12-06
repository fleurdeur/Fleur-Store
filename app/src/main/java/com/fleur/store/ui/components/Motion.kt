package com.fleur.store.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** A single switch for every decorative animation in the app. */
val LocalMotionEnabled = compositionLocalOf { true }

/**
 * Fades and lifts an item as it is composed, which gives lists a gentle
 * scroll-in reveal without moving layout or delaying input.
 */
@Composable
fun Modifier.revealOnScroll(index: Int = 0, distance: Dp = 16.dp): Modifier {
    val enabled = LocalMotionEnabled.current
    var shown by remember(enabled) { mutableStateOf(!enabled) }
    LaunchedEffect(enabled, index) {
        if (enabled && !shown) {
            delay(24L + index.coerceIn(0, 8) * 30L)
            shown = true
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "reveal",
    )
    if (!enabled) return this
    return graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * distance.toPx()
        scaleX = 0.985f + progress * 0.015f
        scaleY = 0.985f + progress * 0.015f
    }
}

/**
 * A very slow vertical drift for one or two decorative elements. Reading the
 * animated value inside graphicsLayer keeps it off the recomposition path;
 * low-end devices only redraw a layer instead of rebuilding the tree.
 */
@Composable
fun Modifier.softFloat(amplitude: Dp = 3.dp, periodMs: Int = 5_200): Modifier {
    if (!LocalMotionEnabled.current) return this
    val transition = rememberInfiniteTransition(label = "softFloat")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing)),
        label = "softFloatPhase",
    )
    return graphicsLayer { translationY = sin(phase.value) * amplitude.toPx() }
}

@Composable
fun Modifier.softSway(degrees: Float = 3f, periodMs: Int = 4_200): Modifier {
    if (!LocalMotionEnabled.current) return this
    val transition = rememberInfiniteTransition(label = "softSway")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing)),
        label = "softSwayPhase",
    )
    return graphicsLayer { rotationZ = sin(phase.value) * degrees }
}