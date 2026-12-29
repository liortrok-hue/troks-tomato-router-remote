package com.troks.tomatorouters.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.drawscope.scale
import com.troks.tomatorouters.data.RadioInfo

class OverviewStrings(
    val temperature: String,
    val hour: String,
    val day: String,
    val low: String,
    val high: String,
    val collecting: String,
    val on: String,
    val off: String,
    val iface: String,
    val mode: String,
    val channel: String,
    val security: String,
    val broadcast: String,
    val shown: String,
    val hidden: String,
    val rate: String,
    val devices: String,
    val mac: String,
    val modeAp: String,
    val modeClient: String,
    val modeBridge: String,
    val modeMediaBridge: String,
    val auto: String,
    val showDetails: String,
    val hideDetails: String,
    val now: String,
    val mainChannel: String,
    val extension: String,
)

val OV_HE = OverviewStrings(
    temperature = "טמפרטורה", hour = "שעה", day = "24 שעות", low = "נמוכה", high = "גבוהה",
    collecting = "הגרף מתמלא בזמן שהאפליקציה פתוחה",
    on = "פועל", off = "כבוי", iface = "ממשק", mode = "מצב", channel = "ערוץ", security = "אבטחה",
    broadcast = "שידור שם הרשת", shown = "מוצג", hidden = "מוסתר", rate = "קצב",
    devices = "מכשירים מחוברים", mac = "כתובת MAC",
    modeAp = "נקודת גישה", modeClient = "לקוח אלחוטי", modeBridge = "גשר אלחוטי", modeMediaBridge = "גשר מדיה",
    auto = "אוטומטי", showDetails = "הצג פרטים", hideDetails = "הסתר פרטים", now = "עכשיו",
    mainChannel = "ערוץ ראשי", extension = "הרחבה",
)

val OV_EN = OverviewStrings(
    temperature = "Temperature", hour = "1 h", day = "24 h", low = "Low", high = "High",
    collecting = "The graph fills in while the app is open",
    on = "On", off = "Off", iface = "Interface", mode = "Mode", channel = "Channel", security = "Security",
    broadcast = "Network name broadcast", shown = "Shown", hidden = "Hidden", rate = "Rate",
    devices = "Connected devices", mac = "MAC address",
    modeAp = "Access point", modeClient = "Wireless client", modeBridge = "Wireless bridge", modeMediaBridge = "Media bridge",
    auto = "Auto", showDetails = "Show details", hideDetails = "Hide details", now = "now",
    mainChannel = "Main channel", extension = "extension",
)

val OV_RU = OverviewStrings(
    temperature = "Температура", hour = "1 ч", day = "24 ч", low = "Мин.", high = "Макс.",
    collecting = "График заполняется, пока приложение открыто",
    on = "Вкл.", off = "Выкл.", iface = "Интерфейс", mode = "Режим", channel = "Канал", security = "Защита",
    broadcast = "Трансляция имени сети", shown = "Видно", hidden = "Скрыто", rate = "Скорость",
    devices = "Подключённые устройства", mac = "MAC-адрес",
    modeAp = "Точка доступа", modeClient = "Беспроводной клиент", modeBridge = "Беспроводной мост", modeMediaBridge = "Медиа-мост",
    auto = "Авто", showDetails = "Показать подробности", hideDetails = "Скрыть подробности", now = "сейчас",
    mainChannel = "Основной канал", extension = "расширение",
)

val OV_AR = OverviewStrings(
    temperature = "درجة الحرارة", hour = "ساعة", day = "24 ساعة", low = "الأدنى", high = "الأعلى",
    collecting = "يمتلئ الرسم البياني أثناء فتح التطبيق",
    on = "يعمل", off = "متوقف", iface = "الواجهة", mode = "الوضع", channel = "القناة", security = "الأمان",
    broadcast = "بث اسم الشبكة", shown = "ظاهر", hidden = "مخفي", rate = "السرعة",
    devices = "الأجهزة المتصلة", mac = "عنوان MAC",
    modeAp = "نقطة وصول", modeClient = "عميل لاسلكي", modeBridge = "جسر لاسلكي", modeMediaBridge = "جسر وسائط",
    auto = "تلقائي", showDetails = "عرض التفاصيل", hideDetails = "إخفاء التفاصيل", now = "الآن",
    mainChannel = "القناة الرئيسية", extension = "امتداد",
)

