package com.troks.tomatorouters.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowRight
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/** Frame for a management sub-page: back row, scrolling content, and a save button. */
@Composable
fun ManagePage(
    title: String,
    onBack: () -> Unit,
    saving: Boolean = false,
    canSave: Boolean = false,
    onSave: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, s.m.back) }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
        if (onSave != null) {
            Button(
                onClick = onSave,
                enabled = canSave && !saving,
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
            ) {
                if (saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else {
                    Icon(Icons.Outlined.Save, null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(s.m.apply)
                }
            }
        }
    }
}

@Composable
fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    isError: Boolean = false,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        supportingText = hint?.let { { Text(it) } },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboard),
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
                }
            }
        } else null,
        modifier = modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownField(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val text = options.firstOrNull { it.first == selected }?.second ?: selected
    // Material 3 exposed dropdown: the menu opens right under the field, as wide as it,
    // with the standard expand animation; the current choice is marked with a check
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            options.forEach { (value, name) ->
                val isSelected = value == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            name,
                            fontWeight = if (isSelected) FontWeight.SemiBold else null,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (isSelected) ({ Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary) }) else null,
                    onClick = { onSelect(value); expanded = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/**
 * Segmented buttons that fill the width. When the labels don't fit (large text size, long
 * translations), every segment gets the width of the longest label and the row scrolls
 * sideways instead of cutting the text, keeping the selected segment in view.
 */
@Composable
fun SegmentedChoice(
    options: List<String>,
    selected: Int,
    /** optional icon per segment (the selected one shows a check mark instead) */
    icons: List<ImageVector>? = null,
    onSelect: (Int) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    // segment = label + 12dp padding on each side + border, plus the check mark when it's shown
    val extra = 24.dp + 4.dp + (if (icons != null || options.size < 3) 26.dp else 0.dp)
    val segment = with(density) {
        val widest = options.maxOfOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width } ?: 0
        maxOf(widest.toDp() + extra, 58.dp)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val needed = segment * options.size
        if (needed <= maxWidth) {
            SegmentedRow(options, selected, icons, onSelect, Modifier.fillMaxWidth())
        } else {
            val scroll = rememberScrollState()
            val view = maxWidth
            // bring the selected segment to the middle (also on first show)
            LaunchedEffect(selected, needed, view) {
                val target = with(density) { (segment * selected - (view - segment) / 2).toPx() }
                scroll.animateScrollTo(target.toInt().coerceIn(0, scroll.maxValue))
            }
            HintedScroll(scroll, segment) {
                SegmentedRow(options, selected, icons, onSelect, Modifier.width(needed))
            }
        }
    }
}

/**
 * Horizontal scroll with hints: a side that has more content fades out and shows a « / » mark,
 * and tapping the mark slides by [step]. Nothing is shown when everything fits.
 */
@Composable
fun HintedScroll(scroll: ScrollState, step: Dp, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val moreAtStart = scroll.value > 0
    val moreAtEnd = scroll.value < scroll.maxValue
    val fadeLeft = if (rtl) moreAtEnd else moreAtStart
    val fadeRight = if (rtl) moreAtStart else moreAtEnd
    val stepPx = with(LocalDensity.current) { step.toPx() }
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val f = 64.dp.toPx()
                    // fully clear under the « / » mark, then fading back in
                    if (fadeLeft) drawRect(
                        Brush.horizontalGradient(0f to Color.Transparent, 0.45f to Color.Transparent, 1f to Color.Black, startX = 0f, endX = f),
                        size = Size(f, size.height), blendMode = BlendMode.DstIn,
                    )
                    if (fadeRight) drawRect(
                        Brush.horizontalGradient(0f to Color.Black, 0.55f to Color.Transparent, 1f to Color.Transparent, startX = size.width - f, endX = size.width),
                        topLeft = Offset(size.width - f, 0f), size = Size(f, size.height), blendMode = BlendMode.DstIn,
                    )
                }
                .horizontalScroll(scroll),
        ) { content() }
        if (moreAtStart) ScrollMark(
            if (rtl) Icons.Outlined.KeyboardDoubleArrowRight else Icons.Outlined.KeyboardDoubleArrowLeft,
            Modifier.align(Alignment.CenterStart),
        ) { scope.launch { scroll.animateScrollBy(-stepPx) } }
        if (moreAtEnd) ScrollMark(
            if (rtl) Icons.Outlined.KeyboardDoubleArrowLeft else Icons.Outlined.KeyboardDoubleArrowRight,
            Modifier.align(Alignment.CenterEnd),
        ) { scope.launch { scroll.animateScrollBy(stepPx) } }
    }
}

