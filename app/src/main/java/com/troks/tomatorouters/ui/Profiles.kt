package com.troks.tomatorouters.ui

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.troks.tomatorouters.data.MAX_PROFILES
import com.troks.tomatorouters.data.Profile
import com.troks.tomatorouters.data.SavedLogin
import com.troks.tomatorouters.data.cleanHost

/** Display name: the one given, or "My router" (in the app's language) for an unnamed profile. */
internal fun Profile.displayName(x: LoginExtraStrings) = name.ifBlank { x.defaultName }

/** "192.168.1.1 · admin" (plus the external address, when there is one). */
internal fun SavedLogin.summary(): String = buildList {
    add(cleanHost(host))
    cleanHost(remoteHost).takeIf { it.isNotEmpty() }?.let { add(it) }
    username.takeIf { it.isNotBlank() }?.let { add(it) }
}.joinToString(" · ") { "⁨$it⁩" }

/**
 * Round avatar with the profile's first letter, like a Google account. Each profile gets
 * a different tonal color from the current theme (by its position), so it follows the palette.
 */
@Composable
internal fun ProfileAvatar(name: String, index: Int, size: Dp = 40.dp) {
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (index.mod(4)) {
        0 -> cs.primaryContainer to cs.onPrimaryContainer
        1 -> cs.tertiaryContainer to cs.onTertiaryContainer
        2 -> cs.secondaryContainer to cs.onSecondaryContainer
        else -> cs.inversePrimary to cs.onSurface
    }
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(
            name.trim().firstOrNull()?.uppercase() ?: "?",
            color = fg,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.42f).sp,
        )
    }
}

/**
 * The login screen's profile card: avatar, name and address of the chosen profile.
 * Tapping it opens the profile list (choose / edit / add). With no profiles yet it offers to save one.
 */
@Composable
internal fun ProfileCard(vm: AppViewModel, x: LoginExtraStrings, onSelected: () -> Unit) {
    var picking by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val index = vm.profiles.indexOfFirst { it.id == vm.activeProfileId }
    val active = vm.profiles.getOrNull(index)

    Surface(
        onClick = { if (active == null) naming = true else picking = true },
        shape = MaterialTheme.shapes.extraLarge,
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (active != null) ProfileAvatar(active.displayName(x), index, 44.dp)
            else Box(Modifier.size(44.dp).clip(CircleShape).background(cs.secondaryContainer), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, null, tint = cs.onSecondaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        active?.displayName(x) ?: x.saveAsProfile,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (active != null && active.id == vm.defaultProfileId) DefaultBadge(x)
                }
                Text(
                    if (active != null) vm.login.summary() else x.saveAsProfileHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (active != null) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Outlined.ExpandMore, x.chooseProfile, tint = cs.onSurfaceVariant)
            }
        }
    }

    if (picking) {
        ProfilePickerSheet(vm, x, onDismiss = { picking = false }) { id ->
            picking = false
            if (id != vm.activeProfileId) { vm.selectProfile(id); onSelected() }
        }
    }
    if (naming) {
        NameDialog(x.newProfile, "", x, onDismiss = { naming = false }) { name, isDefault ->
            if (vm.addProfile(name)) vm.activeProfileId?.let { vm.setDefaultProfile(it, isDefault) }
            naming = false
        }
    }
}

