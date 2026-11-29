package com.troks.tomatorouters.ui

import com.troks.tomatorouters.data.cleanHost
import com.troks.tomatorouters.data.SavedLogin
import com.troks.tomatorouters.data.Profile
import com.troks.tomatorouters.data.MAX_PROFILES
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.key
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(vm: AppViewModel) {
    val s = LocalStrings.current
    val l = vm.login
    val cs = MaterialTheme.colorScheme
    var showPass by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var addingFirst by rememberSaveable { mutableStateOf(false) }
    var firstPending by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val x = loginExtraStrings(vm.language)
    val activity = LocalContext.current as FragmentActivity

    fun unlock() {
        showBiometricPrompt(
            activity,
            title = s.biometricTitle,
            subtitle = "${l.username}@${l.host}",
            negativeText = s.usePassword,
            onSuccess = vm::biometricUnlocked,
        )
    }
    // remembered login: ask for fingerprint / face as soon as the app opens (once per launch)
    var prompted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (vm.biometricLocked && !prompted) {
            prompted = true
            unlock()
        }
    }

    Box(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // tonal hero band with the app's name; About and Settings in its top corner
            Surface(
                color = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer,
                shape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.blend(LocalPaletteBlend.current?.hero).statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { showAbout = true }) { Icon(Icons.Outlined.Info, contentDescription = s.about) }
                        IconButton(onClick = { showSettings = true }) { Icon(Icons.Outlined.Settings, contentDescription = s.settings) }
                    }
                    IconBadge(Icons.Outlined.Router, container = cs.surface, content = cs.primary, size = 76.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Troks Tomato Router Remote",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Text(s.appSubtitle, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 12.dp))
                }
            }

            Column(
                Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val index = vm.profiles.indexOfFirst { it.id == vm.activeProfileId }
                val active = vm.profiles.getOrNull(index)
                if (active != null) {
                    // the chosen profile as the hero: big avatar, a greeting and its addresses
                    Box(Modifier.clip(CircleShape).clickable(onClickLabel = x.chooseProfile) { picking = true }) {
                        ProfileAvatar(active.displayName(x), index, 76.dp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            x.welcomeBack(active.displayName(x)),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                        )
                        if (active.id == vm.defaultProfileId) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Outlined.Star, x.defaultBadge, Modifier.size(18.dp), tint = cs.tertiary)
                        }
                    }
                    Text(l.summary(), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                    TextButton(onClick = { picking = true }) {
                        Text(x.switchProfile)
                        Icon(Icons.Outlined.ExpandMore, null, Modifier.size(ButtonDefaults.IconSize))
                    }
                } else {
                    // no profiles yet: the first step is to add one
                    if (vm.profiles.isEmpty()) AddFirstProfileCard(x) { addingFirst = true }
                    else ProfileCard(vm, x) { if (vm.biometricLocked) unlock() }
                }
                // with no profile yet there is nothing to connect to: only "add a profile" (and the demo)
                if (vm.profiles.isNotEmpty()) {
                    // addresses, ports and user name live in their own sheet; until they're filled in
                    // (first run) the button stands out
                    val needsDetails = l.host.isBlank() || l.username.isBlank()
                    if (needsDetails) {
                        FilledTonalButton(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.Edit, null, Modifier.size(ButtonDefaults.IconSize))
                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                            Text(x.editDetails)
                        }
                    } else {
                        TextButton(onClick = { editing = true }) {
                            Icon(Icons.Outlined.Edit, null, Modifier.size(ButtonDefaults.IconSize))
                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                            Text(x.editDetails)
                        }
                    }
    
                    if (vm.biometricLocked) {
                        // saved password is waiting for fingerprint / face; typing below replaces it
                        FilledTonalButton(onClick = ::unlock, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                            Icon(Icons.Outlined.Fingerprint, null, Modifier.size(ButtonDefaults.IconSize))
                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                            Text(s.unlockBiometric)
                        }
                    }
                    OutlinedTextField(
                        value = l.password,
                        onValueChange = { vm.update(l.copy(password = it)) },
                        label = { Text(s.password) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { vm.connect() }),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(
                                    if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPass) s.hide else s.show,
                                )
                            }
                        },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = l.remember, onCheckedChange = { vm.update(l.copy(remember = it)) })
                        Column {
                            Text(s.rememberPassword, style = MaterialTheme.typography.bodyMedium)
                            if (vm.biometricAvailable) {
                                Text(s.rememberBiometricNote, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
    
                    vm.loginError?.let { err ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.WarningAmber, null, tint = cs.error)
                            Spacer(Modifier.width(8.dp))
                            Text(err(s), color = cs.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    vm.certChanged?.let { fp ->
                        Text(s.certChangedInfo(fp), style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = vm::trustNewCertificate) { Text(s.trustNewCert) }
                    }
    
                    Button(
                        onClick = vm::connect,
                        enabled = !vm.connecting,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        if (vm.connecting) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Text(s.connect, style = MaterialTheme.typography.titleMedium)
                    }
                }
                TextButton(onClick = vm::startDemo) {
                    Icon(Icons.Outlined.PlayCircle, null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(s.tryDemo)
                }
                Text(
                    s.httpsNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (showSettings) SettingsSheet(vm) { showSettings = false }
    if (showAbout) AboutDialog { showAbout = false }
    if (picking) ProfilePickerSheet(vm, x, onDismiss = { picking = false }) { id ->
        picking = false
        if (id != vm.activeProfileId) {
            vm.selectProfile(id)
            if (vm.biometricLocked) unlock()
        }
    }
    if (editing) ConnectionDetailsSheet(vm.login, x, onDismiss = { editing = false }) { d ->
        // keep "remember" as it is now; a password waiting for fingerprint / face stays empty (and saved) unless retyped
        vm.saveDetails(
            vm.login.copy(
                host = d.host, port = d.port, https = d.https,
                remoteHost = d.remoteHost, remotePort = d.remotePort, remoteHttps = d.remoteHttps,
                username = d.username,
                password = d.password,
            ),
        )
    }
    // first profile: name it ("Add"), then its connection details; created on Save
    if (addingFirst) {
        NameDialog(x.newProfile, "", x, onDismiss = { addingFirst = false }, confirmLabel = x.add) { name, isDefault ->
            addingFirst = false
            firstPending = name to isDefault
        }
    }
    firstPending?.let { (name, isDefault) ->
        ConnectionDetailsSheet(SavedLogin(), x, title = name, onDismiss = { firstPending = null }) { details ->
            if (vm.addProfile(name, details)) vm.activeProfileId?.let { id -> vm.setDefaultProfile(id, isDefault) }
        }
    }
}

/** First run (no profiles): the one thing to do is add a profile; a tap starts that. */
@Composable
private fun AddFirstProfileCard(x: LoginExtraStrings, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = cs.primaryContainer,
        contentColor = cs.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, null, tint = cs.onPrimary)
            }
            Spacer(Modifier.width(14.dp))
            Text(x.addFirstProfile, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * Connection details in a sheet with two tabs: Home (the local address, tried first) and Away
 * (the external address, used when the local one can't be reached), the user name under them,
 * Save, and a short explanation of the two tabs. Changes apply only on Save.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConnectionDetailsSheet(
    initial: SavedLogin,
    x: LoginExtraStrings,
    title: String = x.details,
    onDismiss: () -> Unit,
    onSave: (SavedLogin) -> Unit,
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    var d by remember { mutableStateOf(initial) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var showPass by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // fixed insets, so the sheet doesn't jitter while dragged (see SettingsSheet)
        modifier = Modifier.statusBarsPadding(),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PrimaryTabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(x.home) }, icon = { Icon(Icons.Outlined.Home, null) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(x.away) }, icon = { Icon(Icons.Outlined.Public, null) })
            }
            if (tab == 0) key("home") {
                // local address: used first (at home)
                OutlinedTextField(
                    value = d.host,
                    onValueChange = { d = d.copy(host = it.trim()) },
                    label = { Text(x.localLabel) },
                    placeholder = { Text("192.168.1.1") },
                    leadingIcon = { Icon(Icons.Outlined.Dns, null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                PortHttpsRow(d.port, d.https) { port, https -> d = d.copy(port = port, https = https) }
            } else key("away") {
                // external address: tried when the local one can't be reached (away from home)
                OutlinedTextField(
                    value = d.remoteHost,
                    onValueChange = { d = d.copy(remoteHost = it.trim()) },
                    label = { Text(x.remoteLabel) },
                    placeholder = { Text("myrouter.ddns.net") },
                    leadingIcon = { Icon(Icons.Outlined.Public, null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                PortHttpsRow(d.remotePort, d.remoteHttps) { port, https -> d = d.copy(remotePort = port, remoteHttps = https) }
            }
            OutlinedTextField(
                value = d.username,
                onValueChange = { d = d.copy(username = it) },
                label = { Text(s.usernameLabel) },
                leadingIcon = { Icon(Icons.Outlined.Person, null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = d.password,
                onValueChange = { d = d.copy(password = it) },
                label = { Text(s.password) },
                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                singleLine = true,
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(
                            if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showPass) s.hide else s.show,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onSave(d)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(x.save, style = MaterialTheme.typography.titleMedium) }

            // what Home and Away mean
            Surface(color = cs.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExplainRow(Icons.Outlined.Home, x.home, x.homeExplain)
                    ExplainRow(Icons.Outlined.Public, x.away, x.awayExplain)
                }
            }
        }
    }
}

@Composable
private fun ExplainRow(icon: ImageVector, title: String, text: String) {
    val cs = MaterialTheme.colorScheme
    Row {
        Icon(icon, null, Modifier.size(20.dp), tint = cs.primary)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = cs.primary)
            Text(text, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

/**
 * Port + HTTPS switch for one address. Turning HTTPS on/off moves the port along when it's
 * still on the other default (80 <-> 443).
 */
@Composable
private fun PortHttpsRow(port: Int, https: Boolean, onChange: (port: Int, https: Boolean) -> Unit) {
    val s = LocalStrings.current
    // kept as text so the field can be empty while typing
    var portText by remember { mutableStateOf(port.toString()) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = portText,
            onValueChange = { t ->
                portText = t.filter(Char::isDigit).take(5)
                onChange(portText.toIntOrNull() ?: 0, https)
            },
            label = { Text(s.portLabel) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(16.dp))
        Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text("HTTPS", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = https,
            onCheckedChange = { on ->
                val p = when {
                    on && port == 80 -> 443
                    !on && port == 443 -> 80
                    else -> port
                }
                portText = p.toString()
                onChange(p, on)
            },
        )
    }
}

@Composable
internal fun NameDialog(
    title: String,
    initial: String,
    x: LoginExtraStrings,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    /** Label of the confirm button. */
    confirmLabel: String = x.save,
    /** Whether this profile is the default one (shown as a switch). */
    isDefault: Boolean = false,
    onSave: (name: String, isDefault: Boolean) -> Unit,
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(initial) }
    var default by remember { mutableStateOf(isDefault) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Person, null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text(x.nameLabel) },
                    placeholder = { Text(x.namePlaceholder) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) onSave(name, default) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                // default profile: the app always opens on it and connects to it after unlock
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { default = !default }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(x.defaultProfile, style = MaterialTheme.typography.bodyLarge)
                        Text(x.defaultProfileHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = default, onCheckedChange = { default = it })
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, default) }, enabled = name.isNotBlank()) { Text(confirmLabel) } },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text(x.delete, color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        },
    )
}

internal class LoginExtraStrings(
    val localLabel: String,
    val remoteLabel: String,
    val remoteHint: String,
    val profiles: String,
    val add: String,
    /** name shown for a profile that was never named (the login from before profiles existed) */
    val defaultName: String,
    val newProfile: String,
    val editProfile: String,
    val nameLabel: String,
    val namePlaceholder: String,
    val save: String,
    val delete: String,
    val deleteConfirm: (String) -> String,
    val edit: String,
    val details: String,
    val hideDetails: String,
    val chooseProfile: String,
    val addProfile: String,
    val editDetails: String,
    val saveAsProfile: String,
    val saveAsProfileHint: String,
    val defaultProfile: String,
    val defaultProfileHint: String,
    val defaultBadge: String,
    val welcomeBack: (String) -> String,
    val switchProfile: String,
    val home: String,
    val away: String,
    val homeExplain: String,
    val awayExplain: String,
    val addFirstProfile: String,
)

internal fun loginExtraStrings(lang: AppLanguage) = when (lang) {
    AppLanguage.HEBREW -> LoginExtraStrings(
        localLabel = "כתובת מקומית (IP / דומיין)",
        remoteLabel = "כתובת חיצונית (IP / דומיין)",
        remoteHint = "לא חובה. משמשת כשהכתובת המקומית לא זמינה, למשל מחוץ לבית",
        profiles = "פרופילים",
        add = "הוסף",
        defaultName = "הראוטר שלי",
        newProfile = "פרופיל חדש",
        editProfile = "עריכת פרופיל",
        nameLabel = "שם",
        namePlaceholder = "למשל: בית, משרד",
        save = "שמור",
        delete = "מחק",
        deleteConfirm = { "למחוק את הפרופיל \"$it\"? הכתובות והסיסמה השמורה שלו יימחקו." },
        edit = "ערוך",
        details = "פרטי חיבור",
        hideDetails = "הסתר",
        chooseProfile = "בחירת פרופיל",
        addProfile = "הוספת פרופיל",
        editDetails = "עריכת פרטי החיבור",
        saveAsProfile = "שמירה כפרופיל",
        saveAsProfileHint = "תן שם לחיבור הזה, כדי לעבור בין ראוטרים בלחיצה",
        defaultProfile = "פרופיל ברירת מחדל",
        defaultProfileHint = "בכל פתיחה של האפליקציה, אחרי זיהוי ביומטרי, מתחברים לפרופיל הזה",
        defaultBadge = "ברירת מחדל",
        welcomeBack = { "שלום, $it" },
        switchProfile = "החלפת פרופיל",
        home = "בבית",
        away = "מחוץ לבית",
        homeExplain = "הכתובת של הראוטר ברשת הביתית (למשל 192.168.1.1). האפליקציה מנסה אותה קודם, כשאתם מחוברים ל-Wi-Fi של הבית.",
        awayExplain = "לא חובה. כתובת IP ציבורית או שם DDNS של הראוטר, לשימוש כשהכתובת הביתית לא זמינה, למשל ברשת סלולרית. דורש גישה מרחוק (Remote Access) מופעלת בראוטר.",
        addFirstProfile = "הוסיפו פרופיל חדש כדי להתחבר לראוטר",
    )
    AppLanguage.RUSSIAN -> LoginExtraStrings(
        localLabel = "Локальный адрес (IP / домен)",
        remoteLabel = "Внешний адрес (IP / домен)",
        remoteHint = "Необязательно. Используется, если локальный адрес недоступен, например вне дома",
        profiles = "Профили",
        add = "Добавить",
        defaultName = "Мой роутер",
        newProfile = "Новый профиль",
        editProfile = "Изменить профиль",
        nameLabel = "Имя",
        namePlaceholder = "Например: дом, офис",
        save = "Сохранить",
        delete = "Удалить",
        deleteConfirm = { "Удалить профиль «$it»? Его адреса и сохранённый пароль будут удалены." },
        edit = "Изменить",
        details = "Параметры подключения",
        hideDetails = "Скрыть",
        chooseProfile = "Выбор профиля",
        addProfile = "Добавить профиль",
        editDetails = "Изменить параметры подключения",
        saveAsProfile = "Сохранить как профиль",
        saveAsProfileHint = "Дайте подключению имя, чтобы переключаться между роутерами одним касанием",
        defaultProfile = "Профиль по умолчанию",
        defaultProfileHint = "При каждом запуске, после биометрии, приложение подключается к этому профилю",
        defaultBadge = "По умолчанию",
        welcomeBack = { "С возвращением, $it" },
        switchProfile = "Сменить профиль",
        home = "Дома",
        away = "Вне дома",
        homeExplain = "Адрес роутера в домашней сети (например, 192.168.1.1). Приложение пробует его первым, когда вы подключены к домашнему Wi-Fi.",
        awayExplain = "Необязательно. Публичный IP или DDNS-имя роутера, используется, когда домашний адрес недоступен, например в мобильной сети. Требует включённого удалённого доступа (Remote Access) на роутере.",
        addFirstProfile = "Добавьте новый профиль, чтобы подключиться к роутеру",
    )
    AppLanguage.ARABIC -> LoginExtraStrings(
        localLabel = "العنوان المحلي (IP / النطاق)",
        remoteLabel = "العنوان الخارجي (IP / النطاق)",
        remoteHint = "اختياري. يُستخدم عندما يتعذر الوصول إلى العنوان المحلي، مثلاً خارج المنزل",
        profiles = "الملفات الشخصية",
        add = "إضافة",
        defaultName = "الراوتر الخاص بي",
        newProfile = "ملف شخصي جديد",
        editProfile = "تعديل الملف الشخصي",
        nameLabel = "الاسم",
        namePlaceholder = "مثلاً: المنزل، المكتب",
        save = "حفظ",
        delete = "حذف",
        deleteConfirm = { "حذف الملف الشخصي \"$it\"؟ سيتم حذف عناوينه وكلمة المرور المحفوظة." },
        edit = "تعديل",
        details = "تفاصيل الاتصال",
        hideDetails = "إخفاء",
        chooseProfile = "اختيار ملف شخصي",
        addProfile = "إضافة ملف شخصي",
        editDetails = "تعديل تفاصيل الاتصال",
        saveAsProfile = "حفظ كملف شخصي",
        saveAsProfileHint = "سمِّ هذا الاتصال للتبديل بين أجهزة الراوتر بلمسة واحدة",
        defaultProfile = "الملف الشخصي الافتراضي",
        defaultProfileHint = "عند كل فتح للتطبيق، وبعد التحقق البيومتري، يتصل بهذا الملف الشخصي",
        defaultBadge = "افتراضي",
        welcomeBack = { "مرحبًا بعودتك، $it" },
        switchProfile = "تبديل الملف الشخصي",
        home = "في المنزل",
        away = "خارج المنزل",
        homeExplain = "عنوان الراوتر في الشبكة المنزلية (مثل 192.168.1.1). يجربه التطبيق أولًا عند الاتصال بشبكة Wi-Fi المنزلية.",
        awayExplain = "اختياري. عنوان IP عام أو اسم DDNS للراوتر، يُستخدم عندما لا يكون العنوان المنزلي متاحًا، مثل الشبكة الخلوية. يتطلب تفعيل الوصول عن بُعد (Remote Access) في الراوتر.",
        addFirstProfile = "أضف ملفًا شخصيًا جديدًا للاتصال بالراوتر",
    )
    AppLanguage.ENGLISH -> LoginExtraStrings(
        localLabel = "Local address (IP / domain)",
        remoteLabel = "External address (IP / domain)",
        remoteHint = "Optional. Used when the local address can't be reached, e.g. away from home",
        profiles = "Profiles",
        add = "Add",
        defaultName = "My router",
        newProfile = "New profile",
        editProfile = "Edit profile",
        nameLabel = "Name",
        namePlaceholder = "e.g. Home, Office",
        save = "Save",
        delete = "Delete",
        deleteConfirm = { "Delete the profile \"$it\"? Its addresses and saved password will be removed." },
        edit = "Edit",
        details = "Connection details",
        hideDetails = "Hide",
        chooseProfile = "Choose a profile",
        addProfile = "Add profile",
        editDetails = "Edit connection details",
        saveAsProfile = "Save as a profile",
        saveAsProfileHint = "Name this connection to switch between routers with one tap",
        defaultProfile = "Default profile",
        defaultProfileHint = "Every time the app opens, after fingerprint / face unlock, it connects to this profile",
        defaultBadge = "Default",
        welcomeBack = { "Welcome back, $it" },
        switchProfile = "Switch profile",
        home = "Home",
        away = "Away",
        homeExplain = "The router's address on your home network (e.g. 192.168.1.1). The app tries it first, when you're on your home Wi-Fi.",
        awayExplain = "Optional. The router's public IP or DDNS name, used when the home address can't be reached, e.g. on mobile data. Needs Remote Access turned on in the router.",
        addFirstProfile = "Add a new profile to connect to your router",
    )
}
