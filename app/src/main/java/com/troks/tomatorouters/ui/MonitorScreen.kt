package com.troks.tomatorouters.ui

import androidx.compose.material.icons.automirrored.outlined.ShowChart
import android.content.Context
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Switch
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.zIndex
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import com.troks.tomatorouters.data.MetricHistory
import com.troks.tomatorouters.data.MetricSample
import kotlin.math.roundToInt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.SwipeDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import kotlinx.coroutines.launch
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.troks.tomatorouters.data.Counters
import com.troks.tomatorouters.data.IfaceInfo
import com.troks.tomatorouters.data.IpCounters
import com.troks.tomatorouters.data.RouterApi
import com.troks.tomatorouters.data.enableIpTraffic
import com.troks.tomatorouters.data.ifaceInfo
import com.troks.tomatorouters.data.ipTraffic
import com.troks.tomatorouters.data.netDev
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.util.Locale

private const val POLL_MS = 2000L
private const val HISTORY = 60 // samples = 2 minutes

/** One rate sample in bytes per second. */
data class Rate(val down: Double, val up: Double)

@Composable
fun MonitorScreen(api: RouterApi, toast: (String) -> Unit, historyKey: String) {
    val s = LocalStrings.current
    var page by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            ChipChoice(
                listOf(s.mon.bandwidth, s.mon.ipTraffic, s.mon.routerData),
                listOf(Icons.AutoMirrored.Outlined.ShowChart, Icons.Outlined.Lan, Icons.Outlined.QueryStats),
                page,
            ) { page = it }
        }
        when (page) {
            0 -> BandwidthSection(api, toast) { BandwidthPage(api) }
            1 -> IpTrafficPage(api, toast)
            else -> RouterDataPage(historyKey)
        }
    }
}

// ---------------- Router data (Live Data: CPU, RAM, NVRAM, temperatures) ----------------

/** Seconds without a reading: the app was closed, so the graph shows a gap there. */
private const val METRIC_GAP = 180L
private const val METRIC_WINDOW = 24 * 3600L
/** Height of one metric card. */
private val CARD_HEIGHT = 250.dp

/** One metric: its name, icon, how to read it from a sample, and how to show a value. */
private class MetricSpec(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val value: (MetricSample) -> Double?,
    val format: (Double) -> String,
)

@Composable
private fun RouterDataPage(historyKey: String) {
    val s = LocalStrings.current
    val m = s.mon
    val ctx = LocalContext.current.applicationContext
    val all by MetricHistory.samples.collectAsState()
    LaunchedEffect(historyKey) { MetricHistory.open(ctx, historyKey) }
    val f = useFahrenheit()
    val now = System.currentTimeMillis() / 1000
    val emulatedNvram by MetricHistory.emulatedNvram.collectAsState()
    val specs = listOfNotNull(
        MetricSpec("load", m.metricLoad, Icons.Outlined.QueryStats, { it.load }, { String.format(Locale.US, "%.2f", it) }),
        MetricSpec("load5", m.metricLoad5, Icons.Outlined.QueryStats, { it.load5 }, { String.format(Locale.US, "%.2f", it) }),
        MetricSpec("load15", m.metricLoad15, Icons.Outlined.QueryStats, { it.load15 }, { String.format(Locale.US, "%.2f", it) }),
        MetricSpec("cpu", m.metricCpu, Icons.Outlined.QueryStats, { it.cpuPct }, { String.format(Locale.US, "%.0f%%", it) }),
        MetricSpec("ram", m.metricRam, Icons.Outlined.QueryStats, { it.ramPct }, { String.format(Locale.US, "%.1f%%", it) }),
        MetricSpec("nvram", m.metricNvram, Icons.Outlined.QueryStats, { it.nvramPct }, { String.format(Locale.US, "%.1f%%", it) })
            .takeUnless { emulatedNvram },
        MetricSpec("cputemp", m.metricCpuTemp, Icons.Outlined.QueryStats, { it.cpuTempC?.toDouble() }, { formatTemp(it.roundToInt(), f) }),
        MetricSpec("wifitemp", m.metricWifiTemp, Icons.Outlined.Wifi, { it.wifiTempC?.toDouble() }, { formatTemp(it.roundToInt(), f) }),
        MetricSpec("wifi5temp", m.metricWifi5Temp, Icons.Outlined.Wifi, { it.wifi5TempC?.toDouble() }, { formatTemp(it.roundToInt(), f) }),
    )
    val byKey = specs.associateBy { it.key }
    val prefs = remember { ctx.getSharedPreferences(ORDER_PREFS, Context.MODE_PRIVATE) }
    // the cards' order: the user's saved order, with any new metric at the end
    var order by remember(emulatedNvram) { mutableStateOf(loadMetricOrder(prefs, specs.map { it.key })) }
    // graphs the user switched off in the Customize sheet
    var hidden by remember { mutableStateOf(loadHidden(prefs)) }
    var customizing by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val shown = order.filter { it !in hidden && it in byKey }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                m.reorderHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            FilledTonalButton(onClick = { customizing = true }) {
                Icon(Icons.Outlined.Tune, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(m.customize)
            }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (shown.isEmpty()) {
                Text(m.allHidden, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            shown.forEach { key ->
                val spec = byKey.getValue(key)
                key(key) {
                    MetricCard(spec, all, now) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        customizing = true
                    }
                }
            }
        }
    }

    if (customizing) {
        CustomizeSheet(
            order = order.filter { it in byKey },
            byKey = byKey,
            hidden = hidden,
            onOrder = { o -> order = o; saveMetricOrder(prefs, o) },
            onToggle = { key ->
                hidden = if (key in hidden) hidden - key else hidden + key
                saveHidden(prefs, hidden)
            },
            onDismiss = { customizing = false },
        )
    }
}

