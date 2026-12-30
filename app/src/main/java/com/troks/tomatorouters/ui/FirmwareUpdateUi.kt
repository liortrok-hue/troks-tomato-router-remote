package com.troks.tomatorouters.ui

import android.content.SharedPreferences
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.troks.tomatorouters.data.FirmwareCheck
import com.troks.tomatorouters.data.RouterApi
import com.troks.tomatorouters.data.enableFirmwareCheck
import com.troks.tomatorouters.data.firmwareCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The router's firmware update state for one connection. [load] reads the router's last daily check
 * when the app connects; the popup shows once for every new version (per profile). [checkNow] is the
 * "Check for router updates" button: the router asks the FreshTomato project right away.
 */
class FirmwareUpdateState(
    private val api: RouterApi,
    private val prefs: SharedPreferences,
    private val profileKey: String,
) {
    sealed interface Manual {
        data object Checking : Manual
        data object Failed : Manual
        class Done(val check: FirmwareCheck) : Manual
    }

    var check by mutableStateOf<FirmwareCheck?>(null)
        private set
    /** The "new version" popup is open. */
    var popup by mutableStateOf(false)
    /** The manual check's dialog, or null when it is closed. */
    var manual by mutableStateOf<Manual?>(null)

    /** Asks the app to show Manage > Check & upgrade firmware (the Manage tab takes it and clears it). */
    var openPage by mutableStateOf(false)

    /** Closes any update dialog and goes to the firmware page. */
    fun goToPage() {
        if (popup) dismiss()
        manual = null
        openPage = true
    }

    private val seenKey get() = "fw_seen_$profileKey"

    suspend fun load() {
        val c = runCatching { api.firmwareCheck() }.getOrNull() ?: return
        check = c
        val v = c.latest
        if (v != null && prefs.getString(seenKey, null) != v) popup = true
    }

    /** The popup was answered: it doesn't open again by itself until an even newer version. */
    fun dismiss() {
        check?.latest?.let { prefs.edit().putString(seenKey, it).apply() }
        popup = false
    }

    fun checkNow(scope: CoroutineScope) = run(scope) { api.firmwareCheck(now = true) }

    fun turnOn(scope: CoroutineScope) = run(scope) { api.enableFirmwareCheck() }

    private fun run(scope: CoroutineScope, block: suspend () -> FirmwareCheck) {
        manual = Manual.Checking
        scope.launch {
            manual = runCatching { block() }
                .onSuccess { check = it }
                .fold({ Manual.Done(it) }, { Manual.Failed })
        }
    }
}

/** Every dialog of the update check: the popup, and the manual check (checking / result). */
@Composable
fun FirmwareDialogs(state: FirmwareUpdateState, scope: CoroutineScope) {
    val f = LocalStrings.current.fw
    val download = { state.dismiss(); state.goToPage() }
    val c = state.check
    if (state.popup && c?.latest != null) {
        UpdateAvailableDialog(c, onDownload = download, onLater = state::dismiss)
    }
    when (val m = state.manual) {
        null -> {}
        FirmwareUpdateState.Manual.Checking -> AlertDialog(
            onDismissRequest = { state.manual = null },
            icon = { CircularProgressIndicator(Modifier.size(40.dp)) },
            title = { Text(f.checking, textAlign = TextAlign.Center) },
            confirmButton = {},
        )
        FirmwareUpdateState.Manual.Failed -> InfoDialog(Icons.Outlined.ErrorOutline, f.failed, null, error = true) { state.manual = null }
        is FirmwareUpdateState.Manual.Done -> {
            val r = m.check
            when {
                !r.supported -> InfoDialog(Icons.Outlined.Info, f.unsupported, f.unsupportedBody) { state.manual = null }
                r.latest != null -> UpdateAvailableDialog(r, onDownload = download, onLater = { state.dismiss(); state.manual = null })
                !r.notify -> AlertDialog(
                    onDismissRequest = { state.manual = null },
                    icon = { PopBadge(Icons.Outlined.NotificationsOff, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) },
                    title = { Text(f.notifyOff, textAlign = TextAlign.Center) },
                    text = { Text(f.notifyOffBody) },
                    confirmButton = { Button(onClick = { state.turnOn(scope) }) { Text(f.turnOn) } },
                    dismissButton = { TextButton(onClick = { state.manual = null }) { Text(f.later) } },
                )
                else -> InfoDialog(Icons.Outlined.CheckCircle, f.upToDate, r.current.takeIf { it.isNotBlank() }?.let { f.upToDateBody("${r.firmwareName} $it") }) { state.manual = null }
            }
        }
    }
}

