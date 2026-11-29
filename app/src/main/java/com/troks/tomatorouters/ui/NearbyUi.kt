package com.troks.tomatorouters.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.troks.tomatorouters.data.NearbyNetwork
import com.troks.tomatorouters.data.RouterApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class NearbyStrings(
    val title: String,
    val myNetworks: String,
    val count: (Int) -> String,
    val updated: (String) -> String,
    val rescan: String,
    val scanning: String,
    val rescanTitle: String,
    val rescanText: String,
    val scan: String,
    val empty: String,
    val noRadio: String,
    val showList: (Int) -> String,
    val hideList: String,
    val hidden: String,
    val open: String,
    val yours: String,
    val ch: String,
    val devices: (Int) -> String,
)

val NB_HE = NearbyStrings(
    title = "רשתות בסביבה", myNetworks = "הרשתות שלי",
    count = { "$it רשתות" }, updated = { "עודכן ב-$it" },
    rescan = "סרוק שוב", scanning = "סורק…",
    rescanTitle = "לסרוק רשתות?",
    rescanText = "בזמן הסריקה ה-Wi-Fi של הראוטר נעצר לכמה שניות, ומכשירים מחוברים עלולים להתנתק לרגע.",
    scan = "סרוק",
    empty = "לראוטר עדיין אין רשימה של רשתות בסביבה. הקש על סרוק שוב.",
    noRadio = "הפעל רשת Wi-Fi כדי לראות את הרשתות סביבה.",
    showList = { "הצג את כל ה-$it" }, hideList = "הסתר רשימה",
    hidden = "(מוסתרת)", open = "פתוחה", yours = "שלך", ch = "ערוץ",
    devices = { if (it == 1) "מכשיר אחד" else "$it מכשירים" },
)

val NB_EN = NearbyStrings(
    title = "Nearby networks", myNetworks = "My networks",
    count = { if (it == 1) "1 network" else "$it networks" }, updated = { "updated $it" },
    rescan = "Scan again", scanning = "Scanning…",
    rescanTitle = "Scan for networks?",
    rescanText = "While scanning, the router's Wi-Fi pauses for a few seconds and connected devices may briefly lose their connection.",
    scan = "Scan",
    empty = "The router has no list of nearby networks yet. Tap Scan again.",
    noRadio = "Turn on a Wi-Fi network to see the networks around it.",
    showList = { "Show all $it" }, hideList = "Hide list",
    hidden = "(hidden)", open = "Open", yours = "Yours", ch = "ch",
    devices = { if (it == 1) "1 device" else "$it devices" },
)

val NB_RU = NearbyStrings(
    title = "Сети поблизости", myNetworks = "Мои сети",
    count = { "Сетей: $it" }, updated = { "обновлено в $it" },
    rescan = "Сканировать снова", scanning = "Сканирование…",
    rescanTitle = "Искать сети?",
    rescanText = "Во время сканирования Wi-Fi роутера приостанавливается на несколько секунд, и подключённые устройства могут ненадолго потерять связь.",
    scan = "Сканировать",
    empty = "У роутера пока нет списка сетей поблизости. Нажмите «Сканировать снова».",
    noRadio = "Включите сеть Wi-Fi, чтобы увидеть сети вокруг.",
    showList = { "Показать все ($it)" }, hideList = "Скрыть список",
    hidden = "(скрытая)", open = "Открытая", yours = "Ваша", ch = "кан.",
    devices = { "Устройств: $it" },
)

val NB_AR = NearbyStrings(
    title = "الشبكات القريبة", myNetworks = "شبكاتي",
    count = { "$it شبكة" }, updated = { "آخر تحديث $it" },
    rescan = "إعادة المسح", scanning = "جارٍ المسح…",
    rescanTitle = "البحث عن الشبكات؟",
    rescanText = "أثناء المسح يتوقف Wi-Fi في الراوتر لبضع ثوانٍ، وقد تفقد الأجهزة المتصلة الاتصال للحظة.",
    scan = "مسح",
    empty = "لا توجد لدى الراوتر قائمة بالشبكات القريبة بعد. اضغط إعادة المسح.",
    noRadio = "شغّل شبكة Wi-Fi لرؤية الشبكات من حولها.",
    showList = { "عرض الكل ($it)" }, hideList = "إخفاء القائمة",
    hidden = "(مخفية)", open = "مفتوحة", yours = "شبكتك", ch = "قناة",
    devices = { "الأجهزة: $it" },
)

private fun bandName(b: String) = when (b) {
    "2" -> "2.4 GHz"
    "6" -> "6 GHz"
    else -> "5 GHz"
}

