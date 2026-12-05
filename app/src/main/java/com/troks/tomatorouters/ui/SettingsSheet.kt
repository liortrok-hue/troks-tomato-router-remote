package com.troks.tomatorouters.ui

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import android.Manifest
import android.os.Build
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.troks.tomatorouters.data.LogAlerts
import com.troks.tomatorouters.data.LogLevel
import com.troks.tomatorouters.data.alertStrings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // keep the sheet below the status bar with a fixed inset: by default the top inset grows and
        // shrinks while the sheet is dragged, which resizes the content mid-drag and makes it jitter
        modifier = Modifier.statusBarsPadding(),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(s.settings, style = MaterialTheme.typography.headlineSmall)

            SettingLabel(s.language)
            // both rows slide sideways when the labels don't fit (large text size)
            SegmentedChoice(
                AppLanguage.entries.map { it.label },
                AppLanguage.entries.indexOf(vm.language),
            ) { vm.changeLanguage(AppLanguage.entries[it]) }

            // temperatures everywhere in the app: °C by default
            val ctx = LocalContext.current.applicationContext
            val fahrenheit = useFahrenheit()
            SettingLabel(s.ov.temperature)
            SegmentedChoice(listOf("°C", "°F"), if (fahrenheit) 1 else 0) { TempUnit.set(ctx, it == 1) }

            SettingLabel(s.theme)
            SegmentedChoice(
                ThemeMode.entries.map { it.label(s) },
                ThemeMode.entries.indexOf(vm.themeMode),
                icons = ThemeMode.entries.map { mode ->
                    when (mode) {
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                    }
                },
            ) { vm.changeTheme(ThemeMode.entries[it]) }

            SettingLabel(s.textSize)
            Text(s.textSizeDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TEXT_SCALES.forEachIndexed { i, scale ->
                    SegmentedButton(
                        selected = vm.textScale == scale,
                        onClick = { vm.changeTextScale(scale) },
                        shape = segmentShape(i, TEXT_SCALES.size),
                        icon = {},
                    ) {
                        // each option's "A" is drawn at the size it gives, so the choice is visible without reading
                        Text(
                            "A",
                            fontSize = MaterialTheme.typography.labelLarge.fontSize * (scale / vm.textScale),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.semantics { contentDescription = "${(scale * 100).roundToInt()}%" },
                        )
                    }
                }
            }

            // colors: dynamic color first (it overrides the palette), then the palettes
            SettingsFrame {
            if (dynamicColorSupported) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.dynamicColor, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            s.dynamicColorDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = vm.dynamicColor, onCheckedChange = vm::changeDynamicColor)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
            PalettePicker(vm.language, if (vm.dynamicColor && dynamicColorSupported) null else vm.palette, vm::changePalette)
            }

            LogAlertsSetting(vm)
        }
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}