private const val ORDER_PREFS = "router_data_order"
private val ROW_HEIGHT = 60.dp
private val ROW_GAP = 8.dp

private fun loadMetricOrder(prefs: android.content.SharedPreferences, keys: List<String>): List<String> {
    val saved = prefs.getString("order", "").orEmpty().split(",").filter { it in keys }
    return saved + keys.filter { it !in saved }
}

private fun saveMetricOrder(prefs: android.content.SharedPreferences, order: List<String>) {
    // a card that is hidden for this router (NVRAM on Tomato64) keeps its place for the others
    val old = prefs.getString("order", "").orEmpty().split(",").filter { it.isNotEmpty() }
    val all = order.toMutableList()
    old.forEachIndexed { i, key -> if (key !in all) all.add(minOf(i, all.size), key) }
    prefs.edit().putString("order", all.joinToString(",")).apply()
}

private fun loadHidden(prefs: android.content.SharedPreferences): Set<String> =
    prefs.getString("hidden", "").orEmpty().split(",").filter { it.isNotEmpty() }.toSet()

private fun saveHidden(prefs: android.content.SharedPreferences, hidden: Set<String>) {
    prefs.edit().putString("hidden", hidden.joinToString(",")).apply()
}

/**
 * The Customize sheet: one row per graph with a handle to drag it up or down and a switch to show
 * or hide it. The lifted row grows a little, tilts and takes the primary container colour; the
 * other rows slide out of its way with a spring.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeSheet(
    order: List<String>,
    byKey: Map<String, MetricSpec>,
    hidden: Set<String>,
    onOrder: (List<String>) -> Unit,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val m = LocalStrings.current.mon
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val stepPx = with(LocalDensity.current) { (ROW_HEIGHT + ROW_GAP).toPx() }
    // the sheet's own copy, read live by the drag callbacks
    var list by remember { mutableStateOf(order) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    // swaps the dragged row with its neighbour once the drag has passed half of the way
    fun settle(key: String) {
        val i = list.indexOf(key)
        if (dragDy > stepPx / 2 && i < list.lastIndex) {
            list = list.toMutableList().apply { removeAt(i); add(i + 1, key) }
            dragDy -= stepPx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (dragDy < -stepPx / 2 && i > 0) {
            list = list.toMutableList().apply { removeAt(i); add(i - 1, key) }
            dragDy += stepPx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        // the first row can't go above the list and the last one can't go below it
        val now = list.indexOf(key)
        if (now == 0 && dragDy < 0f) dragDy = 0f
        if (now == list.lastIndex && dragDy > 0f) dragDy = 0f
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Text(m.customizeTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(m.customizeHint, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            LazyColumn(
                Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(ROW_GAP),
                userScrollEnabled = dragKey == null,
            ) {
                items(list, key = { it }) { key ->
                    val spec = byKey[key] ?: return@items
                    val dragging = dragKey == key
                    val lift by animateFloatAsState(
                        if (dragging) 1f else 0f,
                        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                        label = "lift",
                    )
                    val on = key !in hidden
                    Surface(
                        shape = RoundedCornerShape(20.dp + 10.dp * lift),
                        color = if (dragging) cs.primaryContainer else cs.surfaceContainerHigh,
                        shadowElevation = 10.dp * lift,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ROW_HEIGHT)
                            .then(if (dragging) Modifier.zIndex(1f) else Modifier.animateItem())
                            .graphicsLayer {
                                translationY = if (dragging) dragDy else 0f
                                scaleX = 1f + 0.04f * lift
                                scaleY = 1f + 0.04f * lift
                                rotationZ = -1.2f * lift
                            },
                    ) {
                        Row(Modifier.padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            DragGrip(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    dragKey = key
                                    dragDy = 0f
                                },
                                onDrag = { dy ->
                                    dragDy += dy
                                    settle(key)
                                },
                                onDragEnd = {
                                    dragKey = null
                                    dragDy = 0f
                                    onOrder(list)
                                },
                            )
                            Spacer(Modifier.width(4.dp))
                            IconBadge(spec.icon, size = 32.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                spec.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (on) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f),
                            )
                            Switch(checked = on, onCheckedChange = { onToggle(key) })
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
                modifier = Modifier.align(Alignment.End),
            ) { Text(m.done) }
        }
    }
}

/**
 * A card per metric, stacked: the latest value, then its last 24 hours as a graph. Holding a card
 * for 2 seconds (without moving) opens the Customize sheet.
 */