/** A row of chips that slides sideways, with the « / » hints of [HintedScroll]. */
@Composable
fun ChipRow(content: @Composable RowScope.() -> Unit) {
    HintedScroll(rememberScrollState(), 120.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/**
 * A single-choice row of chips, each with an icon and its own frame (the selected one framed
 * in the theme color). With [fill] the chips share the full width equally; otherwise they keep
 * their size and the row slides sideways when they don't fit.
 */
@Composable
fun ChipChoice(
    options: List<String>,
    icons: List<ImageVector>,
    selected: Int,
    fill: Boolean = false,
    onSelect: (Int) -> Unit,
) {
    @Composable
    fun chip(i: Int, modifier: Modifier) = FilterChip(
        selected = selected == i,
        onClick = { onSelect(i) },
        // in fill mode the icon goes inside the label, so icon and text are centered together
        label = {
            if (fill) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(icons[i], null, Modifier.size(FilterChipDefaults.IconSize))
                Spacer(Modifier.width(8.dp))
                Text(options[i], maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else Text(options[i], maxLines = 1)
        },
        leadingIcon = if (fill) null else ({ Icon(icons[i], null, Modifier.size(FilterChipDefaults.IconSize)) }),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected == i,
            selectedBorderColor = MaterialTheme.colorScheme.primary,
            selectedBorderWidth = 1.dp,
        ),
        modifier = modifier,
    )
    if (fill) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.indices.forEach { chip(it, Modifier.weight(1f)) }
        }
    } else {
        ChipRow { options.indices.forEach { chip(it, Modifier) } }
    }
}

@Composable
private fun ScrollMark(icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(40.dp)
            .clickable(interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SegmentedRow(
    options: List<String>,
    selected: Int,
    icons: List<ImageVector>?,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier.height(IntrinsicSize.Max)) {
        options.forEachIndexed { i, label ->
            SegmentedButton(
                selected = selected == i,
                onClick = { onSelect(i) },
                shape = segmentShape(i, options.size),
                // all segments as tall as the tallest one (Arabic text is taller at large sizes)
                modifier = Modifier.fillMaxHeight(),
                // with 3+ segments the check mark leaves too little room for labels like "HTTP + HTTPS";
                // the selected segment is still clearly filled
                icon = when {
                    icons != null -> ({ SegmentedButtonDefaults.Icon(active = selected == i) { Icon(icons[i], null, Modifier.size(SegmentedButtonDefaults.IconSize)) } })
                    options.size >= 3 -> ({})
                    else -> ({ SegmentedButtonDefaults.Icon(selected == i) })
                },
            ) { SegmentLabel(label) }
        }
    }
}

/**
 * One-line label for a segmented button. Always in the chosen text size, so all segments
 * match; a label that doesn't fit ends with "…" instead of being drawn smaller.
 */
@Composable
fun SegmentLabel(text: String) {
    Text(
        text,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, subtitle: String? = null) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun FormLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
fun WarningNote(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(Icons.Outlined.WarningAmber, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "Are you sure?" dialog shown before any change is written to the router. */
@Composable
fun ConfirmDialog(text: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.WarningAmber, null) },
        title = { Text(s.m.confirmTitle) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}

@Composable
fun FormSection(title: String, content: @Composable () -> Unit) {
    SectionCard(title) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}
