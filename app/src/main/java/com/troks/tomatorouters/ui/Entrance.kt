package com.troks.tomatorouters.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Until when (SystemClock.uptimeMillis) parts of the router's screen rise into place as they first
 * appear: set for a few seconds right after Connect, so the header, the Overview cards (even when
 * they arrive a moment later, once the router answers) and the tab bar come in one after another.
 * 0 = never (tab switches and everything later just appear).
 */
val LocalEntranceUntil = compositionLocalOf { 0L }

/** Material 3 "emphasized decelerate" easing, for things entering the screen. */
val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * Rises (or, with [fromTop], drops) into place and fades in, [index] steps after the first one;
 * only within the entrance window above, otherwise it does nothing.
 */
fun Modifier.riseIn(index: Int, fromTop: Boolean = false): Modifier = composed {
    val until = LocalEntranceUntil.current
    val animate = remember { SystemClock.uptimeMillis() < until }
    if (!animate) return@composed this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 80L)
        p.animateTo(1f, tween(450, easing = EmphasizedDecelerate))
    }
    graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 48.dp.toPx() * (if (fromTop) -1f else 1f)
    }
}