/** Hill colors for neighbours; the router's own networks use the theme's primary color. */
private val HILLS_LIGHT = listOf(0xFFB4622A, 0xFF2E7D32, 0xFF7A5FA8, 0xFF00838F, 0xFFAD1457, 0xFF6D4C41, 0xFF3949AB, 0xFFC62828, 0xFF558B2F, 0xFFEF6C00)
private val HILLS_DARK = listOf(0xFFFFB68E, 0xFF81C784, 0xFFCDB8F5, 0xFF4DD0E1, 0xFFF48FB1, 0xFFBCAAA4, 0xFF9FA8DA, 0xFFEF9A9A, 0xFFAED581, 0xFFFFB74D)

@Composable
private fun hillColors(): List<Color> {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return (if (dark) HILLS_DARK else HILLS_LIGHT).map { Color(it) }
}

private fun NearbyNetwork.key() = bssid.ifEmpty { "$ssid/$channel" }

/**
 * "Nearby networks": every network the router hears as a hill over the channels it takes up,
 * as tall as its signal; the router's own networks stand out in the theme color. Below the
 * graph, a list of the same networks opens with the arrow. Tapping a hill or a row highlights it.
 * Opening the tab only reads what the radios already found; "Scan again" (after a warning,
 * since WiFi pauses meanwhile) makes them look again.
 */
@Composable
fun NearbyCard(api: RouterApi, refreshTick: Int, modifier: Modifier = Modifier) {
    val nb = LocalStrings.current.nb
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var nets by remember { mutableStateOf<List<NearbyNetwork>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var updatedAt by remember { mutableLongStateOf(0L) }
    var askScan by remember { mutableStateOf(false) }
    var bandSel by rememberSaveable { mutableStateOf<String?>(null) }
    var showList by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }

    fun load(rescan: Boolean) {
        if (busy) return
        busy = true
        scanning = rescan
        scope.launch {
            try {
                nets = api.nearbyNetworks(rescan)
                updatedAt = System.currentTimeMillis()
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: e.toString()
            } finally {
                busy = false
                scanning = false
            }
        }
    }
    LaunchedEffect(refreshTick) { load(false) }

    val list = nets
    val bands = list?.map { it.band }?.distinct()?.sorted().orEmpty()
    val band = bandSel?.takeIf { it in bands } ?: list?.firstOrNull { it.mine }?.band ?: bands.firstOrNull()
    val inBand = list.orEmpty().filter { it.band == band }
    val colors = hillColors()
    // a color per neighbour, kept while switching bands
    val colorOf: (NearbyNetwork) -> Color = { n ->
        if (n.mine) cs.primary else {
            val i = list.orEmpty().filter { !it.mine }.indexOf(n)
            colors[(if (i < 0) 0 else i) % colors.size]
        }
    }

    Card(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    ) {
        Column(
            Modifier.padding(20.dp).animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Outlined.Radar, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(nb.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val sub = when {
                        scanning -> nb.scanning
                        list == null -> ""
                        else -> {
                            val time = android.text.format.DateFormat.getTimeFormat(ctx).format(java.util.Date(updatedAt))
                            nb.count(list.count { !it.mine }) + " · " + nb.updated(time)
                        }
                    }
                    if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                // the arrows keep turning while the radios look around
                val spin = rememberInfiniteTransition(label = "scan")
                val turn by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "turn")
                IconButton(onClick = { askScan = true }, enabled = !busy) {
                    Icon(Icons.Outlined.Refresh, nb.rescan, Modifier.rotate(if (scanning) turn else 0f))
                }
            }
            if (busy && list == null || scanning) LinearProgressIndicator(Modifier.fillMaxWidth(), strokeCap = StrokeCap.Round)

            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error) }
            if (list != null) {
                if (list.isEmpty()) {
                    Text(nb.noRadio, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                } else {
                    if (bands.size > 1) {
                        ConnectedToggle(bands.map { bandName(it) }, bands.indexOf(band)) { bandSel = bands[it]; selected = null }
                    }
                    if (band != null) NearbyHills(inBand, band, selected, colorOf) { k -> selected = if (selected == k) null else k }
                    if (list.none { !it.mine }) {
                        Text(nb.empty, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    } else {
                        // the arrow under the graph opens the list of the networks drawn above
                        val turn by animateFloatAsState(if (showList) 180f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "chev")
                        Row(
                            Modifier.fillMaxWidth().clip(CircleShape).clickable { showList = !showList }.padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (showList) nb.hideList else nb.showList(inBand.size), style = MaterialTheme.typography.labelLarge, color = cs.primary)
                            Icon(Icons.Outlined.ExpandMore, null, Modifier.rotate(turn), tint = cs.primary)
                        }
                        AnimatedVisibility(showList, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                inBand.forEach { n -> NearbyRow(n, colorOf(n), n.key() == selected) { selected = if (selected == n.key()) null else n.key() } }
                            }
                        }
                    }
                }
            }
        }
    }

    if (askScan) {
        AlertDialog(
            onDismissRequest = { askScan = false },
            icon = { Icon(Icons.Outlined.Radar, null) },
            title = { Text(nb.rescanTitle) },
            text = { Text(nb.rescanText) },
            confirmButton = { TextButton(onClick = { askScan = false; load(true) }) { Text(nb.scan) } },
            dismissButton = { TextButton(onClick = { askScan = false }) { Text(LocalStrings.current.cancel) } },
        )
    }
}