/**
 * "Router update available": the icon pops in with a spring and keeps a soft pulse, the version
 * change is shown as two chips with an arrow, then Download (freshtomato.org) or Later.
 */
@Composable
private fun UpdateAvailableDialog(c: FirmwareCheck, onDownload: () -> Unit, onLater: () -> Unit) {
    val f = LocalStrings.current.fw
    val cs = MaterialTheme.colorScheme
    val latest = c.latest ?: return
    AlertDialog(
        onDismissRequest = onLater,
        icon = { PopBadge(Icons.Outlined.SystemUpdate, cs.tertiaryContainer, cs.onTertiaryContainer, pulse = true) },
        title = { Text(f.title, textAlign = TextAlign.Center) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(f.body("${c.firmwareName} $latest", c.current), textAlign = TextAlign.Center)
                if (c.current.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VersionChip(c.current, cs.surfaceContainerHighest, cs.onSurfaceVariant)
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            null,
                            Modifier.padding(horizontal = 10.dp).size(20.dp),
                            tint = cs.onSurfaceVariant,
                        )
                        VersionChip(latest, cs.tertiary, cs.onTertiary)
                    }
                }
                Text(f.howTo(c.downloadUrl.removePrefix("https://").trimEnd('/')), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        },
        confirmButton = {
            Button(onClick = onDownload) {
                Icon(Icons.Outlined.SystemUpdate, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(f.open)
            }
        },
        dismissButton = { TextButton(onClick = onLater) { Text(f.later) } },
    )
}

@Composable
private fun InfoDialog(icon: ImageVector, title: String, body: String?, error: Boolean = false, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onClose,
        icon = {
            if (error) PopBadge(icon, cs.errorContainer, cs.onErrorContainer)
            else PopBadge(icon, cs.primaryContainer, cs.onPrimaryContainer)
        },
        title = { Text(title, textAlign = TextAlign.Center) },
        text = body?.let { { Text(it, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) } },
        confirmButton = { TextButton(onClick = onClose) { Text(LocalStrings.current.close) } },
    )
}

/** A round icon that pops in with a bouncy spring; with [pulse] it keeps breathing gently. */
@Composable
private fun PopBadge(icon: ImageVector, container: Color, content: Color, pulse: Boolean = false) {
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow)) }
    val breath = if (pulse) {
        rememberInfiniteTransition(label = "pulse").animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "pulse",
        ).value
    } else 1f
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.size(64.dp).graphicsLayer {
            scaleX = pop.value * breath
            scaleY = pop.value * breath
        },
    ) {
        Icon(icon, null, Modifier.padding(16.dp))
    }
}

@Composable
private fun VersionChip(text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            "⁦$text⁩",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** The Overview's banner while a newer FreshTomato is out; tapping it opens the update popup. */
@Composable
fun FirmwareUpdateBanner(/** e.g. "Tomato64 2026.5" */ version: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val f = LocalStrings.current.fw
    val cs = MaterialTheme.colorScheme
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "glow",
    )
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = cs.tertiary,
                contentColor = cs.onTertiary,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(40.dp).graphicsLayer { scaleX = glow; scaleY = glow },
            ) { Icon(Icons.Outlined.SystemUpdate, null, Modifier.padding(9.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.banner(version), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(f.bannerSub, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(onClick = onClick) { Text(f.open) }
        }
    }
}
