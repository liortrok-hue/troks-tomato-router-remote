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
import com.troks.tomatorouters.data.TempHistory
import com.troks.tomatorouters.data.TempSample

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
private fun shortTemp(c: Int, fahrenheit: Boolean) = "${if (fahrenheit) toF(c) else c}°"

/** Warm colors for temperatures, readable on light and dark cards whatever the palette. */
private class Warm(val text: Color, val line: Color, val fill: Color)

@Composable
private fun warm(): Warm =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Warm(Color(0xFFFFB68E), Color(0xFFFFB68E), Color(0x40FFB68E))
    else Warm(Color(0xFF8C4A00), Color(0xFFB4622A), Color(0x8CFFDBC9))

@Composable
fun warmTextColor(): Color = warm().text

private val SPRING = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)

/** CPU card's temperature part: title with a 1 h / 24 h switch, then the graph with its low and high. */
@Composable
fun CpuTempHistory() {
    val o = LocalStrings.current.ov
    val w = warm()
    var day by rememberSaveable { mutableStateOf(false) }
    val all by TempHistory.samples.collectAsState()
    val window = if (day) 24 * 3600L else 3600L
    val now = all.lastOrNull()?.at ?: (System.currentTimeMillis() / 1000)
    val pts = all.filter { now - it.at <= window }

    val f = useFahrenheit()
    val ctx = LocalContext.current.applicationContext
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(o.temperature, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        ConnectedToggle(listOf("°C", "°F"), if (f) 1 else 0) { TempUnit.set(ctx, it == 1) }
        Spacer(Modifier.width(8.dp))
        ConnectedToggle(listOf(o.hour, o.day), if (day) 1 else 0) { day = it == 1 }
    }
    if (pts.size < 2) {
        Text(o.collecting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(day) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(700))
    }
    val cs = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    val timeFormat = remember { android.text.format.DateFormat.getTimeFormat(ctx) }
    fun clock(t: Long): String = timeFormat.format(java.util.Date(t * 1000))
    // finger on the graph: where (px), and the last place, so the bubble can shrink away there
    var touchX by remember { mutableStateOf<Float?>(null) }
    var lastX by remember { mutableStateOf(0f) }
    val lastIndex = remember { intArrayOf(-1) } // not state: it changes while drawing
    val bubble by animateFloatAsState(if (touchX != null) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "bubble")
    val axisStyle = TextStyle(fontSize = 10.sp, color = cs.onSurfaceVariant)
    val nowStyle = TextStyle(fontSize = 10.sp, color = cs.primary, fontWeight = FontWeight.Bold)
    val bubbleStyle = TextStyle(fontSize = 12.sp, color = cs.onPrimary, fontWeight = FontWeight.Medium)
    val bubbleBg = cs.primary
    val axisLine = cs.outlineVariant
    val dot = w.line
    val surface = cs.surfaceContainerLow

    // until a whole hour (or day) has been collected, the readings there are fill the width
    val start = maxOf(now - window, pts.first().at)
    val span = (now - start).coerceAtLeast(1)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(84.dp)
            // a touch shows the reading under the finger; sideways drags move along the graph,
            // while an up/down swipe still scrolls the page
            .pointerInput(pts, day) {
                detectTapGestures(onPress = { p ->
                    touchX = p.x; lastX = p.x
                    tryAwaitRelease()
                    touchX = null
                })
            }
            .pointerInput(pts, day) {
                detectHorizontalDragGestures(
                    onDragStart = { p -> touchX = p.x; lastX = p.x },
                    onDragEnd = { touchX = null },
                    onDragCancel = { touchX = null },
                ) { change, _ ->
                    change.consume()
                    touchX = change.position.x; lastX = change.position.x
                }
            },
    ) {
        val lo = pts.minOf { it.c }
        val hi = pts.maxOf { it.c }
        val pad = maxOf(2f, (6 - (hi - lo)) / 2f)
        val yLo = lo - pad
        val yHi = hi + pad
        val inset = 5.dp.toPx() // room for the end dot
        val plotTop = 4.dp.toPx()
        val plotBottom = size.height - 18.dp.toPx()
        fun x(t: Long) = inset + (t - start).toFloat() / span * (size.width - 2 * inset)
        fun y(c: Int) = plotBottom - 3.dp.toPx() - (c - yLo) / (yHi - yLo) * (plotBottom - plotTop - 8.dp.toPx())
        // a gap where the app was closed: no line across time nobody measured
        val gap = if (day) 600 else 180
        val runs = mutableListOf(mutableListOf<TempSample>())
        pts.forEachIndexed { i, p ->
            if (i > 0 && p.at - pts[i - 1].at > gap) runs += mutableListOf<TempSample>()
            runs.last() += p
        }
        clipRect(right = size.width * reveal.value) {
            // across a gap, a faint dashed line keeps it one graph (no fill: nothing was measured there)
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            for (k in 1 until runs.size) {
                val a = runs[k - 1].last()
                val b = runs[k].first()
                drawLine(
                    w.line.copy(alpha = 0.45f), Offset(x(a.at), y(a.c)), Offset(x(b.at), y(b.c)),
                    1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash,
                )
            }
            for (run in runs) {
                if (run.size == 1) {
                    drawCircle(w.line, 2.dp.toPx(), Offset(x(run[0].at), y(run[0].c)))
                    continue
                }
                val line = Path().apply {
                    run.forEachIndexed { i, p -> if (i == 0) moveTo(x(p.at), y(p.c)) else lineTo(x(p.at), y(p.c)) }
                }
                val area = Path().apply {
                    addPath(line)
                    lineTo(x(run.last().at), plotBottom)
                    lineTo(x(run.first().at), plotBottom)
                    close()
                }
                drawPath(area, w.fill)
                drawPath(line, w.line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val last = pts.last()
            drawCircle(dot, 4.dp.toPx(), Offset(x(last.at), y(last.c)))
        }

        // time axis: round clock times (every 10 minutes for an hour, every 4 hours for a day,
        // closer together while there's less history), and "now" at the end
        drawLine(axisLine, Offset(0f, plotBottom), Offset(size.width, plotBottom), 1.dp.toPx())
        val step = timeStep(span)
        val nowLabel = measurer.measure(o.now, nowStyle)
        val nowLeft = size.width - nowLabel.size.width
        drawText(nowLabel, topLeft = Offset(nowLeft, plotBottom + 3.dp.toPx()))
        val zone = java.util.TimeZone.getDefault()
        // ticks on the local clock, not UTC: shift by the zone offset before rounding
        val off = zone.getOffset(start * 1000) / 1000
        var t = ((start + off + step - 1) / step) * step - off
        var prevRight = -1f
        while (t < now) {
            val tx = x(t)
            val label = measurer.measure(clock(t), axisStyle)
            val left = (tx - label.size.width / 2f).coerceAtLeast(0f)
            if (left > prevRight + 6.dp.toPx() && left + label.size.width < nowLeft - 6.dp.toPx()) {
                drawLine(axisLine, Offset(tx, plotBottom), Offset(tx, plotBottom + 3.dp.toPx()), 1.dp.toPx())
                drawText(label, topLeft = Offset(left, plotBottom + 3.dp.toPx()))
                prevRight = left + label.size.width
            }
            t += step
        }

        // the reading under the finger: a line, a ring on the point, and a bubble that pops in
        if (bubble > 0.01f) {
            val fx = (touchX ?: lastX)
            val p = pts.minBy { kotlin.math.abs(x(it.at) - fx) }
            val i = pts.indexOf(p)
            if (touchX != null && i != lastIndex[0]) {
                lastIndex[0] = i
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val px = x(p.at)
            val py = y(p.c)
            drawLine(bubbleBg.copy(alpha = bubble), Offset(px, plotTop), Offset(px, plotBottom), 1.5.dp.toPx())
            drawCircle(surface, 5.dp.toPx() * bubble, Offset(px, py))
            drawCircle(dot, 5.dp.toPx() * bubble, Offset(px, py), style = Stroke(2.5.dp.toPx()))
            val text = measurer.measure("${clock(p.at)} · ${formatTemp(p.c, f)}", bubbleStyle)
            val bw = text.size.width + 20.dp.toPx()
            val bh = text.size.height + 8.dp.toPx()
            val bx = (px - bw / 2).coerceIn(0f, size.width - bw)
            val by = (py - bh - 10.dp.toPx()).coerceAtLeast(0f)
            // grows from its bottom middle, with a springy overshoot
            scale(bubble, pivot = Offset(px.coerceIn(bx, bx + bw), by + bh)) {
                drawRoundRect(bubbleBg, Offset(bx, by), Size(bw, bh), CornerRadius(bh / 2))
                drawText(text, topLeft = Offset(bx + 10.dp.toPx(), by + 4.dp.toPx()))
            }
        } else if (touchX == null) {
            lastIndex[0] = -1
        }
    }
    Row {
        Text("${o.low} ${shortTemp(pts.minOf { it.c }, f)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text("${o.high} ${shortTemp(pts.maxOf { it.c }, f)}", style = MaterialTheme.typography.labelMedium, color = w.text)
    }
}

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
    val (from, to) = if (is24) 0 to all.lastIndex else {
        val n = maxOf(8, used.size + 4).coerceAtMost(all.size)
        val start = (first - (n - used.size) / 2).coerceIn(0, all.size - n)
        start to start + n - 1
    }
    val lo = from - (if (is24) 0.8 else 0.6)
    val hi = to + (if (is24) 0.8 else 0.6)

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
            val cx = x(slot(ch).toDouble())
            // the wave over the main channel; never narrower than its number needs
            val hw = maxOf(x(lo + reach) - x(lo), 20.dp.toPx())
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
                val t = measurer.measure(ch.toString(), numStyle)
                drawText(t, topLeft = Offset(cx - t.size.width / 2f, base - t.size.height - 3.dp.toPx()), alpha = ((rise.value - 0.6f) / 0.4f).coerceIn(0f, 1f))
            }

            // channel numbers: the ones in use stand out, the rest make room when crowded
            val y = base + bh + 5.dp.toPx()
            val order = (from..to).sortedBy { if (all[it] == ch) 0 else if (all[it] in used) 1 else 2 }
            val drawn = mutableListOf<Pair<Float, Float>>()
            for (i in order) {
                val c = all[i]
                val style = when (c) { ch -> mainStyle; in used -> usedStyle; else -> tickStyle }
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
        else "${o.mainChannel} $ch + ${o.extension} ${ext.joinToString(", ")} = ${ltr("$width MHz")}"
        Text(text, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
}

/** Seconds between time labels: round clock steps, at most six of them across [span] seconds. */
private fun timeStep(span: Long): Long =
    listOf(60L, 120, 300, 600, 900, 1800, 3600, 7200, 10800, 14400, 21600, 43200).firstOrNull { span / it <= 6 } ?: 86400L