/** Small "Default" tag next to the default profile's name. */
@Composable
private fun DefaultBadge(x: LoginExtraStrings, leadingGap: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    if (leadingGap) Spacer(Modifier.width(8.dp))
    Surface(shape = CircleShape, color = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Star, null, Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(x.defaultBadge, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

/**
 * Bottom sheet with the saved profiles as a grid of tiles: tap a tile to use that profile, the
 * pencil badge renames or deletes it, and the dashed "Add" tile adds one (up to [MAX_PROFILES]).
 * [onPick] gets the chosen profile's id.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfilePickerSheet(vm: AppViewModel, x: LoginExtraStrings, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var editing by remember { mutableStateOf<Profile?>(null) }
    var deleting by remember { mutableStateOf<Profile?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // fixed insets, so the sheet doesn't jitter while dragged (see SettingsSheet)
        modifier = Modifier.statusBarsPadding(),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                x.chooseProfile,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
            // tiles: every profile, then "Add" while there's room; 3 per row
            val tiles: List<Profile?> = vm.profiles + if (vm.profiles.size < MAX_PROFILES) listOf(null) else emptyList()
            tiles.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { p ->
                        val tileMod = Modifier.weight(1f).fillMaxHeight()
                        if (p == null) AddTile(x, tileMod) { adding = true }
                        else ProfileTile(
                            p, vm.profiles.indexOf(p), x,
                            selected = p.id == vm.activeProfileId,
                            isDefault = p.id == vm.defaultProfileId,
                            modifier = tileMod,
                            onEdit = { editing = p },
                        ) { onPick(p.id) }
                    }
                    // keep the tiles the same width on a short last row
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }

    if (adding) {
        // step 1: name it ("Add"), step 2: its connection details; the profile is created on Save
        NameDialog(x.newProfile, "", x, onDismiss = { adding = false }, confirmLabel = x.add) { name, isDefault ->
            adding = false
            pending = name to isDefault
        }
    }
    pending?.let { (name, isDefault) ->
        ConnectionDetailsSheet(SavedLogin(), x, title = name, onDismiss = { pending = null }) { details ->
            if (vm.addProfile(name, details)) vm.activeProfileId?.let { id ->
                vm.setDefaultProfile(id, isDefault)
                onPick(id)
            }
        }
    }
    editing?.let { p ->
        NameDialog(
            x.editProfile, p.displayName(x), x,
            onDismiss = { editing = null },
            onDelete = { editing = null; deleting = p },
            isDefault = p.id == vm.defaultProfileId,
        ) { name, isDefault ->
            vm.renameProfile(p.id, name)
            vm.setDefaultProfile(p.id, isDefault)
            editing = null
        }
    }
    deleting?.let { p ->
        ConfirmDialog(
            text = x.deleteConfirm(p.displayName(x)),
            confirmLabel = x.delete,
            onConfirm = { vm.deleteProfile(p.id); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

/** One profile in the picker grid: big avatar, name and address, and a pencil badge in the corner. */
@Composable
private fun ProfileTile(
    p: Profile,
    index: Int,
    x: LoginExtraStrings,
    selected: Boolean,
    isDefault: Boolean,
    modifier: Modifier,
    onEdit: () -> Unit,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) cs.primaryContainer else Color.Transparent,
        contentColor = if (selected) cs.onPrimaryContainer else cs.onSurface,
        border = if (selected) BorderStroke(2.dp, cs.primary) else BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier,
    ) {
        Box {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // the selected tile is tinted, so its avatar sits on a light circle to stand out
                if (selected) Box(Modifier.size(52.dp).clip(CircleShape).background(cs.surface), contentAlignment = Alignment.Center) {
                    Text(p.displayName(x).trim().firstOrNull()?.uppercase() ?: "?", color = cs.primary, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                } else ProfileAvatar(p.displayName(x), index, 52.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    p.displayName(x),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "⁨${cleanHost(p.login.host)}⁩",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isDefault) {
                    Spacer(Modifier.height(6.dp))
                    DefaultBadge(x, leadingGap = false)
                }
            }
            // pencil badge: rename / default / delete
            Surface(
                onClick = onEdit,
                shape = CircleShape,
                color = if (selected) cs.surface else cs.surfaceContainerHighest,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Edit, x.editProfile, Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                }
            }
        }
    }
}

/** The dashed "Add" tile at the end of the picker grid. */
@Composable
private fun AddTile(x: LoginExtraStrings, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dash = cs.outline
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .drawBehind {
                drawRoundRect(
                    color = dash,
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
                )
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(cs.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, null, tint = cs.primary)
            }
            Spacer(Modifier.height(8.dp))
            Text(x.addProfile, style = MaterialTheme.typography.titleSmall, color = cs.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
