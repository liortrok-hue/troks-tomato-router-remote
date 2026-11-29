package com.troks.tomatorouters.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** How a device list is sorted: by name or by IP, each with its own remembered direction. */
data class DeviceSort(val byIp: Boolean = false, val nameDesc: Boolean = false, val ipDesc: Boolean = false) {

    /** A tap on one of the two chips: the active one flips its direction, the other becomes active. */
    fun tapped(ip: Boolean) = when {
        ip != byIp -> copy(byIp = ip)
        ip -> copy(ipDesc = !ipDesc)
        else -> copy(nameDesc = !nameDesc)
    }

    /** Items without a name (or without an address, when sorting by IP) stay last in both directions. */
    fun <T> comparator(name: (T) -> String, ip: (T) -> String): Comparator<T> {
        val names = Comparator<T> { a, b -> COLLATOR.compare(name(a).trim(), name(b).trim()) }
        val ips = Comparator<T> { a, b -> ipSortKey(ip(a)).compareTo(ipSortKey(ip(b))) }
        return if (byIp) compareBy<T> { ip(it).isBlank() }.then(if (ipDesc) ips.reversed() else ips).then(names)
        else compareBy<T> { name(it).isBlank() }.then(if (nameDesc) names.reversed() else names).then(ips)
    }

    companion object {
        // any language, ignoring case
        private val COLLATOR: java.text.Collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.SECONDARY }
        private const val PREFS = "sort"

        /** [screen]: "devices" / "traffic". Each list keeps its own choice, on this phone only. */
        fun load(context: Context, screen: String): DeviceSort {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return DeviceSort(
                byIp = p.getBoolean("$screen.byIp", false),
                nameDesc = p.getBoolean("$screen.nameDesc", false),
                ipDesc = p.getBoolean("$screen.ipDesc", false),
            )
        }

        fun save(context: Context, screen: String, sort: DeviceSort) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("$screen.byIp", sort.byIp)
                .putBoolean("$screen.nameDesc", sort.nameDesc)
                .putBoolean("$screen.ipDesc", sort.ipDesc)
                .apply()
        }
    }
}

/** "192.168.1.9" sorts before "192.168.1.10"; anything that isn't IPv4 goes after, as text. */
fun ipSortKey(ip: String): String {
    val parts = ip.split('.').mapNotNull { it.toIntOrNull() }
    return if (parts.size == 4) parts.joinToString(".") { it.toString().padStart(3, '0') } else "~$ip"
}

/**
 * Two framed chips, "A–Z" and "IP 1 → 254", sharing the full width like [ChipChoice] with fill. Tapping the active one
 * reverses it ("Z–A" / "IP 254 → 1"): its arrow turns over and the label slides to the new text.
 */
@Composable
fun SortChips(sort: DeviceSort, onChange: (DeviceSort) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SortChip(Icons.Outlined.SortByAlpha, "A–Z", "Z–A", !sort.byIp, sort.nameDesc, Modifier.weight(1f)) { onChange(sort.tapped(ip = false)) }
        SortChip(Icons.Outlined.Pin, "IP 1 → 254", "IP 254 → 1", sort.byIp, sort.ipDesc, Modifier.weight(1f)) { onChange(sort.tapped(ip = true)) }
    }
}

@Composable
private fun SortChip(icon: ImageVector, up: String, down: String, selected: Boolean, desc: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val turn by animateFloatAsState(
        if (desc) 180f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "sort arrow",
    )
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        // icon, text and arrow go inside the label, so they are centered together
        label = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, Modifier.size(FilterChipDefaults.IconSize), tint = if (selected) cs.onSecondaryContainer else cs.primary)
                Spacer(Modifier.width(8.dp))
                AnimatedContent(
                    desc,
                    transitionSpec = {
                        val dir = if (targetState) 1 else -1
                        (slideInVertically { it * dir } + fadeIn()) togetherWith
                            (slideOutVertically { -it * dir } + fadeOut()) using SizeTransform(clip = true)
                    },
                    modifier = Modifier.weight(1f, fill = false),
                    label = "sort label",
                ) { d ->
                    // isolated left-to-right: in Hebrew and Arabic the numbers and the arrow keep their order
                    Text(ltr(if (d) down else up), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Outlined.ArrowUpward,
                    null,
                    Modifier.size(16.dp).rotate(turn),
                    tint = if (selected) cs.primary else cs.outline,
                )
            }
        },
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderColor = cs.primary,
            selectedBorderWidth = 1.dp,
        ),
    )
}
