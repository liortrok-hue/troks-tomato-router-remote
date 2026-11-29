package com.troks.tomatorouters.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * App color palettes, made of colors from Google's Material palette (named in the comments) and turned
 * into Material 3 schemes by [toneScheme]. [TOMATO] is the original hand-tuned scheme. The tertiary
 * (green) colors stay the same in all of them, since they mean "good / online" across the app.
 */
enum class ColorPalette(
    /** One to three colors: the main one; buttons, chips and badges; highlighted cards and the login. */
    vararg seeds: Long,
    /** A lighter main color, with dark check marks on it. */
    val bright: Boolean = false,
) {
    TOMATO(0xFFE53935), // Red 600
    OCEAN(0xFF1976D2), // Blue 700
    TEAL(0xFF009688), // Teal 500
    FOREST(0xFF388E3C), // Green 700
    VIOLET(0xFF673AB7), // Deep Purple 500
    ROSE(0xFFE91E63), // Pink 500
    ORANGE(0xFFFF9800, bright = true), // Orange 500
    SUNFLOWER(0xFFFFC107, bright = true), // Amber 500
    MINT(0xFF1DE9B6, bright = true), // Teal A400
    SKY(0xFF29B6F6, bright = true), // Light Blue 400
    LAVENDER(0xFFB39DDB, bright = true), // Deep Purple 200

    // two colors in one
    SUNSET(0xFFFF5722, 0xFFBA68C8), // Deep Orange 500, Purple 300
    LAGOON(0xFF2196F3, 0xFF26A69A), // Blue 500, Teal 400
    AURORA(0xFF009688, 0xFF9C27B0), // Teal 500, Purple 500
    BERRY(0xFFE91E63, 0xFF673AB7), // Pink 500, Deep Purple 500
    TROPIC(0xFF4CAF50, 0xFFFF9800), // Green 500, Orange 500
    GALAXY(0xFF3F51B5, 0xFFEA80FC), // Indigo 500, Purple A100
    CITRUS(0xFF8BC34A, 0xFFFDD835), // Light Green 500, Yellow 600
    FLAME(0xFFF44336, 0xFFFFC107), // Red 500, Amber 500
    GLACIER(0xFF03A9F4, 0xFF9575CD), // Light Blue 500, Deep Purple 300
    NEON(0xFFD500F9, 0xFF00E5FF), // Purple A400, Cyan A400

    // three colors in one
    SUNRISE(0xFFE91E63, 0xFFFF9800, 0xFFFDD835), // Pink 500, Orange 500, Yellow 600
    REEF(0xFF2196F3, 0xFF00BCD4, 0xFFFF7043), // Blue 500, Cyan 500, Deep Orange 400
    POLAR(0xFF43A047, 0xFF00BCD4, 0xFF673AB7), // Green 600, Cyan 500, Deep Purple 500
    CANDY(0xFFEC407A, 0xFFAB47BC, 0xFF29B6F6), // Pink 400, Purple 400, Light Blue 400
    JUNGLE(0xFF009688, 0xFF8BC34A, 0xFFFFC107), // Teal 500, Light Green 500, Amber 500
    COSMOS(0xFF3F51B5, 0xFF9C27B0, 0xFFFF5722), // Indigo 500, Purple 500, Deep Orange 500
    LAVA(0xFFF44336, 0xFFFF9800, 0xFF9C27B0), // Red 500, Orange 500, Purple 500
    PEACOCK(0xFF1E88E5, 0xFF673AB7, 0xFF26A69A), // Blue 600, Deep Purple 500, Teal 400
    FESTIVAL(0xFF03A9F4, 0xFFFFC107, 0xFFE91E63), // Light Blue 500, Amber 500, Pink 500
    PARROT(0xFF4CAF50, 0xFF2196F3, 0xFFFDD835); // Green 500, Blue 500, Yellow 600

    /** The colors, also shown on its swatch in Settings. */
    val colors: List<Color> = seeds.map { Color(it) }

    fun label(lang: AppLanguage): String = paletteNames(lang)[ordinal]

    companion object {
        fun fromName(name: String?) = entries.firstOrNull { it.name == name } ?: TOMATO
    }
}