@Composable
private fun MetricCard(
    spec: MetricSpec,
    all: List<MetricSample>,
    now: Long,
    onLongPress: () -> Unit,
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val slop = LocalViewConfiguration.current.touchSlop
    val pts = remember(all, now) {
        all.filter { now - it.at <= METRIC_WINDOW }.mapNotNull { sample -> spec.value(sample)?.let { sample.at to it } }
    }
    Card(
        Modifier
            .fillMaxWidth()
            .height(CARD_HEIGHT)
            .pointerInput(Unit) {
                // a hold of 2 seconds (without moving) opens the Customize sheet
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val ended = withTimeoutOrNull(2000L) {
                        while (true) {
                            val change = awaitPointerEvent().changes.first()
                            if (!change.pressed || (change.position - down.position).getDistance() > slop) {
                                return@withTimeoutOrNull true
                            }
                        }
                        @Suppress("UNREACHABLE_CODE")
                        true
                    }
                    if (ended == null) onLongPress()
                }
            },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(spec.icon, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Text(spec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    pts.lastOrNull()?.second?.let(spec.format) ?: "–",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary,
                )
            }
            if (pts.size < 2) {
                Text(s.mon.collecting, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            } else {
                MetricChart(pts, now, spec.format, Modifier.fillMaxWidth().height(110.dp))
                Row {
                    Text(s.mon.last24h, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(
                        "${s.mon.peak}: ${spec.format(pts.maxOf { it.second })}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The handle of a row in the Customize sheet: three lines; dragging it moves the row up or down. */
@Composable
private fun DragGrip(onDragStart: (Float) -> Unit, onDrag: (Float) -> Unit, onDragEnd: () -> Unit) {
    // the grip's live coordinates (a holder, not state: no recomposition when it moves)
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .size(36.dp)
            .onGloballyPositioned { coords[0] = it }
            .pointerInput(Unit) {
                detectDragGestures(
                    // where the finger is on the screen when the drag starts
                    onDragStart = { p -> onDragStart(coords[0]?.localToRoot(p)?.y ?: -1f) },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                ) { change, drag ->
                    change.consume()
                    onDrag(drag.y)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(width = 18.dp, height = 16.dp)) {
            for (i in 0..2) {
                val y = size.height * (0.1f + 0.4f * i)
                drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * The graph of one metric over the last 24 hours. A finger on it shows the time and the value
 * under it (like the temperature graph on the Overview). Time the app was closed is a gap.
 */
@Composable
private fun MetricChart(pts: List<Pair<Long, Double>>, now: Long, format: (Double) -> String, modifier: Modifier) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current.applicationContext
    val timeFormat = remember { android.text.format.DateFormat.getTimeFormat(ctx) }
    fun clock(t: Long): String = timeFormat.format(java.util.Date(t * 1000))
    val measurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    var touchX by remember { mutableStateOf<Float?>(null) }
    var lastX by remember { mutableStateOf(0f) }
    val lastIndex = remember { intArrayOf(-1) } // not state: it changes while drawing
    val bubble by animateFloatAsState(
        if (touchX != null) 1f else 0f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "bubble",
    )
    val axisStyle = TextStyle(fontSize = 10.sp, color = cs.onSurfaceVariant)
    val nowStyle = TextStyle(fontSize = 10.sp, color = cs.primary, fontWeight = FontWeight.Bold)
    val bubbleStyle = TextStyle(fontSize = 12.sp, color = cs.onPrimary, fontWeight = FontWeight.Medium)
    val lineColor = cs.primary
    val fillColor = cs.primary.copy(alpha = 0.15f)
    val axisLine = cs.outlineVariant
    val surface = cs.surfaceContainerLow

    val start = maxOf(now - METRIC_WINDOW, pts.first().first)
    val span = (now - start).coerceAtLeast(1)

    Canvas(
        modifier
            .pointerInput(pts) {
                detectTapGestures(onPress = { p ->
                    touchX = p.x; lastX = p.x
                    tryAwaitRelease()
                    touchX = null
                })
            }
            .pointerInput(pts) {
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
        val lo = pts.minOf { it.second }
        val hi = pts.maxOf { it.second }
        val pad = maxOf(0.5, (hi - lo) * 0.1)
        val yLo = lo - pad
        val yHi = hi + pad
        val inset = 5.dp.toPx()
        val plotTop = 4.dp.toPx()
        val plotBottom = size.height - 18.dp.toPx()
        fun x(t: Long) = inset + (t - start).toFloat() / span * (size.width - 2 * inset)
        fun y(v: Double) = plotBottom - 3.dp.toPx() - ((v - yLo) / (yHi - yLo)).toFloat() * (plotBottom - plotTop - 8.dp.toPx())

        // split into runs wherever the app was closed
        val runs = ArrayList<MutableList<Pair<Long, Double>>>()
        runs.add(mutableListOf())
        pts.forEachIndexed { i, p ->
            if (i > 0 && p.first - pts[i - 1].first > METRIC_GAP) runs.add(mutableListOf())
            runs.last().add(p)
        }
        // across a gap, a faint dashed line keeps it one graph (no fill: nothing was measured there)
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        for (k in 1 until runs.size) {
            val a = runs[k - 1].last()
            val b = runs[k].first()
            drawLine(lineColor.copy(alpha = 0.45f), Offset(x(a.first), y(a.second)), Offset(x(b.first), y(b.second)), 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash)
        }
        for (run in runs) {
            if (run.size == 1) {
                drawCircle(lineColor, 2.dp.toPx(), Offset(x(run[0].first), y(run[0].second)))
                continue
            }
            val line = Path().apply {
                run.forEachIndexed { i, p -> if (i == 0) moveTo(x(p.first), y(p.second)) else lineTo(x(p.first), y(p.second)) }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(x(run.last().first), plotBottom)
                lineTo(x(run.first().first), plotBottom)
                close()
            }
            drawPath(area, fillColor)
            drawPath(line, lineColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val last = pts.last()
        drawCircle(lineColor, 4.dp.toPx(), Offset(x(last.first), y(last.second)))

        // time axis: a tick every 4 hours on the local clock, and "now" at the end
        drawLine(axisLine, Offset(0f, plotBottom), Offset(size.width, plotBottom), 1.dp.toPx())
        val nowLabel = measurer.measure(s.ov.now, nowStyle)
        val nowLeft = size.width - nowLabel.size.width
        drawText(nowLabel, topLeft = Offset(nowLeft, plotBottom + 3.dp.toPx()))
        val step = 4 * 3600L
        val off = java.util.TimeZone.getDefault().getOffset(start * 1000) / 1000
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
            val fx = touchX ?: lastX
            val p = pts.minBy { kotlin.math.abs(x(it.first) - fx) }
            val i = pts.indexOf(p)
            if (touchX != null && i != lastIndex[0]) {
                lastIndex[0] = i
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val px = x(p.first)
            val py = y(p.second)
            drawLine(lineColor.copy(alpha = bubble), Offset(px, plotTop), Offset(px, plotBottom), 1.5.dp.toPx())
            drawCircle(surface, 5.dp.toPx() * bubble, Offset(px, py))
            drawCircle(lineColor, 5.dp.toPx() * bubble, Offset(px, py), style = Stroke(2.5.dp.toPx()))
            val text = measurer.measure("${clock(p.first)} · ${format(p.second)}", bubbleStyle)
            val bw = text.size.width + 20.dp.toPx()
            val bh = text.size.height + 8.dp.toPx()
            val bx = (px - bw / 2).coerceIn(0f, size.width - bw)
            val by = (py - bh - 10.dp.toPx()).coerceAtLeast(0f)
            scale(bubble, pivot = Offset(px.coerceIn(bx, bx + bw), by + bh)) {
                drawRoundRect(lineColor, Offset(bx, by), Size(bw, bh), CornerRadius(bh / 2))
                drawText(text, topLeft = Offset(bx + 10.dp.toPx(), by + 4.dp.toPx()))
            }
        } else if (touchX == null) {
            lastIndex[0] = -1
        }
    }
}

// ---------------- Bandwidth (bwm-realtime) ----------------

// ---------------- Bandwidth (bwm-realtime) ----------------

@Composable
private fun BandwidthPage(api: RouterApi) {
    val s = LocalStrings.current
    var info by remember { mutableStateOf<IfaceInfo?>(null) }
    val history = remember { mutableStateMapOf<String, List<Rate>>() }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var restartKey by remember { mutableIntStateOf(0) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // polls only while the app is on screen (stops in the background, resumes on return)
    LaunchedEffect(restartKey, lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        var last: Map<String, Counters>? = null
        var lastAt = 0L
        while (true) {
            try {
                if (info == null) info = api.ifaceInfo()
                val now = api.netDev()
                val t = System.nanoTime()
                val prev = last
                if (prev != null) {
                    val dt = (t - lastAt) / 1e9
                    now.forEach { (name, c) ->
                        val p = prev[name] ?: return@forEach
                        val drx = c.rx - p.rx
                        val dtx = c.tx - p.tx
                        if (drx < 0 || dtx < 0 || dt <= 0) return@forEach // counter reset/wrap
                        // for WAN, "received" is download; for LAN/WiFi the router *sends* the downloads
                        val isWan = info?.wan?.contains(name) == true
                        val r = if (isWan) Rate(drx / dt, dtx / dt) else Rate(dtx / dt, drx / dt)
                        history[name] = (history[name].orEmpty() + r).takeLast(HISTORY)
                    }
                }
                last = now
                lastAt = t
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e
            }
            delay(POLL_MS)
        }
    } }

    val inf = info
    // interfaces worth showing: WAN, LAN bridge, wireless radios, physical ports; skip loopback & helpers
    val ifaces = history.keys.filter { n ->
        n != "lo" && !n.startsWith("imq") && !n.startsWith("ifb") && !n.startsWith("teql") &&
            !n.startsWith("dpsta") && !n.startsWith("gre") && !n.startsWith("sit") && !n.startsWith("ip6tnl")
    }.sortedWith(compareBy({ iface -> ifaceOrder(iface, inf) }, { it }))
    val current = selected?.takeIf { it in history } ?: ifaces.firstOrNull()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        error?.let { ErrorBox(it) { restartKey++ } }
        if (current == null) {
            if (error == null) {
                Text(s.mon.collecting, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LoadingBox { restartKey++ }
            }
            return@Column
        }
        ChipRow {
            ifaces.forEach { n ->
                FilterChip(
                    selected = n == current,
                    onClick = { selected = n },
                    label = { Text(ifaceLabel(n, inf, s)) },
                    leadingIcon = { Icon(ifaceIcon(n, inf), null, Modifier.size(18.dp)) },
                )
            }
        }
        val h = history[current].orEmpty()
        RateCard(ifaceLabel(current, inf, s), ifaceIcon(current, inf), h)

        SectionCard(s.mon.allInterfaces, icon = Icons.Outlined.QueryStats) {
            ifaces.forEach { n ->
                val r = history[n]?.lastOrNull() ?: Rate(0.0, 0.0)
                RateRow(r) { modifier ->
                    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                        Icon(ifaceIcon(n, inf), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Text(ifaceLabel(n, inf, s), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

private fun ifaceOrder(n: String, inf: IfaceInfo?) = when {
    inf == null -> 5
    n in inf.wan -> 0
    n == inf.lan -> 1
    n in inf.wireless -> 2
    n.startsWith("br") -> 3
    n.startsWith("vlan") -> 4
    else -> 5
}

private fun ifaceLabel(n: String, inf: IfaceInfo?, s: Strings) = when {
    inf == null -> n
    n in inf.wan -> "${s.mon.wan} · $n"
    n == inf.lan -> "${s.mon.lan} · $n"
    n in inf.wireless -> "WiFi ${inf.wireless[n]} · $n"
    else -> n
}

private fun ifaceIcon(n: String, inf: IfaceInfo?): ImageVector = when {
    inf == null -> Icons.Outlined.SettingsEthernet
    n in inf.wan -> Icons.Outlined.Public
    n == inf.lan -> Icons.Outlined.Lan
    n in inf.wireless -> Icons.Outlined.Wifi
    else -> Icons.Outlined.SettingsEthernet
}

@Composable
private fun RateCard(title: String, icon: ImageVector, h: List<Rate>) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val now = h.lastOrNull() ?: Rate(0.0, 0.0)
    val peakDown = h.maxOfOrNull { it.down } ?: 0.0
    val peakUp = h.maxOfOrNull { it.up } ?: 0.0
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                LiveBadge()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigRate(Icons.Outlined.ArrowDownward, s.mon.download, now.down, cs.primary, Modifier.weight(1f))
                BigRate(Icons.Outlined.ArrowUpward, s.mon.upload, now.up, cs.tertiary, Modifier.weight(1f))
            }
            RateChart(h, Modifier.fillMaxWidth().height(160.dp))
            Row {
                Text(s.mon.lastMinutes, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(
                    "${s.mon.peak}: ↓\u00A0${formatRate(peakDown)}  ↑\u00A0${formatRate(peakUp)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BigRate(icon: ImageVector, label: String, bytesPerSec: Double, color: Color, modifier: Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(16.dp), tint = color)
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // one line at every text size: the number shrinks just enough for the widest speed to fit, so
        // download and upload stay the same size and don't jump as the values change
        BoxWithConstraints {
            val style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
            val fit = (maxWidth / textWidth(WIDEST_RATE, style)).coerceAtMost(1f)
            Text(
                formatRate(bytesPerSec),
                style = style.copy(fontSize = style.fontSize * fit),
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun LiveBadge() {
    val s = LocalStrings.current
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
            Spacer(Modifier.width(6.dp))
            Text(s.mon.live, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

/** The widest a speed gets; used to reserve room for it. */
private const val WIDEST_RATE = "888.8 Mbit/s"

/** Width of [text] on one line in [style]. */
@Composable
private fun textWidth(text: String, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(text, style, density) {
        with(density) { measurer.measure(text, style, maxLines = 1, softWrap = false).size.width.toDp() } + 1.dp
    }
}

/**
 * A row with [title] at the start and its speeds at the end. With large text, when the title would
 * be left with too little room, the speeds move to a line of their own below it.
 */
@Composable
private fun RateRow(r: Rate, title: @Composable (Modifier) -> Unit) {
    val measured = textWidth(WIDEST_RATE, MaterialTheme.typography.bodySmall)
    val column = maxOf(84.dp, measured)
    val name = textWidth("Game-Console", MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val left = maxWidth - (column + 14.dp) * 2
        // room for a typical device name on one line, at the current text size
        if (left >= name) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                title(Modifier.weight(1f))
                RatePair(r, column)
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                title(Modifier.fillMaxWidth())
                RatePair(r, column)
            }
        }
    }
}

@Composable
private fun RatePair(r: Rate, column: Dp) {
    val cs = MaterialTheme.colorScheme
    // numbers + arrows always left-to-right
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ArrowDownward, null, Modifier.size(14.dp), tint = cs.primary)
            Text(formatRate(r.down), style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, modifier = Modifier.width(column))
            Icon(Icons.Outlined.ArrowUpward, null, Modifier.size(14.dp), tint = cs.tertiary)
            Text(formatRate(r.up), style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, modifier = Modifier.width(column))
        }
    }
}

/** Line chart of download (filled) and upload. Time always flows left to right. */
@Composable
fun RateChart(h: List<Rate>, modifier: Modifier = Modifier, capacity: Int = HISTORY) {
    val down = MaterialTheme.colorScheme.primary
    val up = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val max = (h.maxOfOrNull { maxOf(it.down, it.up) } ?: 0.0).coerceAtLeast(1250.0) * 1.15
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            for (i in 1..3) {
                val y = size.height * i / 4f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            }
            if (h.size < 2) return@Canvas
            val step = size.width / (capacity - 1)
            val x0 = size.width - step * (h.size - 1)
            fun y(v: Double) = (size.height - (v / max * size.height)).toFloat()
            fun line(sel: (Rate) -> Double) = Path().apply {
                h.forEachIndexed { i, r -> if (i == 0) moveTo(x0, y(sel(r))) else lineTo(x0 + i * step, y(sel(r))) }
            }
            val downLine = line { it.down }
            val fill = Path().apply {
                addPath(downLine)
                lineTo(size.width, size.height)
                lineTo(x0, size.height)
                close()
            }
            drawPath(fill, down.copy(alpha = 0.15f))
            drawPath(downLine, down, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            drawPath(line { it.up }, up, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                formatRate(max),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }
}

/**
 * Formats bytes/second as bits/second (how ISPs quote speeds).
 * Wrapped in a left-to-right isolate so "36.3 Mbit/s" doesn't get reordered in Hebrew/Arabic text.
 * The no-break space and the word joiner after the slash keep a speed from splitting across lines.
 */
fun formatRate(bytesPerSec: Double): String = "\u2066" + formatRateRaw(bytesPerSec) + "\u2069"

private fun formatRateRaw(bytesPerSec: Double): String {
    val bits = bytesPerSec * 8
    return when {
        bits >= 1e9 -> String.format(Locale.US, "%.2f\u00A0Gbit/\u2060s", bits / 1e9)
        bits >= 1e6 -> String.format(Locale.US, "%.1f\u00A0Mbit/\u2060s", bits / 1e6)
        bits >= 1e3 -> String.format(Locale.US, "%.0f\u00A0kbit/\u2060s", bits / 1e3)
        else -> String.format(Locale.US, "%.0f\u00A0bit/\u2060s", bits)
    }
}

// ---------------- IP traffic (ipt-realtime) ----------------

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun IpTrafficPage(api: RouterApi, toast: (String) -> Unit) {
    val s = LocalStrings.current
    val m = s.mon
    val cs = MaterialTheme.colorScheme
    var disabled by remember { mutableStateOf(false) }
    var rates by remember { mutableStateOf<Map<String, Rate>?>(null) }
    // per-IP history, kept for every device so a newly followed one already has a chart
    val history = remember { mutableStateMapOf<String, List<Rate>>() }
    var names by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var error by remember { mutableStateOf<Throwable?>(null) }
    var confirmEnable by remember { mutableStateOf(false) }
    var restartKey by remember { mutableIntStateOf(0) }
    // the one device pinned at the top; tapping another row replaces it
    var followed by rememberSaveable { mutableStateOf<String?>(null) }
    // row order is refreshed every few polls (by average speed), not every sample,
    // so rows don't jump around under the user's finger
    var order by remember { mutableStateOf<List<String>>(emptyList()) }
    var polls by remember { mutableIntStateOf(0) }
    var counters by remember { mutableStateOf<Map<String, IpCounters>>(emptyMap()) }
    val scope = rememberCoroutineScope()
    // addresses of the devices connected right now (null until the device list has loaded)
    var onlineIps by remember { mutableStateOf<Set<String>?>(null) }
    suspend fun loadDevices() {
        runCatching { api.devices() }.getOrNull()?.let { list ->
            // a real device's name wins over a reservation without a MAC for the same address
            names = list.filter { it.ip.isNotBlank() && it.name.isNotBlank() }.sortedBy { !it.noMac }.associate { it.ip to it.name }
            onlineIps = list.filter { it.online && it.ip.isNotBlank() }.map { it.ip }.toSet()
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // polls only while the app is on screen (stops in the background, resumes on return)
    LaunchedEffect(restartKey, lifecycle) {
        loadDevices()
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        var last: Map<String, IpCounters>? = null
        var lastAt = 0L
        while (true) {
            try {
                val now = api.ipTraffic()
                if (now != null) counters = now
                disabled = now == null
                if (now != null) {
                    val t = System.nanoTime()
                    val prev = last
                    if (prev != null) {
                        val dt = (t - lastAt) / 1e9
                        val r = now.mapNotNull { (ip, c) ->
                            val p = prev[ip] ?: return@mapNotNull null
                            val d = c.download - p.download
                            val u = c.upload - p.upload
                            if (d < 0 || u < 0 || dt <= 0) null else ip to Rate(d / dt, u / dt)
                        }.toMap()
                        rates = r
                        r.forEach { (ip, rate) -> history[ip] = (history[ip].orEmpty() + rate).takeLast(HISTORY) }
                        if (polls % 8 == 0 || r.keys.any { it !in order }) {
                            order = r.keys.sortedByDescending { ip ->
                                history[ip].orEmpty().takeLast(8).sumOf { it.down + it.up }
                            }
                        }
                        polls++
                    }
                    last = now
                    lastAt = t
                }
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e
            }
            delay(POLL_MS)
        }
    } }

    // The device list is a snapshot: it changes only on first load and on pull-to-refresh,
    // so rows don't jump around. The total / followed card on top stays live.
    var snapshot by remember { mutableStateOf<List<Pair<String, Rate>>?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var sort by remember { mutableStateOf(DeviceSort.load(context, "traffic")) }
    // only devices that are online right now (sorted when shown, see SortChips)
    fun takeSnapshot() {
        val totals = counters
        val online = onlineIps
        val ips = (totals.keys + (rates?.keys ?: emptySet())).distinct()
            .filter { online == null || it in online }
        snapshot = ips.map { ip ->
            val h = history[ip].orEmpty().takeLast(3)
            ip to if (h.isEmpty()) Rate(0.0, 0.0) else Rate(h.sumOf { it.down } / h.size, h.sumOf { it.up } / h.size)
        }
    }
    LaunchedEffect(rates != null, onlineIps) { if (rates != null) takeSnapshot() }
    // the list also refreshes itself every 30 seconds (and on pull-down), online state included
    AutoRefresh { if (rates != null) scope.launch { loadDevices(); takeSnapshot() } }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch {
                loadDevices()
                delay(POLL_MS + 200) // let one fresh sample arrive
                takeSnapshot()
                refreshing = false
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        error?.let { ErrorBox(it) { restartKey++ } }
        if (disabled) {
            SectionCard(m.ipDisabled, icon = Icons.Outlined.QueryStats) {
                Text(m.ipDisabledDesc, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Button(onClick = { confirmEnable = true }, modifier = Modifier.fillMaxWidth()) { Text(m.enable) }
            }
            return@Column
        }
        val r = rates
        val list = remember(snapshot, names, sort) {
            snapshot?.sortedWith(sort.comparator(name = { names[it.first].orEmpty() }, ip = { it.first }))
        }
        if (r == null || list == null) {
            if (error == null) {
                Text(m.collecting, color = cs.onSurfaceVariant)
                LoadingBox { restartKey++ }
            }
            return@Column
        }
        val activeNow = r.count { it.value.down + it.value.up > 64 }

        val f = followed
        if (f != null) {
            FollowedCard(
                title = names[f] ?: f,
                ip = f.takeIf { names[f] != null },
                h = history[f].orEmpty(),
                onClose = { followed = null },
            )
        } else {
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(m.totalNow, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        LiveBadge()
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BigRate(Icons.Outlined.ArrowDownward, m.download, r.values.sumOf { it.down }, cs.onPrimaryContainer, Modifier.weight(1f))
                        BigRate(Icons.Outlined.ArrowUpward, m.upload, r.values.sumOf { it.up }, cs.onPrimaryContainer, Modifier.weight(1f))
                    }
                    Text(m.activeDevices(activeNow), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.TouchApp, null, Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(m.tapToFollow, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.SwipeDown, null, Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(m.pullToRefresh, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }

        SortChips(sort) { sort = it; DeviceSort.save(context, "traffic", it) }

        if (list.isEmpty()) {
            Text(m.noTraffic, color = cs.onSurfaceVariant, modifier = Modifier.padding(8.dp))
        }
        val maxRate = list.maxOfOrNull { it.second.down + it.second.up }?.takeIf { it > 0 } ?: 1.0
        list.forEach { (ip, rate) ->
            val isFollowed = ip == followed
            val total = counters[ip]
            Card(
                onClick = { followed = if (isFollowed) null else ip },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = if (isFollowed) cs.secondaryContainer else cs.surfaceContainerLow),
                border = if (isFollowed) BorderStroke(2.dp, cs.primary) else null,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RateRow(rate) { modifier ->
                        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                            if (isFollowed) {
                                Icon(Icons.Outlined.PushPin, null, Modifier.size(18.dp), tint = cs.primary)
                                Spacer(Modifier.width(8.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(names[ip] ?: ip, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (names[ip] != null) Text(ip, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { ((rate.down + rate.up) / maxRate).toFloat() },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        strokeCap = StrokeCap.Round,
                    )
                    if (total != null) {
                        Text(
                            "${m.total}: ⁦↓ ${formatBytes(total.download.toDouble())}  ↑ ${formatBytes(total.upload.toDouble())}⁩",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    }

    if (confirmEnable) {
        ConfirmDialog(
            text = m.enableConfirm,
            confirmLabel = m.enable,
            onDismiss = { confirmEnable = false },
            onConfirm = {
                confirmEnable = false
                scope.runAction(toast, s, m.enabledToast, onDone = { restartKey++ }) {
                    api.enableIpTraffic()
                    delay(4000)
                }
            },
        )
    }
}

/** The followed device, pinned at the top with its own live chart. */
@Composable
private fun FollowedCard(title: String, ip: String?, h: List<Rate>, onClose: () -> Unit) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val now = h.lastOrNull() ?: Rate(0.0, 0.0)
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PushPin, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.mon.following, style = MaterialTheme.typography.labelMedium)
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (ip != null) Text(ip, style = MaterialTheme.typography.bodySmall)
                }
                LiveBadge()
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, s.mon.stopFollowing) }
            }
            Row(Modifier.padding(end = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigRate(Icons.Outlined.ArrowDownward, s.mon.download, now.down, cs.onPrimaryContainer, Modifier.weight(1f))
                BigRate(Icons.Outlined.ArrowUpward, s.mon.upload, now.up, cs.onPrimaryContainer, Modifier.weight(1f))
            }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cs.surface,
                modifier = Modifier.padding(end = 12.dp),
            ) {
                RateChart(h, Modifier.fillMaxWidth().height(140.dp).padding(8.dp))
            }
            Text(
                "${s.mon.lastMinutes}  ·  ${s.mon.peak}: ↓\u00A0${formatRate(h.maxOfOrNull { it.down } ?: 0.0)}  ↑\u00A0${formatRate(h.maxOfOrNull { it.up } ?: 0.0)}",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
