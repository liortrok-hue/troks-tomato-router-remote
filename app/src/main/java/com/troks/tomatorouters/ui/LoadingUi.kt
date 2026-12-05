package com.troks.tomatorouters.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** After this long without an answer from the router, a retry button appears. */
const val RETRY_AFTER_MS = 15_000L

/** True once [RETRY_AFTER_MS] has passed since [key] last changed. */
@Composable
fun rememberStalled(key: Any?): Boolean {
    var stalled by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        stalled = false
        delay(RETRY_AFTER_MS)
        stalled = true
    }
    return stalled
}

/**
 * Loading indicator: four rounded bars that rise and fall out of step, like a level meter,
 * in the theme's primary colour.
 */
@Composable
fun MorphSpinner(size: Dp = 48.dp, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "bars")
    val levels = List(4) { i ->
        t.animateFloat(
            0.25f, 1f,
            infiniteRepeatable(
                tween(520, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
                initialStartOffset = StartOffset(i * 130),
            ),
            label = "bar$i",
        )
    }
    Canvas(modifier.size(size)) {
        val gap = this.size.width * 0.1f
        val barW = (this.size.width - gap * 3) / 4
        levels.forEachIndexed { i, level ->
            val bh = this.size.height * level.value
            drawRoundRect(
                color,
                topLeft = Offset(i * (barW + gap), this.size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2),
            )
        }
    }
}

/**
 * Retry button with a springy press: it squashes, bounces back and the icon turns once.
 */
@Composable
fun RetryPrompt(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val squash = remember { Animatable(1f) }
    val spin = remember { Animatable(0f) }
    Button(
        onClick = {
            onClick()
            scope.launch {
                launch {
                    squash.snapTo(0f)
                    squash.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMediumLow))
                }
                launch { spin.animateTo(spin.value + 360f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
            }
        },
        modifier = modifier.graphicsLayer {
            val k = squash.value
            scaleX = 1f - 0.12f * k
            scaleY = 1f + 0.10f * k
        },
    ) {
        Icon(
            Icons.Outlined.Refresh,
            null,
            Modifier.size(18.dp).graphicsLayer { rotationZ = spin.value },
        )
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}

/**
 * Loading state for a screen that reads from the router. After [RETRY_AFTER_MS] it offers
 * a retry button, when [onRetry] is given.
 */
@Composable
fun LoadingBox(onRetry: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val stalled = rememberStalled(Unit)
    Column(
        Modifier.fillMaxWidth().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MorphSpinner()
        AnimatedVisibility(visible = stalled && onRetry != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.size(16.dp))
                onRetry?.let { RetryPrompt(s.retry, it) }
            }
        }
    }
}