/** A Material 3 scheme: Google's tones for every role, light and dark, from the palette's colors. */
internal fun toneScheme(p: ColorPalette, dark: Boolean): ColorScheme {
    val tones = p.colors.map { MaterialTones(it) }
    val first = tones[0]
    val a = first.chroma(40.0, 80.0) // main
    val n = first.chroma(6.0, 6.0) // neutral: pages and cards
    val nv = first.chroma(10.0, 10.0) // neutral variant: outlines, quiet text
    // without a second color, quiet shades of the main one
    val b = tones.getOrNull(1)?.chroma(36.0, 48.0) ?: if (p.bright) first.chroma(32.0, 48.0) else first.chroma(18.0, 24.0)
    val c = tones.getOrNull(2)?.chroma(36.0, 48.0) ?: a
    val several = tones.size > 1
    return if (!dark) lightColorScheme(
        primary = a.tone(if (p.bright) 45 else 40), onPrimary = Color.White,
        primaryContainer = c.tone(if (p.bright) 82 else if (tones.size > 2) 87 else 90), onPrimaryContainer = c.tone(10),
        secondary = b.tone(40), onSecondary = Color.White,
        secondaryContainer = b.tone(if (several) 87 else 90), onSecondaryContainer = b.tone(10),
        tertiary = Color(0xFF386A20), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFB8F397), onTertiaryContainer = Color(0xFF042100),
        error = Color(0xFFBA1A1A), onError = Color.White,
        errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
        background = n.tone(98), onBackground = n.tone(10),
        surface = n.tone(98), onSurface = n.tone(10),
        surfaceVariant = nv.tone(90), onSurfaceVariant = nv.tone(30),
        outline = nv.tone(50), outlineVariant = nv.tone(80),
        surfaceContainerLowest = Color.White, surfaceContainerLow = n.tone(96),
        surfaceContainer = n.tone(94), surfaceContainerHigh = n.tone(92),
        surfaceContainerHighest = n.tone(90),
    ) else darkColorScheme(
        primary = a.tone(80), onPrimary = a.tone(20),
        primaryContainer = c.tone(30), onPrimaryContainer = c.tone(90),
        secondary = b.tone(80), onSecondary = b.tone(20),
        secondaryContainer = b.tone(30), onSecondaryContainer = b.tone(90),
        tertiary = Color(0xFF9DD67D), onTertiary = Color(0xFF0B3900),
        tertiaryContainer = Color(0xFF205107), onTertiaryContainer = Color(0xFFB8F397),
        error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
        background = n.tone(6), onBackground = n.tone(90),
        surface = n.tone(6), onSurface = n.tone(90),
        surfaceVariant = nv.tone(30), onSurfaceVariant = nv.tone(80),
        outline = nv.tone(60), outlineVariant = nv.tone(30),
        surfaceContainerLowest = n.tone(4), surfaceContainerLow = n.tone(10),
        surfaceContainer = n.tone(12), surfaceContainerHigh = n.tone(17),
        surfaceContainerHighest = n.tone(22),
    )
}

/** Blends of a several-color palette's colors, behind the bars and the login header; null = plain. */
class PaletteBlend(val bars: Brush, val hero: Brush)

val LocalPaletteBlend = staticCompositionLocalOf<PaletteBlend?> { null }

internal fun paletteBlend(p: ColorPalette, dark: Boolean): PaletteBlend? {
    if (p.colors.size < 2) return null
    fun blend(tone: Int, maxChroma: Double) = Brush.linearGradient(p.colors.map { MaterialTones(it).chroma(0.0, maxChroma).tone(tone) })
    return if (dark) PaletteBlend(bars = blend(15, 28.0), hero = blend(30, 60.0))
    else PaletteBlend(bars = blend(93, 24.0), hero = blend(87, 40.0))
}

/** Paints [brush] (one of [LocalPaletteBlend]) over the plain color; nothing for a palette of one color. */
fun Modifier.blend(brush: Brush?): Modifier = if (brush == null) this else background(brush)

private fun paletteNames(lang: AppLanguage): List<String> = when (lang) {
    AppLanguage.HEBREW -> listOf("עגבנייה", "אוקיינוס", "טורקיז", "יער", "סגול", "ורוד", "כתום", "חמנייה", "מנטה", "שמיים", "לבנדר",
        "שקיעה", "לגונה", "זוהר", "פירות יער", "טרופי", "גלקסיה", "הדרים", "להבה", "קרחון", "ניאון",
        "זריחה", "שונית", "קוטב", "סוכרייה", "ג'ונגל", "קוסמוס", "לבה", "טווס", "פסטיבל", "תוכי")
    AppLanguage.RUSSIAN -> listOf("Томат", "Океан", "Бирюза", "Лес", "Фиалка", "Роза", "Апельсин", "Подсолнух", "Мята", "Небо", "Лаванда",
        "Закат", "Лагуна", "Сияние", "Ягоды", "Тропики", "Галактика", "Цитрус", "Пламя", "Ледник", "Неон",
        "Рассвет", "Риф", "Полюс", "Конфета", "Джунгли", "Космос", "Лава", "Павлин", "Фестиваль", "Попугай")
    AppLanguage.ARABIC -> listOf("طماطم", "محيط", "فيروزي", "غابة", "بنفسجي", "وردي", "برتقالي", "دوار الشمس", "نعناع", "سماء", "خزامى",
        "غروب", "بحيرة", "شفق", "توت", "استوائي", "مجرة", "حمضيات", "لهب", "جليد", "نيون",
        "شروق", "مرجان", "قطب", "حلوى", "أدغال", "كون", "حمم", "طاووس", "مهرجان", "ببغاء")
    AppLanguage.ENGLISH -> listOf("Tomato", "Ocean", "Teal", "Forest", "Violet", "Rose", "Orange", "Sunflower", "Mint", "Sky", "Lavender",
        "Sunset", "Lagoon", "Aurora", "Berry", "Tropic", "Galaxy", "Citrus", "Flame", "Glacier", "Neon",
        "Sunrise", "Reef", "Polar", "Candy", "Jungle", "Cosmos", "Lava", "Peacock", "Festival", "Parrot")
}

