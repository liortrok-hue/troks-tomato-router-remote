package com.troks.tomatorouters.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.troks.tomatorouters.data.FirmwareFileProblem
import com.troks.tomatorouters.data.FirmwareInfo
import com.troks.tomatorouters.data.RouterApi
import com.troks.tomatorouters.data.UpgradeResult
import com.troks.tomatorouters.data.checkFirmwareFile
import com.troks.tomatorouters.data.firmwareSite
import com.troks.tomatorouters.data.firmwareInfo
import com.troks.tomatorouters.data.upgradeFirmware
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A firmware file picked on the phone. */
private class PickedFile(val uri: Uri, val name: String, val size: Long)

/** Where an upgrade from the phone stands. */
private sealed interface Upgrade {
    class Sending(val sent: Long, val total: Long) : Upgrade
    data object Preparing : Upgrade
    class Done(val result: UpgradeResult) : Upgrade
    data object Failed : Upgrade
}

/**
 * Manage > Router firmware: the update check (installed version, newer version, check now) and
 * Administration > Upgrade from the phone, with a clear note that the web interface is the better way.
 */
@Composable
internal fun FirmwarePage(api: RouterApi, fw: FirmwareUpdateState, onBack: () -> Unit) {
    val s = LocalStrings.current
    val u = s.fw.up
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val info = rememberLoadState { api.firmwareInfo() }
    LaunchedEffect(Unit) { info.reload() }

    var file by remember { mutableStateOf<PickedFile?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var upgrade by remember { mutableStateOf<Upgrade?>(null) }
    val webUpgrade = api.client.webUrl?.let { "$it/admin-upgrade.asp" }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) file = describe(context, picked)
    }

    ManagePage(u.title, onBack) {
        val data = info.data
        StatusCard(data, fw, Modifier.riseIn(0)) { fw.checkNow(scope) }
        WebFirstCard(Modifier.riseIn(1), webUpgrade?.let { { uri.openUri(it) } })

        info.error?.let { ErrorBox(it, info::reload) }
        if (data == null) {
            if (info.error == null) LoadingBox(info::reload)
            return@ManagePage
        }
        SectionCard(u.section, Modifier.riseIn(2), icon = Icons.Outlined.SystemUpdateAlt) {
            if (data.currentFile.isNotEmpty()) InfoRow(u.currentFile, data.currentFile)
            // FreshTomato keeps the image in RAM; Tomato64 unpacks it on its disk
            if (data.tomato64) data.freeDisk?.let { InfoRow(u.freeDisk, ltr(formatBytes(it.toDouble()))) }
            else data.freeRam?.let { InfoRow(u.freeRam, ltr(formatBytes(it.toDouble()))) }
            if (data.remoteUpgradeOff) NoteRow(Icons.Outlined.ErrorOutline, u.remoteOff)
            if (data.jffsBlocks) {
                WarningNote(u.jffs)
                return@SectionCard
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

            val f = file
            val verdict = f?.let { checkFirmwareFile(it.name, it.size, data) }
            val problem = verdict?.problem
            if (f == null) {
                Text(
                    u.fileHint(expectedFileKind(data), firmwareSite(data.tomato64).removePrefix("https://").trimEnd('/')),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val free = (if (data.tomato64) data.freeDisk else data.freeRam)?.let { formatBytes(it.toDouble()) }.orEmpty()
                FileChip(f, data.currentFile, problem?.let { u.problem(it, free) }, matches = verdict?.matchesModel == true)
                if (problem == null) verdict?.warnings?.forEach { WarningNote(u.warning(it)) }
            }
            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.FileOpen, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(if (f == null) u.chooseFile else u.changeFile)
            }
            Button(
                onClick = { confirm = true },
                enabled = f != null && problem == null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Icon(Icons.Outlined.SystemUpdate, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(u.upgrade, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    val f = file
    val t64 = info.data?.tomato64 == true
    if (confirm && f != null) {
        val warnings = info.data?.let { checkFirmwareFile(f.name, f.size, it).warnings }.orEmpty()
        ConfirmUpgradeDialog(
            f.name, t64, warnings.map(u.warning),
            onWeb = webUpgrade?.let { { confirm = false; uri.openUri(it) } },
            onDismiss = { confirm = false },
        ) {
            confirm = false
            startUpgrade(scope, api, context, f) { upgrade = it }
        }
    }
    upgrade?.let { st -> UpgradeDialog(st, t64) { upgrade = null; info.reload() } }
}

/** What the router page asks for: FreshTomato .bin / .trx / .chk; Tomato64 by model (fwExpectedExt). */
private fun expectedFileKind(data: FirmwareInfo): String =
    (checkFirmwareFile("x", 0, data).problem as? FirmwareFileProblem.Extension)?.expected ?: ".bin / .trx"

private fun describe(context: android.content.Context, uri: Uri): PickedFile {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "firmware"
    var size = -1L
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            c.getString(0)?.let { name = it }
            if (!c.isNull(1)) size = c.getLong(1)
        }
    }
    return PickedFile(uri, name, size)
}

private fun startUpgrade(
    scope: CoroutineScope,
    api: RouterApi,
    context: android.content.Context,
    f: PickedFile,
    set: (Upgrade) -> Unit,
) {
    set(Upgrade.Sending(0, f.size))
    scope.launch {
        val result = try {
            api.upgradeFirmware(
                f.name, f.size,
                open = { context.contentResolver.openInputStream(f.uri) ?: throw java.io.IOException("can't open ${f.name}") },
            ) { sent -> set(if (sent >= f.size) Upgrade.Preparing else Upgrade.Sending(sent, f.size)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        set(if (result == null) Upgrade.Failed else Upgrade.Done(result))
    }
}

/** Installed version, the newer one if the router found it, and "Check now". */
@Composable
private fun StatusCard(data: FirmwareInfo?, fw: FirmwareUpdateState, modifier: Modifier, onCheck: () -> Unit) {
    val s = LocalStrings.current
    val u = s.fw.up
    val cs = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    val check = fw.check
    val latest = check?.latest
    val version = data?.version ?: check?.current.orEmpty()
    Card(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Outlined.Router, container = cs.primary, content = cs.onPrimary, size = 52.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(u.installed, style = MaterialTheme.typography.labelLarge, color = cs.onPrimaryContainer.copy(alpha = 0.75f))
                    Text(
                        ltr(version.substringBefore(' ').ifEmpty { "…" }),
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    )
                    val sub = listOfNotNull(data?.model?.takeIf { it.isNotEmpty() }, version.substringAfter(' ', "").takeIf { it.isNotEmpty() })
                    if (sub.isNotEmpty()) {
                        Text(sub.joinToString(" · ") { ltr(it) }, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (latest != null) {
                Surface(shape = RoundedCornerShape(20.dp), color = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlowIcon(Icons.Outlined.SystemUpdate)
                        Spacer(Modifier.width(12.dp))
                        Text(s.fw.banner("${check.firmwareName} $latest"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        FilledTonalButton(onClick = { uri.openUri(check.downloadUrl) }) {
                            Icon(Icons.Outlined.OpenInNew, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.fw.download)
                        }
                    }
                }
            } else if (check != null && check.supported) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (check.notify) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (check.notify) s.fw.upToDate else s.fw.notifyOff, style = MaterialTheme.typography.bodyMedium)
                }
            } else if (check == null) {
                Text(u.notChecked, style = MaterialTheme.typography.bodyMedium)
            }
            if (check == null || check.supported) {
                OutlinedButton(
                    onClick = onCheck,
                    border = BorderStroke(1.dp, cs.onPrimaryContainer.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.onPrimaryContainer),
                ) {
                    Icon(Icons.Outlined.Refresh, null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(u.checkNow)
                }
            }
        }
    }
}

/** The recommendation to upgrade through the router's web interface, shown first. */
@Composable
private fun WebFirstCard(modifier: Modifier, onOpenWeb: (() -> Unit)?) {
    val u = LocalStrings.current.fw.up
    val cs = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "warn")
    val glow by pulse.animateFloat(0.25f, 0.6f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "glow")
    Card(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = cs.errorContainer, contentColor = cs.onErrorContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(cs.error.copy(alpha = glow * 0.35f)))
                    IconBadge(Icons.Outlined.WarningAmber, container = cs.error, content = cs.onError, size = 40.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text(u.warnTitle, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(u.warnBody, style = MaterialTheme.typography.bodyMedium)
            if (onOpenWeb != null) {
                Button(
                    onClick = onOpenWeb,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.onErrorContainer, contentColor = cs.errorContainer),
                ) {
                    Icon(Icons.Outlined.Language, null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(u.openWeb)
                }
            }
        }
    }
}

/** The picked file, with the letters that differ from the installed file's name marked (as the router page does). */
@Composable
private fun FileChip(f: PickedFile, current: String, problem: String?, matches: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (problem != null) cs.errorContainer else cs.secondaryContainer,
        contentColor = if (problem != null) cs.onErrorContainer else cs.onSecondaryContainer,
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.InsertDriveFile, null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ltr(f.name), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (f.size >= 0) Text(ltr(formatBytes(f.size.toDouble())), style = MaterialTheme.typography.bodySmall)
                if (problem != null) Text(problem, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                else if (matches) Text("✓ " + LocalStrings.current.fw.up.matchesRouter, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                if (problem == null && current.isNotEmpty() && f.name.equals(current, ignoreCase = true)) {
                    Text(LocalStrings.current.fw.up.currentFile, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun NoteRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GlowIcon(icon: ImageVector) {
    val t = rememberInfiniteTransition(label = "glow")
    val scale by t.animateFloat(1f, 1.12f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "scale")
    Icon(icon, null, Modifier.graphicsLayer { scaleX = scale; scaleY = scale })
}

/** Last stop before upgrading: the web-interface advice again, what will happen, and an explicit "I understand". */
@Composable
private fun ConfirmUpgradeDialog(name: String, tomato64: Boolean, warnings: List<String>, onWeb: (() -> Unit)?, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val s = LocalStrings.current
    val u = s.fw.up
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { IconBadge(Icons.Outlined.WarningAmber, container = cs.errorContainer, content = cs.onErrorContainer, size = 56.dp) },
        title = { Text(u.confirmTitle, textAlign = TextAlign.Center) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(16.dp), color = cs.errorContainer, contentColor = cs.onErrorContainer) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(u.warnBody, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (onWeb != null) {
                            TextButton(onClick = onWeb, contentPadding = ButtonDefaults.TextButtonWithIconContentPadding) {
                                Icon(Icons.Outlined.Language, null, Modifier.size(16.dp), tint = cs.onErrorContainer)
                                Spacer(Modifier.width(6.dp))
                                Text(u.openWeb, color = cs.onErrorContainer)
                            }
                        }
                    }
                }
                Text(u.confirmBody(name), style = MaterialTheme.typography.bodyMedium)
                warnings.forEach { WarningNote(it) }
                if (tomato64) Text(u.confirmStreaming, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = cs.error)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, colors = ButtonDefaults.textButtonColors(contentColor = cs.error)) {
                Text(u.understand, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

/** Progress while sending and while the router prepares, then the result. Can't be closed while it runs. */
@Composable
private fun UpgradeDialog(st: Upgrade, tomato64: Boolean, onClose: () -> Unit) {
    val u = LocalStrings.current.fw.up
    val cs = MaterialTheme.colorScheme
    val running = st is Upgrade.Sending || st is Upgrade.Preparing
    if (running) {
        BackHandler {}
        // keep the screen on: a phone going to sleep would cut the upload
        val view = LocalView.current
        DisposableEffect(Unit) {
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
    }
    var seconds by remember { mutableLongStateOf(0) }
    LaunchedEffect(running) { while (running) { delay(1000); seconds++ } }

    AlertDialog(
        onDismissRequest = { if (!running) onClose() },
        properties = DialogProperties(dismissOnBackPress = !running, dismissOnClickOutside = false),
        icon = {
            when (st) {
                is Upgrade.Done -> when (st.result) {
                    is UpgradeResult.Started -> IconBadge(Icons.Outlined.CheckCircle, container = cs.primaryContainer, content = cs.onPrimaryContainer, size = 56.dp)
                    UpgradeResult.NoAnswer -> IconBadge(Icons.Outlined.WarningAmber, container = cs.tertiaryContainer, content = cs.onTertiaryContainer, size = 56.dp)
                    is UpgradeResult.Refused -> IconBadge(Icons.Outlined.ErrorOutline, container = cs.errorContainer, content = cs.onErrorContainer, size = 56.dp)
                }
                Upgrade.Failed -> IconBadge(Icons.Outlined.ErrorOutline, container = cs.errorContainer, content = cs.onErrorContainer, size = 56.dp)
                else -> IconBadge(Icons.Outlined.SystemUpdate, container = cs.primaryContainer, content = cs.onPrimaryContainer, size = 56.dp)
            }
        },
        title = {
            Text(
                when (st) {
                    is Upgrade.Sending -> u.uploading
                    Upgrade.Preparing -> if (tomato64) u.writing else u.preparing
                    is Upgrade.Done -> when (st.result) {
                        is UpgradeResult.Started -> u.doneTitle
                        UpgradeResult.NoAnswer -> u.noAnswerTitle
                        is UpgradeResult.Refused -> u.refusedTitle
                    }
                    Upgrade.Failed -> u.failedTitle
                },
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (st) {
                    is Upgrade.Sending -> {
                        val p = if (st.total > 0) (st.sent.toFloat() / st.total).coerceIn(0f, 1f) else 0f
                        val shown by animateFloatAsState(p, label = "progress")
                        LinearProgressIndicator(progress = { shown }, Modifier.fillMaxWidth().height(8.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                        Text(ltr("${(p * 100).toInt()}% · ${formatBytes(st.sent.toDouble())} / ${formatBytes(st.total.toDouble())}"), style = MaterialTheme.typography.bodyMedium)
                    }
                    Upgrade.Preparing -> CircularProgressIndicator()
                    is Upgrade.Done -> Text(
                        when (val r = st.result) {
                            is UpgradeResult.Started -> r.note?.let { u.doneBody + "\n\n" + u.routerSays(it) } ?: u.doneBody
                            UpgradeResult.NoAnswer -> u.noAnswerBody
                            is UpgradeResult.Refused -> u.refusedBody(r.message)
                        },
                        textAlign = TextAlign.Center,
                    )
                    Upgrade.Failed -> Text(u.failedBody, textAlign = TextAlign.Center)
                }
                AnimatedVisibility(running, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ltr("%d:%02d".format(seconds / 60, seconds % 60)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(u.dontInterrupt, style = MaterialTheme.typography.bodySmall, color = cs.error, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    }
                }
            }
        },
        confirmButton = { if (!running) TextButton(onClick = onClose) { Text(u.ok) } },
    )
}