@Composable
private fun NearbyRow(n: NearbyNetwork, color: Color, picked: Boolean, onClick: () -> Unit) {
    val nb = LocalStrings.current.nb
    val cs = MaterialTheme.colorScheme
    val bg by androidx.compose.animation.animateColorAsState(if (picked) cs.secondaryContainer else Color.Transparent, label = "row")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    n.ssid.ifEmpty { nb.hidden },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (n.mine) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (n.mine) {
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary) {
                        Text(nb.yours, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp))
                    }
                }
            }
            val sec = when (n.security) {
                "" -> null
                "open" -> nb.open
                else -> n.security.uppercase()
            }
            Text(
                ltr(listOfNotNull("${nb.ch} ${n.channel}", "${n.widthMhz} MHz", sec).joinToString(" · ")),
                style = MaterialTheme.typography.bodySmall, color = if (n.security == "open") cs.error else cs.onSurfaceVariant,
            )
        }
        n.rssi?.let { r ->
            // the same fixed green as the "On" pill, whatever the palette
            val good = if (cs.surface.luminance() < 0.5f) Color(0xFF66BB6A) else Color(0xFF2E7D32)
            val q = when {
                r >= -60 -> good
                r >= -75 -> warmTextColor()
                else -> cs.error
            }
            Text(ltr("$r dBm"), style = MaterialTheme.typography.labelLarge, color = q)
        }
    }
}

/** A network name waiting for a place over its hill; lower [rank] goes first. */
private class Tag(val rank: Int, val name: String, val x: Float, val peak: Float, val color: Color)

/** Back-out easing: overshoots a little past 1 and settles, like a spring. */
private fun backOut(p: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val x = p - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}

/**
 * The networks of one band as hills: across the channels each one takes up (a 20 MHz channel
 * spreads two channel numbers either way), as high as its signal (-95 to -30 dBm). They rise one
 * after another, weakest first, with a springy overshoot.
 */