fun paletteTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.HEBREW -> "ערכת צבעים"
    AppLanguage.RUSSIAN -> "Цветовая схема"
    AppLanguage.ARABIC -> "نظام الألوان"
    AppLanguage.ENGLISH -> "Color palette"
}

fun duoPaletteTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.HEBREW -> "שני צבעים באחד"
    AppLanguage.RUSSIAN -> "Два цвета в одном"
    AppLanguage.ARABIC -> "لونان في واحد"
    AppLanguage.ENGLISH -> "Two colors in one"
}

fun trioPaletteTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.HEBREW -> "שלושה צבעים באחד"
    AppLanguage.RUSSIAN -> "Три цвета в одном"
    AppLanguage.ARABIC -> "ثلاثة ألوان في واحد"
    AppLanguage.ENGLISH -> "Three colors in one"
}

private val SWATCH = 44.dp
private val SWATCH_GAP = 12.dp

/** The palettes of one, two and three colors, each group a strip that slides sideways. */
@Composable
fun PalettePicker(lang: AppLanguage, selected: ColorPalette?, onSelect: (ColorPalette) -> Unit) {
    val groups = ColorPalette.entries.groupBy { it.colors.size }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PaletteStrip(paletteTitle(lang), groups.getValue(1), lang, selected, onSelect)
        PaletteStrip(duoPaletteTitle(lang), groups.getValue(2), lang, selected, onSelect)
        PaletteStrip(trioPaletteTitle(lang), groups.getValue(3), lang, selected, onSelect)
    }
}

/** One strip of color swatches; none is marked while dynamic color is on (it overrides them). */
@Composable
private fun PaletteStrip(title: String, palettes: List<ColorPalette>, lang: AppLanguage, selected: ColorPalette?, onSelect: (ColorPalette) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val index = palettes.indexOf(selected)
    // the chosen one's name next to the title
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
        if (index >= 0) Text(palettes[index].label(lang), style = MaterialTheme.typography.labelLarge, color = cs.primary)
    }
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val view = maxWidth
        // bring the chosen swatch to the middle (also on first show)
        LaunchedEffect(index, view) {
            if (index < 0) return@LaunchedEffect
            val target = with(density) { ((SWATCH + SWATCH_GAP) * index - (view - SWATCH) / 2).toPx() }
            scroll.animateScrollTo(target.toInt().coerceIn(0, scroll.maxValue))
        }
        HintedScroll(scroll, (SWATCH + SWATCH_GAP) * 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(SWATCH_GAP)) {
                palettes.forEach { p -> Swatch(p, p == selected, p.label(lang)) { onSelect(p) } }
            }
        }
    }
}

@Composable
private fun Swatch(p: ColorPalette, on: Boolean, label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = p.colors.first(),
        border = if (on) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
        modifier = Modifier
            .size(SWATCH)
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Box(
            // every color is clearly there, with a short blend between them
            when (p.colors.size) {
                1 -> Modifier
                2 -> Modifier.background(Brush.linearGradient(0.3f to p.colors[0], 0.7f to p.colors[1]))
                else -> Modifier.background(Brush.linearGradient(0.2f to p.colors[0], 0.45f to p.colors[1], 0.55f to p.colors[1], 0.8f to p.colors[2]))
            },
            contentAlignment = Alignment.Center,
        ) {
            // the check mark sits on the middle of the blend
            val middle = if (p.colors.size == 2) lerp(p.colors[0], p.colors[1], 0.5f) else p.colors[p.colors.size / 2]
            val light = p.bright || middle.luminance() > 0.36f
            if (on) Icon(Icons.Outlined.Check, null, tint = if (light) Color.Black else Color.White, modifier = Modifier.size(22.dp))
        }
    }
}
