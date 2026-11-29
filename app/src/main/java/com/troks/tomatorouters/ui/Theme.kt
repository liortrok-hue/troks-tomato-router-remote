package com.troks.tomatorouters.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    fun label(s: Strings) = when (this) {
        SYSTEM -> s.themeSystem
        LIGHT -> s.themeLight
        DARK -> s.themeDark
    }

    companion object {
        fun fromName(name: String?) = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

// Material 3 tonal palette built from the tomato-red seed (#E53935) with a leaf-green tertiary.
private val LightColors = lightColorScheme(
    primary = Color(0xFFAF2B22), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5), onPrimaryContainer = Color(0xFF410001),
    secondary = Color(0xFF775651), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD5), onSecondaryContainer = Color(0xFF2C1512),
    tertiary = Color(0xFF386A20), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB8F397), onTertiaryContainer = Color(0xFF042100),
    error = Color(0xFFBA1A1A), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFF8F6), onBackground = Color(0xFF231918),
    surface = Color(0xFFFFF8F6), onSurface = Color(0xFF231918),
    surfaceVariant = Color(0xFFF5DDDA), onSurfaceVariant = Color(0xFF534341),
    outline = Color(0xFF857371), outlineVariant = Color(0xFFD8C2BF),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF0EE),
    surfaceContainer = Color(0xFFFCEAE7), surfaceContainerHigh = Color(0xFFF6E4E1),
    surfaceContainerHighest = Color(0xFFF1DEDC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB4A9), onPrimary = Color(0xFF690002),
    primaryContainer = Color(0xFF8D150F), onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = Color(0xFFE7BDB6), onSecondary = Color(0xFF442925),
    secondaryContainer = Color(0xFF5D3F3B), onSecondaryContainer = Color(0xFFFFDAD5),
    tertiary = Color(0xFF9DD67D), onTertiary = Color(0xFF0B3900),
    tertiaryContainer = Color(0xFF205107), onTertiaryContainer = Color(0xFFB8F397),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1110), onBackground = Color(0xFFF1DEDC),
    surface = Color(0xFF1A1110), onSurface = Color(0xFFF1DEDC),
    surfaceVariant = Color(0xFF534341), onSurfaceVariant = Color(0xFFD8C2BF),
    outline = Color(0xFFA08C8A), outlineVariant = Color(0xFF534341),
    surfaceContainerLowest = Color(0xFF140C0B), surfaceContainerLow = Color(0xFF231918),
    surfaceContainer = Color(0xFF271D1C), surfaceContainerHigh = Color(0xFF322826),
    surfaceContainerHighest = Color(0xFF3D3231),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun TomatoTheme(
    dark: Boolean,
    dynamic: Boolean,
    textScale: Float = 1f,
    palette: ColorPalette = ColorPalette.TOMATO,
    content: @Composable () -> Unit,
) {
    val ctx = LocalContext.current
    val scheme: ColorScheme = when {
        dynamic && dynamicColorSupported -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        palette != ColorPalette.TOMATO -> remember(palette, dark) { toneScheme(palette, dark) }
        dark -> DarkColors
        else -> LightColors
    }
    val typography = remember(textScale) { scaledTypography(textScale) }
    val blend = remember(palette, dark, dynamic) { if (dynamic && dynamicColorSupported) null else paletteBlend(palette, dark) }
    MaterialTheme(colorScheme = scheme, shapes = AppShapes, typography = typography) {
        CompositionLocalProvider(LocalPaletteBlend provides blend, content = content)
    }
}

/**
 * Material typography with every text style enlarged by [scale] (in-app "Text size" setting).
 * Done through the theme rather than LocalDensity so it also reaches dialogs and bottom sheets,
 * and it stacks on top of the system font size because the sizes stay in sp.
 */
private fun scaledTypography(scale: Float): Typography {
    val base = Typography()
    if (scale == 1f) return base
    fun TextStyle.x() = copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
    return Typography(
        displayLarge = base.displayLarge.x(), displayMedium = base.displayMedium.x(), displaySmall = base.displaySmall.x(),
        headlineLarge = base.headlineLarge.x(), headlineMedium = base.headlineMedium.x(), headlineSmall = base.headlineSmall.x(),
        titleLarge = base.titleLarge.x(), titleMedium = base.titleMedium.x(), titleSmall = base.titleSmall.x(),
        bodyLarge = base.bodyLarge.x(), bodyMedium = base.bodyMedium.x(), bodySmall = base.bodySmall.x(),
        labelLarge = base.labelLarge.x(), labelMedium = base.labelMedium.x(), labelSmall = base.labelSmall.x(),
    )
}

/** Status color for "good" states (online, ping ok). */
val ColorScheme.success: Color
    get() = tertiary

/**
 * Shape for a segmented button that is correct in both LTR and RTL:
 * corners are rounded by the segment's on-screen position, not its index.
 */
@Composable
fun segmentShape(index: Int, count: Int): Shape {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val visual = if (rtl) count - 1 - index else index
    return when {
        count == 1 -> RoundedCornerShape(50)
        visual == 0 -> AbsoluteRoundedCornerShape(topLeftPercent = 50, bottomLeftPercent = 50)
        visual == count - 1 -> AbsoluteRoundedCornerShape(topRightPercent = 50, bottomRightPercent = 50)
        else -> RectangleShape
    }
}

/** Icon inside a tonal circle, used as a leading visual in cards and lists. */
@Composable
fun IconBadge(
    icon: ImageVector,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    size: Dp = 40.dp,
) {
    Box(
        Modifier.size(size).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    IconBadge(icon, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

/** Keeps [s] (a MAC address, "1 → 254") left-to-right inside Hebrew and Arabic text. */
fun ltr(s: String) = "\u2066$s\u2069"

/**
 * Label on the start side, value on the end side. When both don't fit on one line
 * (very large fonts, long values) the value moves to its own line under the label,
 * instead of being squeezed into a one-character-wide column.
 */
@Composable
fun InfoRow(label: String, value: String) {
    val gap = 16.dp
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // first-strong isolate: "106 / 249 MB" stays left-to-right inside Hebrew/Arabic layouts,
            // while Hebrew/Arabic values keep their own direction
            Text(
                "⁨" + value.ifBlank { "—" } + "⁩",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
            )
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gapPx = gap.roundToPx()
        val labelNatural = measurables[0].maxIntrinsicWidth(Int.MAX_VALUE)
        val valueNatural = measurables[1].maxIntrinsicWidth(Int.MAX_VALUE)
        when {
            // one line: label at start, value at end
            labelNatural + gapPx + valueNatural <= width || valueNatural <= width / 2 -> {
                val v = measurables[1].measure(loose)
                // a short value keeps its place; the label wraps if it must
                val l = measurables[0].measure(loose.copy(maxWidth = (width - gapPx - v.width).coerceAtLeast(0)))
                layout(width, maxOf(l.height, v.height)) {
                    l.placeRelative(0, 0)
                    v.placeRelative(width - v.width, 0)
                }
            }
            // long value: label on its own line, value below it at the end side
            else -> {
                val l = measurables[0].measure(loose)
                val v = measurables[1].measure(loose)
                layout(width, l.height + v.height) {
                    l.placeRelative(0, 0)
                    v.placeRelative(width - v.width, l.height)
                }
            }
        }
    }
}

@Composable
fun LoadingBox() {
    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun ErrorBox(error: Throwable, onRetry: () -> Unit) {
    val s = LocalStrings.current
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(12.dp))
            Text(
                friendlyError(error, s),
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(onClick = onRetry) { Text(s.retry) }
        }
    }
}