@Composable
private fun NearbyHills(list: List<NearbyNetwork>, band: String, selected: String?, colorOf: (NearbyNetwork) -> Color, onPick: (String) -> Unit) {
    val nb = LocalStrings.current.nb
    val cs = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    // weakest first, so strong hills and the router's own are drawn on top
    // (a neighbour with no signal reading has no height to draw; it stays in the list)
    val order = remember(list) { list.filter { it.mine || it.rssi != null }.sortedBy { if (it.mine) 1000 else it.rssi!! + 200 } }
    val step = 0.07f
    val total = 0.55f + step * (order.size - 1).coerceAtLeast(0).coerceAtMost(8)
    val t = remember { Animatable(0f) }
    LaunchedEffect(order.map { it.key() }, band) {
        t.snapTo(0f)
        t.animateTo(total, tween((total * 1100).toInt(), easing = LinearEasing))
    }
    val focus by animateFloatAsState(if (selected != null) 1f else 0f, tween(250), label = "focus")
    val (lo, hi, ticks) = when (band) {
        "2" -> Triple(-1.0, 15.0, listOf(1, 6, 11, 13))
        "6" -> Triple(-6.0, 238.0, listOf(1, 37, 69, 101, 133, 165, 197, 229))
        else -> Triple(30.0, maxOf(170.0, (list.maxOfOrNull { it.center + it.widthMhz / 10.0 } ?: 0.0) + 2), listOf(36, 52, 100, 132, 149, 165))
    }
    val grid = cs.outlineVariant
    val axis = cs.outline
    val tickStyle = TextStyle(fontSize = 10.sp, color = cs.onSurfaceVariant)
    val dbStyle = TextStyle(fontSize = 9.sp, color = cs.outline)
    val pickedKey = selected

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .pointerInput(order, band) {
                detectTapGestures { p ->
                    val w = size.width.toFloat()
                    val bottom = size.height - 18.dp.toPx()
                    val top = 14.dp.toPx()
                    fun x(c: Double) = ((c - lo) / (hi - lo) * w).toFloat()
                    fun y(r: Int?) = bottom - ((r ?: -30).coerceIn(-95, -30) + 95) / 65f * (bottom - top)
                    // the hill under the finger whose top is nearest to it
                    val hit = order.filter { n ->
                        val hw = (x(n.center + n.widthMhz / 10.0) - x(n.center - n.widthMhz / 10.0)) / 2
                        kotlin.math.abs(p.x - x(n.center)) <= hw && p.y >= y(n.rssi) - 12.dp.toPx()
                    }.minByOrNull { kotlin.math.abs(p.y - y(it.rssi)) }
                    hit?.let { onPick(it.key()) } ?: selected?.let { onPick(it) }
                }
            },
    ) {
        val w = size.width
        val bottom = size.height - 18.dp.toPx()
        val top = 14.dp.toPx()
        fun x(c: Double) = ((c - lo) / (hi - lo) * w).toFloat()
        fun y(r: Int?) = bottom - ((r ?: -30).coerceIn(-95, -30) + 95) / 65f * (bottom - top)

        // signal levels
        for (db in listOf(-50, -70, -90)) {
            val yy = y(db)
            drawLine(grid, Offset(0f, yy), Offset(w, yy), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx())))
            val tl = measurer.measure("$db", dbStyle)
            drawText(tl, topLeft = Offset(w - tl.size.width, yy - tl.size.height))
        }

        val tags = mutableListOf<Tag>()
        order.forEachIndexed { i, n ->
            val start = step * minOf(i, 8)
            val p = ((t.value - start) / 0.55f).coerceIn(0f, 1f)
            if (p <= 0f) return@forEachIndexed
            val k = backOut(p)
            val c = colorOf(n)
            val cx = x(n.center)
            val hw = (x(n.center + n.widthMhz / 10.0) - x(n.center - n.widthMhz / 10.0)) / 2
            val peak = bottom - (bottom - y(n.rssi)) * k
            val path = Path().apply {
                moveTo(cx - hw, bottom)
                cubicTo(cx - hw * 0.3f, bottom, cx - hw * 0.6f, peak, cx, peak)
                cubicTo(cx + hw * 0.6f, peak, cx + hw * 0.3f, bottom, cx + hw, bottom)
                close()
            }
            val dim = if (pickedKey != null && n.key() != pickedKey) 1f - 0.75f * focus else 1f
            val hot = n.mine || n.key() == pickedKey
            drawPath(path, c.copy(alpha = (if (hot) 0.5f else 0.16f) * dim))
            drawPath(path, c.copy(alpha = dim), style = Stroke((if (hot) 2.5f else 1.3f).dp.toPx()))

            if (p > 0.6f && (hot || (pickedKey == null && (n.rssi ?: -100) > -75))) {
                val rank = when {
                    n.key() == pickedKey -> 0
                    n.mine -> 1
                    else -> 200 - (n.rssi ?: -100)
                }
                tags += Tag(rank, n.ssid.ifEmpty { nb.hidden }, cx, peak, c.copy(alpha = dim))
            }
        }

        // names over the picked hill, the router's own and the strongest ones, while there's room:
        // a name that would cover another one moves above it, or is left out
        val placed = mutableListOf<androidx.compose.ui.geometry.Rect>()
        val gap = 2.dp.toPx()
        for (tag in tags.sortedBy { it.rank }) {
            val name = if (tag.name.length > 16) tag.name.take(15) + "…" else tag.name
            val tl = measurer.measure(name, TextStyle(fontSize = 10.sp, color = tag.color, fontWeight = FontWeight.SemiBold))
            val lx = (tag.x - tl.size.width / 2f).coerceIn(0f, w - tl.size.width)
            var ly = (tag.peak - tl.size.height - 2.dp.toPx()).coerceAtLeast(0f)
            var r = androidx.compose.ui.geometry.Rect(lx, ly, lx + tl.size.width, ly + tl.size.height)
            placed.firstOrNull { it.inflate(gap).overlaps(r) }?.let { other ->
                ly = other.top - tl.size.height - gap * 2
                r = androidx.compose.ui.geometry.Rect(lx, ly, lx + tl.size.width, ly + tl.size.height)
            }
            if (ly < 0f || placed.any { it.inflate(gap).overlaps(r) } || placed.size >= 6) continue
            placed += r
            drawText(tl, topLeft = Offset(lx, ly))
        }

        drawLine(axis, Offset(0f, bottom), Offset(w, bottom), 1.dp.toPx())
        for (c in ticks) {
            val tl = measurer.measure("$c", tickStyle)
            val cx = x(c.toDouble()).coerceIn(tl.size.width / 2f, w - tl.size.width / 2f)
            drawText(tl, topLeft = Offset(cx - tl.size.width / 2f, bottom + 3.dp.toPx()))
        }
    }
}