/** °C or °F for every temperature on the Overview; the user's choice, kept across launches. */
object TempUnit {
    private const val PREFS = "overview"
    private const val KEY = "temp_fahrenheit"
    private var loaded = false
    var fahrenheit by mutableStateOf(false)
        private set

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        fahrenheit = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun set(ctx: Context, f: Boolean) {
        fahrenheit = f
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, f).apply()
    }
}

/** Whether temperatures show in °F (reads the saved choice the first time). */
@Composable
fun useFahrenheit(): Boolean {
    val ctx = LocalContext.current
    remember { TempUnit.load(ctx.applicationContext) }
    return TempUnit.fahrenheit
}

private fun toF(c: Int) = Math.round(c * 1.8 + 32).toInt()

/** "67°C" or "153°F" */
fun formatTemp(c: Int, fahrenheit: Boolean) = if (fahrenheit) "${toF(c)}°F" else "$c°C"

/** "67°" or "153°" (unit shown elsewhere) */

/** Warm colors for temperatures, readable on light and dark cards whatever the palette. */
private class Warm(val text: Color, val line: Color, val fill: Color)

@Composable
private fun warm(): Warm =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Warm(Color(0xFFFFB68E), Color(0xFFFFB68E), Color(0x40FFB68E))
    else Warm(Color(0xFF8C4A00), Color(0xFFB4622A), Color(0x8CFFDBC9))

@Composable
fun warmTextColor(): Color = warm().text

private val SPRING = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)

/**
 * Options on one pill-shaped track; a filled pill slides to the chosen one with a springy
 * overshoot (M3 Expressive motion). The first placement doesn't animate.
 */
