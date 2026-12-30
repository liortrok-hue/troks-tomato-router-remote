package com.troks.tomatorouters.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.ui.draw.clip

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.troks.tomatorouters.data.LinkState
import com.troks.tomatorouters.data.networkChanges
import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle
import com.troks.tomatorouters.data.WanState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Public
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Wifi
import com.troks.tomatorouters.data.RouterApi
import com.troks.tomatorouters.data.MetricHistory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/** Corner radius of the header's bottom and the tab bar's top. */
private val BAR_CORNER = 24.dp
private data class TabItem(val label: String, val selected: ImageVector, val unselected: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(api: RouterApi, vm: AppViewModel) {
    val s = LocalStrings.current
    val tabs = listOf(
        TabItem(s.tabOverview, Icons.Filled.Preview, Icons.Outlined.Preview),
        TabItem(s.tabDevices, Icons.Filled.Devices, Icons.Outlined.Devices),
        TabItem(s.tabWifi, Icons.Filled.Wifi, Icons.Outlined.Wifi),
        TabItem(s.mon.tab, Icons.Filled.QueryStats, Icons.Outlined.QueryStats),
        TabItem(s.m.tab, Icons.Filled.Tune, Icons.Outlined.Tune),
        TabItem(s.tabTools, Icons.Filled.Build, Icons.Outlined.Build),
    )
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showProfiles by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // internet status pill + router uptime in the header, refreshed in the background on every tab
    var wan by remember { mutableStateOf<WanState?>(null) }
    var uptime by remember { mutableStateOf<Long?>(null) }
    // only while the app is on screen: nothing is polled once it goes to the background
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    // the connection itself: signs in again by itself when the phone leaves home or comes back
    val session = vm.session
    val link = session?.link?.collectAsState()?.value
    val context = LocalContext.current
    if (session != null) LaunchedEffect(session, lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            networkChanges(context.applicationContext).collect { session.onNetwork(it) }
        }
    }
    // a new connection (epoch) is checked at once
    LaunchedEffect(api, lifecycle, link?.epoch) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                runCatching { api.pulse() }.onSuccess { p ->
                    wan = p.wan
                    if (p.uptime != null) uptime = p.uptime
                    // the Overview's temperature graph fills up on every tab while the app is open
                    // the Monitor's "Router data" graphs, on the same poll
                    MetricHistory.record(context.applicationContext, vm.tempHistoryKey, p)
                }
                delay(15_000)
            }
        }
    }
    val toast: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }
    // the router's firmware update check: read once per connection, popup once per new version
    val fwState = remember(api) {
        FirmwareUpdateState(api, context.getSharedPreferences("firmware_update", android.content.Context.MODE_PRIVATE), vm.tempHistoryKey)
    }
    LaunchedEffect(fwState) { fwState.load() }
    LaunchedEffect(fwState.openPage) { if (fwState.openPage) tab = 4 }

    val cs = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            // Two rows: actions spread across the top, then the router icon with the page title and address.
            // Rounded bottom with a soft shadow, like the tab bar: the page scrolls in under it.
            Surface(
                color = cs.surfaceContainer,
                shadowElevation = 6.dp,
                modifier = Modifier.riseIn(0, fromTop = true),
                shape = RoundedCornerShape(bottomStart = BAR_CORNER, bottomEnd = BAR_CORNER),
            ) {
                Column(Modifier.fillMaxWidth().blend(LocalPaletteBlend.current?.bars).statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 8.dp)) {
                    // Donate at the start, icons at the end, status pill in the middle of the screen
                    // whenever it fits there (otherwise in the space left between them, shrinking if needed)
                    CenteredActionsRow(
                        start = { DonateButton(vm, toast) },
                        center = {
                            // not knowing the router's state, its last one is not shown
                            val state = when (link?.state) {
                                LinkState.RECONNECTING -> WanState.CONNECTING
                                LinkState.LOST -> WanState.DOWN
                                else -> wan
                            }
                            state?.let { WanStatusPill(it) }
                        },
                        end = {
                            Row {
                                IconButton(onClick = { showAbout = true }) { Icon(Icons.Outlined.Info, s.about) }
                                IconButton(onClick = { showSettings = true }) { Icon(Icons.Outlined.Settings, s.settings) }
                                IconButton(onClick = vm::logout) { Icon(Icons.AutoMirrored.Outlined.Logout, s.logout) }
                            }
                        },
                        // the header has 16dp padding at the start and 4dp at the end: shift so "center" is the screen's
                        centerShift = (-6).dp,
                    )
                    // one line: router icon + page title at the start, router address at the end
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(
                            Icons.Outlined.Router,
                            container = MaterialTheme.colorScheme.primaryContainer,
                            content = MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 36.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            tabs[tab].label,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        // tap the address to switch to another saved profile (signs out and connects to it)
                        val px = loginExtraStrings(vm.language)
                        val connected = vm.profiles.firstOrNull { it.id == vm.connectedProfileId }
                        val cs2 = MaterialTheme.colorScheme
                        // profile name in a tonal chip on top, the router address large under it, uptime last;
                        // tapping any of it opens the profile picker
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(enabled = vm.profiles.isNotEmpty(), onClickLabel = px.chooseProfile) { showProfiles = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            val chipName = when {
                                vm.isDemo -> s.demo
                                connected != null -> connected.displayName(px)
                                else -> null
                            }
                            if (chipName != null || vm.profiles.isNotEmpty()) Surface(
                                shape = CircleShape,
                                color = cs2.primaryContainer,
                                contentColor = cs2.onPrimaryContainer,
                            ) {
                                Row(Modifier.padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "⁨${chipName ?: px.chooseProfile}⁩",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (vm.profiles.isNotEmpty()) Icon(Icons.Outlined.ExpandMore, null, Modifier.size(16.dp))
                                    else Spacer(Modifier.width(4.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // globe: connected through the external address (remote access)
                                if (link?.via?.remote == true) {
                                    Icon(Icons.Outlined.Public, null, Modifier.size(14.dp), tint = cs2.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    "⁨" + (if (vm.isDemo) "10.0.0.1" else link?.via?.host ?: vm.login.host) + "⁩",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            // router uptime under the address (same poll as the status pill)
                            uptime?.let { up ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Timer, s.uptime, Modifier.size(13.dp), tint = cs2.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(formatUptime(up, s), style = MaterialTheme.typography.labelSmall, color = cs2.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            // rounded top with a soft shadow: the page scrolls in under it
            Surface(
                color = cs.surfaceContainer,
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(topStart = BAR_CORNER, topEnd = BAR_CORNER),
                modifier = Modifier.riseIn(2),
            ) {
            // a short line on the bar's top edge slides to the chosen tab, and a ring ripples out
            // of its indicator when it's picked (positions are taken from the icons as laid out)
            val iconCenters = remember { mutableStateMapOf<Int, Offset>() }
            var barOrigin by remember { mutableStateOf(Offset.Zero) }
            val lineX = remember { Animatable(0f) }
            var lineReady by remember { mutableStateOf(false) }
            val ring = remember { Animatable(1f) }
            var shownTab by remember { mutableIntStateOf(tab) }
            val target = iconCenters[tab]?.x
            LaunchedEffect(tab, target) {
                if (target == null) return@LaunchedEffect
                if (!lineReady) { lineX.snapTo(target); lineReady = true }
                else lineX.animateTo(target, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
            }
            LaunchedEffect(tab) {
                if (tab == shownTab) return@LaunchedEffect // first show: no ripple
                shownTab = tab
                ring.snapTo(0f)
                ring.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            }
            val accent = cs.primary
            Box(Modifier.blend(LocalPaletteBlend.current?.bars).onGloballyPositioned { barOrigin = it.positionInRoot() }) {
                NavigationBar(containerColor = Color.Transparent) {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            // unselected tabs hide their label, so the icon carries the name for TalkBack
                            icon = {
                                Icon(
                                    if (tab == i) t.selected else t.unselected,
                                    contentDescription = if (tab == i) null else t.label,
                                    modifier = Modifier.onGloballyPositioned { iconCenters[i] = it.boundsInRoot().center },
                                )
                            },
                            label = { Text(t.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            // 6 tabs: show the label only on the selected one so long words fit
                            alwaysShowLabel = false,
                        )
                    }
                }
                Canvas(Modifier.matchParentSize()) {
                    if (!lineReady) return@Canvas
                    // the line: 28 x 3dp, flat against the top edge with rounded ends below
                    val w = 28.dp.toPx()
                    val h = 3.dp.toPx()
                    drawRoundRect(
                        accent,
                        topLeft = Offset(lineX.value - barOrigin.x - w / 2, -h),
                        size = Size(w, h * 2),
                        cornerRadius = CornerRadius(h, h),
                    )
                    // the ring: grows from the indicator pill (64 x 32dp) and fades out
                    val t = ring.value
                    val c = iconCenters[tab]
                    if (t < 1f && c != null) {
                        val sc = 1f + 0.45f * t
                        val rw = 64.dp.toPx() * sc
                        val rh = 32.dp.toPx() * sc
                        val o = c - barOrigin
                        drawRoundRect(
                            accent.copy(alpha = 0.7f * (1f - t)),
                            topLeft = Offset(o.x - rw / 2, o.y - rh / 2),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(rh / 2, rh / 2),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
            }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        // The page starts at the bars' edges, so at rest its own 16dp padding keeps a gap under the
        // header and above the tab bar; while scrolling, content slides under them (and their shadow).
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (session != null && link != null) LinkBanner(session, link, toast)
            Box(Modifier.weight(1f).fillMaxWidth()) { CompositionLocalProvider(LocalLinkEpoch provides (link?.epoch ?: 0)) { when (tab) {
                0 -> DashboardScreen(api, fwState.check?.let { c -> c.latest?.let { "${c.firmwareName} $it" } }) { fwState.goToPage() }
                1 -> DevicesScreen(api, toast)
                2 -> WifiScreen(api, toast)
                3 -> MonitorScreen(api, toast, vm.tempHistoryKey)
                4 -> ManageScreen(api, toast, onLogout = vm::logout, firmware = fwState)
                5 -> ToolsScreen(api, initialHost = "", toast = toast)
            } } }
        }
    }

    if (showSettings) SettingsSheet(vm) { showSettings = false }
    if (showAbout) AboutDialog(onCheckRouter = { showAbout = false; fwState.goToPage() }) { showAbout = false }
    FirmwareDialogs(fwState, scope)
    if (showProfiles) ProfilePickerSheet(vm, loginExtraStrings(vm.language), onDismiss = { showProfiles = false }) { id ->
        showProfiles = false
        vm.switchProfile(id)
    }
}
/** Simple async loader for a screen's data. */
class LoadState<T>(private val scope: CoroutineScope, private val block: suspend () -> T) {
    var data by mutableStateOf<T?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<Throwable?>(null)
        private set

    fun reload() {
        if (loading) return
        scope.launch {
            loading = true
            error = null
            try {
                data = block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e
            } finally {
                loading = false
            }
        }
    }

    /** Background refresh: no spinner, and a failed attempt keeps the data already on screen. */
    private var quietBusy = false
    fun refreshQuietly() {
        if (loading || quietBusy) return
        quietBusy = true
        scope.launch {
            try {
                data = block()
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (data == null) error = e
            } finally {
                quietBusy = false
            }
        }
    }
}

/** Auto-refresh every [periodMs] while the screen is visible (paused when the app is in the background). */
@Composable
fun AutoRefresh(periodMs: Long = AUTO_REFRESH_MS, action: () -> Unit) {
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                delay(periodMs)
                action()
            }
        }
    }
}

/** Devices, Monitor and Overview refresh themselves this often. */
const val AUTO_REFRESH_MS = 30_000L

@Composable
fun <T> rememberLoadState(block: suspend () -> T): LoadState<T> {
    val scope = rememberCoroutineScope()
    val state = remember { LoadState(scope, block) }
    LaunchedEffect(Unit) { state.reload() }
    // the connection is back: what couldn't load before loads now
    val epoch = LocalLinkEpoch.current
    LaunchedEffect(epoch) { if (epoch > 0 && state.data == null && state.error != null) state.reload() }
    return state
}

/** Runs a one-off action and reports the result in a snackbar. */
fun CoroutineScope.runAction(
    toast: (String) -> Unit,
    s: Strings,
    success: String,
    onDone: () -> Unit = {},
    block: suspend () -> Unit,
) {
    launch {
        try {
            block()
            toast(success)
            onDone()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            toast(s.errorPrefix + friendlyError(e, s))
        }
    }
}

/**
 * One row with [start] and [end] pinned to the edges and [center] placed at the true middle
 * (plus [centerShift]) when it doesn't collide with them; otherwise it's centered in the gap between
 * them, and with very large fonts the start and center items shrink (their text ellipsizes).
 */
@Composable
private fun CenteredActionsRow(
    start: @Composable () -> Unit,
    center: @Composable () -> Unit,
    end: @Composable () -> Unit,
    centerShift: Dp = 0.dp,
) {
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            Box { start() }
            Box { center() }
            Box { end() }
        },
    ) { m, constraints ->
        val width = constraints.maxWidth
        val gap = 8.dp.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val e = m[2].measure(loose)
        val room = (width - e.width - 2 * gap).coerceAtLeast(0)
        val sNat = m[0].maxIntrinsicWidth(Int.MAX_VALUE)
        val cNat = m[1].maxIntrinsicWidth(Int.MAX_VALUE)
        // share the room only when both don't fit at their natural width
        val (sMax, cMax) = if (sNat + cNat <= room) sNat to cNat else {
            val half = room / 2
            if (sNat <= half) sNat to room - sNat else if (cNat <= half) room - cNat to cNat else half to room - half
        }
        val s = m[0].measure(loose.copy(maxWidth = sMax.coerceAtLeast(0)))
        val c = m[1].measure(loose.copy(maxWidth = cMax.coerceAtLeast(0)))
        val h = maxOf(s.height, c.height, e.height)
        val leftLimit = s.width + gap
        val rightLimit = width - e.width - gap
        val ideal = (width - c.width) / 2 + centerShift.roundToPx()
        val cx = if (ideal >= leftLimit && ideal + c.width <= rightLimit) ideal
        else (leftLimit + (rightLimit - leftLimit - c.width) / 2).coerceAtLeast(leftLimit)
        layout(width, h) {
            s.placeRelative(0, (h - s.height) / 2)
            c.placeRelative(cx, (h - c.height) / 2)
            e.placeRelative(width - e.width, (h - e.height) / 2)
        }
    }
}