@Composable
internal fun ConnectedToggle(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val n = labels.size
    // where each option sits on the track, from the left edge (also in right-to-left layouts)
    val lefts = remember(n) { mutableStateListOf(*Array(n) { 0f }) }
    val widths = remember(n) { mutableStateListOf(*Array(n) { 0f }) }
    val items = remember(n) { arrayOfNulls<LayoutCoordinates>(n) }
    var track by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // the track's and the options' callbacks come in no set order: measure whenever both are known
    fun measure() {
        val t = track?.takeIf { it.isAttached } ?: return
        items.forEachIndexed { i, c ->
            if (c != null && c.isAttached) {
                lefts[i] = t.localPositionOf(c, Offset.Zero).x
                widths[i] = c.size.width.toFloat()
            }
        }
    }
    val x = remember { Animatable(0f) }
    val w = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    val targetX = lefts.getOrElse(selected) { 0f }
    val targetW = widths.getOrElse(selected) { 0f }
    LaunchedEffect(selected, targetX, targetW) {
        if (targetW <= 0f) return@LaunchedEffect
        if (!placed) {
            x.snapTo(targetX); w.snapTo(targetW); placed = true
        } else {
            val spec = spring<Float>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
            launch { x.animateTo(targetX, spec) }
            w.animateTo(targetW, spec)
        }
    }
    val pill = cs.primary
    Row(
        Modifier
            .onGloballyPositioned { track = it; measure() }
            .clip(CircleShape)
            .background(cs.secondaryContainer)
            .drawBehind {
                if (placed) {
                    val inset = 3.dp.toPx()
                    val h = size.height - 2 * inset
                    drawRoundRect(pill, Offset(x.value, inset), Size(w.value, h), CornerRadius(h / 2))
                }
            }
            .padding(3.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val fg by animateColorAsState(if (i == selected) cs.onPrimary else cs.onSecondaryContainer, tween(250), label = "fg")
            Box(
                Modifier
                    .onGloballyPositioned { items[i] = it; measure() }
                    .clip(CircleShape)
                    .clickable { if (i != selected) onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
            }
        }
    }
}

/** "2.4GHz" -> "2.4 GHz" */
private fun bandLabel(b: String) = b.replace("GHz", " GHz")

private fun RadioInfo.ifaceLabel() = if (tomato64) ifname else "$ifname (wl$unit)"

private fun modeLabel(r: RadioInfo, o: OverviewStrings): String {
    val m = when (r.mode) {
        "ap" -> o.modeAp
        "sta" -> o.modeClient
        "wet" -> o.modeBridge
        "psta" -> o.modeMediaBridge
        "wds" -> "WDS"
        else -> r.mode
    }
    val net = when (r.netMode) {
        "", "mixed" -> if (r.tomato64) "" else o.auto
        "b-only" -> "B"
        "g-only" -> "G"
        "bg-mixed" -> "B/G"
        "n-only" -> "N"
        "a-only" -> "A"
        "ac-only" -> "AC"
        "nac-mixed" -> "N/AC"
        "ax-only" -> "AX"
        else -> r.netMode.uppercase()
    }
    return if (net.isEmpty()) m else "$m · $net"
}

private fun cryptoLabel(c: String) = when (c) {
    "aes" -> "AES"
    "tkip" -> "TKIP"
    "tkip+aes" -> "TKIP / AES"
    else -> c.uppercase()
}

/**
 * One WiFi radio: name, band and interface, with the channel drawn as a hill on the band. A tap opens
 * the details; the card and its icon change shape with a spring, M3 Expressive style.
 */
@Composable
fun WifiRadioCard(r: RadioInfo, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val o = s.ov
    val cs = MaterialTheme.colorScheme
    val f = useFahrenheit()
    var open by rememberSaveable(r.unit) { mutableStateOf(false) }
    val corner by animateDpAsState(if (open) 32.dp else 24.dp, spring(dampingRatio = 0.6f), label = "card")
    val iconCorner by animateIntAsState(if (open) 30 else 50, spring(dampingRatio = 0.6f), label = "icon")
    val iconBg by animateColorAsState(if (open) cs.primary else cs.secondaryContainer, label = "iconBg")
    val iconFg by animateColorAsState(if (open) cs.onPrimary else cs.onSecondaryContainer, label = "iconFg")
    val turn by animateFloatAsState(if (open) 180f else 0f, SPRING, label = "chevron")

    Card(
        onClick = { open = !open },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(corner),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    ) {
        Column(Modifier.padding(20.dp).animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(iconCorner)).background(iconBg), contentAlignment = Alignment.Center) {
                    Icon(if (r.enabled) Icons.Outlined.Wifi else Icons.Outlined.WifiOff, null, tint = iconFg, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.ssid.ifBlank { "—" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = listOfNotNull(bandLabel(r.band), r.ifaceLabel(), r.tempC?.let { formatTemp(it, f) }).joinToString(" · ")
                    Text(ltr(sub), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                // same green as the "Online" pill in the header, whatever the palette
                val green = if (cs.surface.luminance() < 0.5f) Color(0xFF66BB6A) else Color(0xFF2E7D32)
                Surface(shape = CircleShape, color = if (r.enabled) green.copy(alpha = 0.14f) else cs.surfaceContainerHighest, contentColor = if (r.enabled) green else cs.onSurfaceVariant) {
                    Text(if (r.enabled) o.on else o.off, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
                Icon(Icons.Outlined.ExpandMore, if (open) o.hideDetails else o.showDetails, Modifier.padding(start = 4.dp).rotate(turn), tint = cs.onSurfaceVariant)
            }
            if (r.enabled && r.centerChannel != null && r.channel != null) ChannelHill(r)
            AnimatedVisibility(open, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoRow(o.mode, modeLabel(r, o))
                    if (r.channel != null) InfoRow(o.channel, "${r.channel}" + (r.widthMhz?.let { " · $it MHz" } ?: ""))
                    val sec = securityLabel(r.security, s)
                    InfoRow(o.security, if ("WPA" in sec && r.crypto.isNotEmpty()) "$sec · ${cryptoLabel(r.crypto)}" else sec)
                    r.broadcast?.let { InfoRow(o.broadcast, if (it) o.shown else o.hidden) }
                    if (r.rate.isNotEmpty()) InfoRow(o.rate, r.rate)
                    if (r.enabled) InfoRow(o.devices, r.clients.toString())
                    r.tempC?.let { InfoRow(o.temperature, formatTemp(it, f)) }
                    InfoRow(o.iface, r.ifaceLabel())
                    if (r.mac.isNotEmpty()) InfoRow(o.mac, r.mac)
                }
            }
        }
    }
}

/**
 * Which channels this radio uses: a wave over the main (control) channel with its number in it,
 * and under it a band across every channel the network takes up (40 MHz = the main channel plus
 * one extension channel), with a line saying so in words. 2.4 GHz shows the whole band; 5 and
 * 6 GHz show the stretch of real channel numbers around the network.
 */
@Composable
private fun ChannelHill(r: RadioInfo) {
    val o = LocalStrings.current.ov
    val cs = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val ch = r.channel ?: return
    val center = r.centerChannel ?: return
    val width = r.widthMhz ?: 20
    val is24 = r.band.startsWith("2")
    // channel numbers along the axis, and how far a 20 MHz channel reaches either side (in slots)
    val all: List<Int> = when {
        is24 -> (1..13).toList()
        r.band.startsWith("6") -> (1..233 step 4).toList()
        else -> (36..64 step 4) + (100..144 step 4) + (149..165 step 4)
    }
    val reach = if (is24) 2.0 else 0.5
    // the 20 MHz channels inside the network's width: 40 MHz around centre 4 is 2 and 6
    val side = (width / 10 - 2).coerceAtLeast(0)
    val used = (0..side * 2 step 4).map { (center - side + it).toInt() }.ifEmpty { listOf(ch) }
    val ext = used.filter { it != ch }
    fun slot(c: Int): Int = all.indices.minBy { kotlin.math.abs(all[it] - c) }
    val first = slot(used.first())
    val last = slot(used.last())
    // where a channel number sits on the axis, between two ticks when it is not on the grid (80 MHz around 36 is centred on 42)
    fun pos(c: Double): Double {
        val i = all.indexOfLast { it <= c }.coerceAtLeast(0)
        if (i >= all.lastIndex || all[i] >= c) return i.toDouble()
        return i + (c - all[i]) / (all[i + 1] - all[i])
    }
    // a 40 MHz or wider network is centred between its channels, like the firmware's own chart and the WiFi tab
    val focus = if (width > 20) kotlin.math.round(center).toInt() else ch
    val (from, to) = if (is24) 0 to all.lastIndex else {
        val n = maxOf(8, used.size + 4).coerceAtMost(all.size)
        val start = (first - (n - used.size) / 2).coerceIn(0, all.size - n)
        start to start + n - 1
    }
    // wide enough for the whole wave, also at the edge of the band (channel 13 with 40 MHz reaches past it)
    val lo = minOf(from - (if (is24) 0.8 else 0.6), first - reach - 0.1)
    val hi = maxOf(to + (if (is24) 0.8 else 0.6), last + reach + 0.1)

    // the wave rises with a bounce, the band stretches out from the middle, the ripple keeps going
    val rise = remember { Animatable(0f) }
    val stretch = remember { Animatable(0f) }
    LaunchedEffect(ch, width) {
        rise.snapTo(0f); stretch.snapTo(0f)
        launch { rise.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
        stretch.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
    }
    val phase by rememberInfiniteTransition(label = "ripple").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "phase",
    )

    val wave = cs.primary
    val onWave = cs.onPrimary
    val band = if (ext.isEmpty()) cs.secondaryContainer else cs.tertiaryContainer
    val tickStyle = TextStyle(fontSize = 10.sp, color = cs.onSurfaceVariant)
    val usedStyle = TextStyle(fontSize = 10.sp, color = cs.onSurface, fontWeight = FontWeight.SemiBold)
    val mainStyle = TextStyle(fontSize = 10.sp, color = cs.primary, fontWeight = FontWeight.Bold)
    val numStyle = TextStyle(fontSize = 13.sp, color = onWave, fontWeight = FontWeight.Bold)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(78.dp)) {
            fun x(i: Double) = ((i - lo) / (hi - lo) * size.width).toFloat()
            val base = 52.dp.toPx()
            val top = 4.dp.toPx()
            val cx = x(pos(if (width > 20) center else ch.toDouble()))
            // the wave over the whole band in use; never narrower than its number needs
            val hw = maxOf((x(last + reach) - x(first - reach)) / 2f, 20.dp.toPx())
            val peak = base - (base - top) * rise.value
            val bell = Path().apply {
                moveTo(cx - hw, base)
                cubicTo(cx - hw * 0.4f, base, cx - hw * 0.5f, peak, cx, peak)
                cubicTo(cx + hw * 0.5f, peak, cx + hw * 0.4f, base, cx + hw, base)
                close()
            }

            // band under every channel in use, stretching out from its middle
            val bl = minOf(x(first - reach), cx - hw).coerceAtLeast(0f)
            val br = maxOf(x(last + reach), cx + hw).coerceAtMost(size.width)
            val mid = (bl + br) / 2
            val half = (br - bl) / 2 * stretch.value
            val bh = 8.dp.toPx()
            drawRoundRect(band, Offset(mid - half, base + 2.dp.toPx()), Size(half * 2, bh), CornerRadius(bh / 2))

            drawPath(bell, wave.copy(alpha = 0.92f))
            // a wavy ripple running through the wave
            clipPath(bell) {
                val amp = 3.dp.toPx()
                val len = 12.dp.toPx()
                val y0 = peak + (base - peak) * 0.38f
                val ripple = Path()
                var px = cx - hw - len * 2 + phase * len
                ripple.moveTo(px, y0)
                while (px < cx + hw + len) {
                    ripple.quadraticTo(px + len / 4, y0 - amp, px + len / 2, y0)
                    ripple.quadraticTo(px + len * 3 / 4, y0 + amp, px + len, y0)
                    px += len
                }
                drawPath(ripple, onWave.copy(alpha = 0.45f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
            if (rise.value > 0.6f) {
                val t = measurer.measure(focus.toString(), numStyle)
                drawText(t, topLeft = Offset(cx - t.size.width / 2f, base - t.size.height - 3.dp.toPx()), alpha = ((rise.value - 0.6f) / 0.4f).coerceIn(0f, 1f))
            }

            // channel numbers: the ones in use stand out, the rest make room when crowded
            val y = base + bh + 5.dp.toPx()
            val order = (from..to).sortedBy { if (all[it] == focus) 0 else if (all[it] in used) 1 else 2 }
            val drawn = mutableListOf<Pair<Float, Float>>()
            for (i in order) {
                val c = all[i]
                val style = when (c) { focus -> mainStyle; in used -> usedStyle; else -> tickStyle }
                val t = measurer.measure(c.toString(), style)
                val left = (x(i.toDouble()) - t.size.width / 2f).coerceIn(0f, size.width - t.size.width)
                val right = left + t.size.width
                val gap = 3.dp.toPx()
                if (drawn.any { left < it.second + gap && right > it.first - gap }) continue
                drawn += left to right
                drawText(t, topLeft = Offset(left, y))
            }
        }
        val text = if (ext.isEmpty()) "${o.channel} $ch · ${ltr("$width MHz")}"
        else "${o.channel} $focus · ${ltr("$width MHz")}\n${o.mainChannel} $ch + ${o.extension} ${ext.joinToString(", ")}"
        Text(text, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
}

/** Seconds between time labels: round clock steps, at most six of them across [span] seconds. */
private fun timeStep(span: Long): Long =
    listOf(60L, 120, 300, 600, 900, 1800, 3600, 7200, 10800, 14400, 21600, 43200).firstOrNull { span / it <= 6 } ?: 86400L
