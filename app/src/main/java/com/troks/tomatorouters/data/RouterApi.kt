package com.troks.tomatorouters.data

import com.troks.tomatorouters.data.RouterClient.Companion.q

data class RouterStatus(
    val routerName: String,
    val model: String,
    val firmware: String,
    val uptimeSeconds: Long,
    val load: String,
    val memTotalKb: Long,
    val memFreeKb: Long,
    val wanIp: String,
    val wanProto: String,
    val wanGateway: String,
    val dns: String,
    val lanIp: String,
    /** One line per LAN bridge, like the router: "br0 (LAN0) - 192.168.1.1/24" */
    val lanAddresses: List<String> = emptyList(),
    /** One line per LAN with DHCP on: "br0 (LAN0) - 192.168.1.150 - 192.168.1.230" */
    val dhcpRanges: List<String> = emptyList(),
    val wanState: WanState,
    /** WAN2..WAN4 of a multi-WAN router, empty on a single-WAN one. */
    val extraWans: List<WanLink> = emptyList(),
    /** IPv6, empty when the router has none (the rows are then hidden). */
    val wanIp6: String = "",
    val lanIp6: String = "",
    val dns6: String = "",
    /** CPU busy share over a 1 s sample (0..1), or null if it couldn't be measured. */
    val cpuUsage: Float?,
    /** CPU temperature in °C, null when the router doesn't report one. */
    val cpuTempC: Int? = null,
    /** One per WiFi radio, as in the router's Overview ("Wireless eth1 (wl0) / 2.4 GHz"). */
    val radios: List<RadioInfo> = emptyList(),
)

/** A WiFi radio and its main network, live from the driver where possible. */
data class RadioInfo(
    /** wl unit (FreshTomato) or phy number (Tomato64) */
    val unit: Int,
    val tomato64: Boolean,
    val ifname: String,
    val ssid: String,
    val enabled: Boolean,
    /** "2.4GHz", "5GHz", "6GHz" */
    val band: String,
    /** ap, sta, wet, wds, psta... */
    val mode: String,
    /** FreshTomato wlN_net_mode (mixed, n-only...), empty on Tomato64 */
    val netMode: String,
    /** wlN_security_mode or the Tomato64 encryption value */
    val security: String,
    val crypto: String,
    /** null when unknown */
    val broadcast: Boolean?,
    val mac: String,
    /** The channel clients use (control channel); null when the radio is off or it is unknown. */
    val channel: Int?,
    val widthMhz: Int?,
    /** Middle of the occupied band, in channel numbers (e.g. 42 for 36/80). */
    val centerChannel: Double?,
    /** Current rate as the driver prints it ("1300 Mbps"), empty when unknown */
    val rate: String,
    val clients: Int,
    val tempC: Int?,
)

/** Internet (WAN) link state, as the router's own Overview reports it under WAN > Status. */
enum class WanState { UP, CONNECTING, DOWN }

/**
 * Prints up / connecting / down using FreshTomato's own rules (httpd asp_wanstatus + check_wanup):
 * DHCP renewing or a pending connect -> connecting; PPP link file pointing at a live pppd, or a
 * static/DHCP address -> up, as long as the WAN interface is running.
 */
private fun wanStateScript(pfx: String) = """
    p=${'$'}(nvram get ${pfx}_proto); s=down; up=0
    case "${'$'}p" in
      disabled) ;;
      pppoe|pptp|l2tp|ppp3g) l=${'$'}(cat /tmp/ppp/${pfx}_link 2>/dev/null); [ -n "${'$'}l" ] && i=${'$'}(cat /var/run/${'$'}l.pid 2>/dev/null) && [ -n "${'$'}i" ] && [ -d /proc/${'$'}i ] && up=1 ;;
      *) a=${'$'}(nvram get ${pfx}_ipaddr); [ -n "${'$'}a" ] && [ "${'$'}a" != 0.0.0.0 ] && up=1 ;;
    esac
    if [ ${'$'}up = 1 ] && o=${'$'}(ip link show "${'$'}(nvram get ${pfx}_iface)" 2>/dev/null); then case "${'$'}o" in *LOWER_UP*|*RUNNING*) ;; *) up=0 ;; esac; fi
    if [ "${'$'}p" = dhcp ] && [ -f /var/lib/misc/${pfx}_dhcpc.renewing ]; then s=connecting
    elif [ ${'$'}up = 1 ]; then s=up
    elif [ -f /var/lib/misc/${pfx}.connecting ]; then s=connecting; fi
    echo ${'$'}s
""".trimIndent()

private val WAN_STATE_SH = wanStateScript("wan")

/**
 * The other WAN ports of a multi-WAN router (FreshTomato and Tomato64: wan2..wan4, `mwan_num` of them are on),
 * as "@@wanx2".."@@wanx4" sections of key=value lines. Each state is worked out like the first WAN's.
 */
private val EXTRA_WANS_SH = "M=${'$'}(nvram get mwan_num)\n" + (2..4).joinToString("\n") { n ->
    """
    if [ "${'$'}{M:-1}" -ge $n ] 2>/dev/null; then
      xd=${'$'}(nvram get wan${n}_get_dns); [ -z "${'$'}xd" ] && xd=${'$'}(nvram get wan${n}_dns)
      xg=${'$'}(nvram get wan${n}_gateway_get); case "${'$'}xg" in ''|0.0.0.0) xg=${'$'}(nvram get wan${n}_gateway) ;; esac
      echo "@@wanx$n"; echo "proto=${'$'}(nvram get wan${n}_proto)"; echo "ip=${'$'}(nvram get wan${n}_ipaddr)"
      echo "gw=${'$'}xg"; echo "dns=${'$'}xd"
      echo "state=${'$'}(
    ${wanStateScript("wan$n")}
      )"
    fi
    """.trimIndent()
}

/** One more WAN port (WAN2..WAN4) of a multi-WAN router. */
data class WanLink(val index: Int, val state: WanState, val ip: String, val proto: String, val gateway: String, val dns: String)

internal fun parseExtraWans(sections: Map<String, String>): List<WanLink> = (2..4).mapNotNull { n ->
    val body = sections["wanx$n"] ?: return@mapNotNull null
    val kv = body.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=').trim() }
    WanLink(n, parseWanState(kv["state"]), kv["ip"].orEmpty(), kv["proto"].orEmpty(), kv["gw"].orEmpty(), kv["dns"].orEmpty())
}

/**
 * IPv6 as on the router's Overview (only when IPv6 is enabled): the global address of the IPv6 WAN
 * interface (which one depends on the IPv6 type, like FreshTomato's get_wan6face), the LAN (br0)
 * global address, and the IPv6 DNS servers (manual ones first, otherwise the ones received).
 */
private val IPV6_SH = """
    s6=${'$'}(nvram get ipv6_service)
    if [ -n "${'$'}s6" ] && [ "${'$'}s6" != disabled ]; then
      case "${'$'}s6" in
        native|native-pd) w6=${'$'}(nvram get wan_iface) ;;
        6to4) w6=v6to4 ;; sit) w6=v6in4 ;; 6rd) w6=6rd ;; 6rd-pd) w6=6rd-pd ;;
        *) w6=${'$'}(nvram get ipv6_ifname) ;;
      esac
      echo @@v6wan; ip -6 addr show dev "${'$'}w6" scope global 2>/dev/null | awk '/inet6/{print ${'$'}2; exit}'
      echo @@v6lan; ip -6 addr show dev "${'$'}(nvram get lan_ifname)" scope global 2>/dev/null | awk '/inet6/{print ${'$'}2; exit}'
      d=${'$'}(nvram get ipv6_dns); [ -z "${'$'}d" ] && d=${'$'}(nvram get ipv6_get_dns)
      echo @@v6dns; echo "${'$'}d"
    fi
""".trimIndent()

/**
 * Every WiFi radio for the Overview, as "@@radioN" sections of key=value lines (needs DETECT_T64 first).
 * FreshTomato: settings from nvram wlN_*, and from the driver while the radio is up: the channel in
 * use (`wl chanspec`: "6", "6u", "36/80"), rate, associated clients and the radio's temperature
 * (`wl phy_tempsense`, converted like the router's Overview does: value / 2 + 20).
 * Tomato64: the first interface of every phy, channel from `iw dev info`, temperature from hwmon.
 */
private val RADIOS_SH = """
    if [ -n "${'$'}T64" ]; then
      for p in 0 1 2 3 4 5 6 7; do
        [ ${'$'}p -ge ${'$'}T64N ] && break
        [ -z "${'$'}(nvram get wifi_phy${'$'}{p}_ifaces)" ] && continue
        t=wifi_phy${'$'}{p}iface0; i=${'$'}(nvram get ${'$'}{t}_ifname); [ -z "${'$'}i" ] && i=phy${'$'}p-ap0
        echo "@@radio${'$'}p"; echo "t64=1"; echo "ifname=${'$'}i"
        echo "ssid=${'$'}(nvram get ${'$'}{t}_essid)"; echo "radio=${'$'}(nvram get ${'$'}{t}_enable)"
        echo "nband=${'$'}(nvram get wifi_phy${'$'}{p}_band)"; echo "mode=${'$'}(nvram get ${'$'}{t}_mode)"
        echo "sec=${'$'}(nvram get ${'$'}{t}_encryption)"; echo "hidden=${'$'}(nvram get ${'$'}{t}_hidden)"
        echo "mac=${'$'}(cat /sys/class/net/${'$'}i/address 2>/dev/null)"
        echo "iw=${'$'}(iw dev ${'$'}i info 2>/dev/null | grep -m1 channel)"
        echo "temp=${'$'}(cat /sys/class/ieee80211/phy${'$'}p/hwmon*/temp1_input 2>/dev/null | head -n1)"
        echo "clients=${'$'}(iw dev ${'$'}i station dump 2>/dev/null | grep -c '^Station')"
      done
    else
      for u in 0 1 2 3; do
        i=${'$'}(nvram get wl${'$'}{u}_ifname); [ -z "${'$'}i" ] && continue
        echo "@@radio${'$'}u"; echo "ifname=${'$'}i"
        echo "ssid=${'$'}(nvram get wl${'$'}{u}_ssid)"; echo "radio=${'$'}(nvram get wl${'$'}{u}_radio)"
        echo "nband=${'$'}(nvram get wl${'$'}{u}_nband)"; echo "mode=${'$'}(nvram get wl${'$'}{u}_mode)"
        echo "net=${'$'}(nvram get wl${'$'}{u}_net_mode)"; echo "sec=${'$'}(nvram get wl${'$'}{u}_security_mode)"
        echo "crypto=${'$'}(nvram get wl${'$'}{u}_crypto)"; echo "closed=${'$'}(nvram get wl${'$'}{u}_closed)"
        echo "mac=${'$'}(nvram get wl${'$'}{u}_hwaddr)"
        if [ "${'$'}(wl -i ${'$'}i isup 2>/dev/null)" = 1 ]; then
          echo "up=1"
          echo "chanspec=${'$'}(wl -i ${'$'}i chanspec 2>/dev/null)"; echo "rate=${'$'}(wl -i ${'$'}i rate 2>/dev/null)"
          echo "tempsense=${'$'}(wl -i ${'$'}i phy_tempsense 2>/dev/null)"
          echo "clients=${'$'}(wl -i ${'$'}i assoclist 2>/dev/null | wc -l)"
        fi
      done
    fi
""".trimIndent()

/** "36/80 (0xe02a)" -> channel 36, 80 MHz, centre 42; "6u" -> 6, 40 MHz, centre 4; "6" -> 6, 20 MHz. */
internal fun parseChanspec(text: String): Triple<Int, Int, Double>? {
    val m = Regex("""^(?:6g)?(\d+)(?:([lu])|/(\d+))?""").find(text.trim()) ?: return null
    val ch = m.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
    val side = m.groupValues[2]
    val w = m.groupValues[3].toIntOrNull()
    return when {
        side == "l" -> Triple(ch, 40, ch + 2.0)
        side == "u" -> Triple(ch, 40, ch - 2.0)
        w == null || w <= 20 -> Triple(ch, 20, ch.toDouble())
        else -> Triple(ch, w, wideCenter(ch, w))
    }
}

/** Centre of the 40/80/160 MHz block a 5 GHz control channel belongs to. */
private fun wideCenter(ch: Int, w: Int): Double {
    val centers = when (w) {
        40 -> listOf(38, 46, 54, 62, 102, 110, 118, 126, 134, 142, 151, 159, 167, 175)
        80 -> listOf(42, 58, 106, 122, 138, 155, 171)
        else -> listOf(50, 114, 163)
    }
    return centers.minByOrNull { kotlin.math.abs(it - ch) }?.toDouble() ?: ch.toDouble()
}

/** Tomato64 `iw dev info`: "channel 36 (5180 MHz), width: 80 MHz, center1: 5210 MHz". */
internal fun parseIwChannel(text: String): Triple<Int, Int, Double>? {
    val ch = Regex("""channel (\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: return null
    val w = Regex("""width: (\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 20
    val c1 = Regex("""center1: (\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
    val center = when {
        c1 == null -> ch.toDouble()
        c1 < 3000 -> (c1 - 2407) / 5.0
        c1 < 5935 -> (c1 - 5000) / 5.0
        else -> (c1 - 5950) / 5.0
    }
    return Triple(ch, w, center)
}

internal fun parseRadios(sections: Map<String, String>): List<RadioInfo> = sections.mapNotNull { (id, body) ->
    val unit = Regex("^radio(\\d)$").find(id)?.groupValues?.get(1)?.toInt() ?: return@mapNotNull null
    val kv = body.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=').trim() }
    val t64 = kv["t64"] == "1"
    val up = if (t64) kv["radio"] == "1" else kv["up"] == "1"
    val chan = if (!up) null else if (t64) parseIwChannel(kv["iw"].orEmpty()) else parseChanspec(kv["chanspec"].orEmpty())
    val temp = if (t64) {
        kv["temp"]?.toIntOrNull()?.let { it / 1000 }
    } else {
        // "68 (0x44)", or "wl: Not up"
        Regex("""^\d+""").find(kv["tempsense"].orEmpty())?.value?.toIntOrNull()?.takeIf { it > 0 }?.let { it / 2 + 20 }
    }
    RadioInfo(
        unit = unit,
        tomato64 = t64,
        ifname = kv["ifname"].orEmpty(),
        ssid = kv["ssid"].orEmpty(),
        enabled = up,
        band = RouterApi.bandName(kv["nband"].orEmpty()),
        mode = kv["mode"].orEmpty().ifEmpty { "ap" },
        netMode = kv["net"].orEmpty(),
        security = kv["sec"].orEmpty(),
        crypto = kv["crypto"].orEmpty(),
        broadcast = if (t64) kv["hidden"]?.takeIf { it.isNotEmpty() }?.let { it != "1" } else kv["closed"]?.takeIf { it.isNotEmpty() }?.let { it == "0" },
        mac = kv["mac"].orEmpty().uppercase(),
        channel = chan?.first,
        widthMhz = chan?.second,
        centerChannel = chan?.third,
        rate = kv["rate"].orEmpty().takeIf { it.isNotEmpty() && it[0].isDigit() }.orEmpty(),
        clients = kv["clients"]?.toIntOrNull() ?: 0,
        tempC = temp?.takeIf { it in 1..150 },
    )
}

/**
 * CPU temperature, digits only (milli-°C or °C; see [parseCpuTemp]). Broadcom ARM: /proc/dmu/temperature
 * ("CPU temperature: 67°C" with a non-UTF-8 degree sign that must not reach the app). Tomato64 / x86: the
 * thermal zone that is the CPU, picked by its type (package / core / SoC first; "acpitz", the board's
 * often fake sensor, only when nothing else is there), then the CPU's hwmon. Never the first zone blindly.
 */
internal const val CPU_TEMP_SH =
    "if [ -r /proc/dmu/temperature ]; then head -n1 /proc/dmu/temperature | tr -cd '0-9\\n'; else b=; bp=99; " +
        "for z in /sys/class/thermal/thermal_zone*; do [ -r \$z/temp ] || continue; t=\$(cat \$z/type 2>/dev/null); v=\$(cat \$z/temp 2>/dev/null); " +
        "case \"\$v\" in ''|*[!0-9]*|0) continue;; esac; " +
        "case \"\$t\" in x86_pkg_temp|coretemp|k10temp|zenpower|*[Cc][Pp][Uu]*|*[Ss][Oo][Cc]*|cluster*) p=1;; acpitz) p=8;; *[Ww][Ii][Ff][Ii]*|iwl*|*nvme*|*[Bb]att*|*pch*|ath*|mt76*) p=9;; *) p=5;; esac; " +
        "[ \$p -lt \$bp ] && { bp=\$p; b=\$v; }; done; " +
        "if [ -z \"\$b\" ]; then for h in /sys/class/hwmon/hwmon*; do n=\$(cat \$h/name 2>/dev/null); " +
        "case \"\$n\" in coretemp|k10temp|zenpower|*[Cc][Pp][Uu]*|*[Ss][Oo][Cc]*) v=\$(cat \$h/temp1_input 2>/dev/null); " +
        "[ -n \"\$v\" ] && [ \"\$v\" -gt 0 ] 2>/dev/null && { b=\$v; break; };; esac; done; fi; echo \"\$b\"; fi"

/**
 * The DHCP lease file's content: the file named by `dhcp-leasefile=` in dnsmasq's own config (the Advanced >
 * DHCP/DNS page can move it), else the default /var/lib/misc/dnsmasq.leases.
 */
internal const val LEASES_SH =
    "f=\$(sed -n 's/^dhcp-leasefile=//p' /etc/dnsmasq.conf 2>/dev/null | tail -n1); " +
        "[ -r \"\$f\" ] || f=/var/lib/misc/dnsmasq.leases; cat \"\$f\" 2>/dev/null"

/** Degrees from the CPU temperature output (milli-°C when it's that large), null if none or nonsense. */
internal fun parseCpuTemp(text: String?): Int? {
    val n = Regex("""\d+""").find(text.orEmpty())?.value?.toIntOrNull() ?: return null
    val c = if (n > 1000) n / 1000 else n
    return c.takeIf { it in 1..150 }
}

/**
 * One line per radio, for the Monitor's Wi-Fi temperature graphs: "t <band> <milli-°C>" on Tomato64
 * (hwmon of the phy), "w <band> <phy_tempsense>" on FreshTomato (needs DETECT_T64 first).
 * Light on purpose: it runs on every poll.
 */
private val RADIO_TEMPS_SH = """
    if [ -n "${'$'}T64" ]; then
      for p in 0 1 2 3 4 5 6 7; do
        [ ${'$'}p -ge ${'$'}T64N ] && break
        [ -z "${'$'}(nvram get wifi_phy${'$'}{p}_ifaces)" ] && continue
        echo "t ${'$'}(nvram get wifi_phy${'$'}{p}_band) ${'$'}(cat /sys/class/ieee80211/phy${'$'}p/hwmon*/temp1_input 2>/dev/null | head -n1)"
      done
    else
      for u in 0 1 2 3; do
        i=${'$'}(nvram get wl${'$'}{u}_ifname); [ -z "${'$'}i" ] && continue
        echo "w ${'$'}(nvram get wl${'$'}{u}_nband) ${'$'}(wl -i ${'$'}i phy_tempsense 2>/dev/null | cut -d' ' -f1)"
      done
    fi
""".trimIndent()

/** Radio temperature (°C) by band name ("2.4GHz", "5GHz"…), the first radio of each band; from [RADIO_TEMPS_SH]. */
internal fun parseRadioTemps(text: String?): Map<String, Int> {
    val out = linkedMapOf<String, Int>()
    for (line in text.orEmpty().lines()) {
        val f = line.trim().split(Regex("\\s+"))
        if (f.size < 3) continue
        val raw = f[2].toIntOrNull() ?: continue
        val c = if (f[0] == "t") raw / 1000 else if (raw > 0) raw / 2 + 20 else continue
        if (c in 1..150) out.putIfAbsent(RouterApi.bandName(f[1]), c)
    }
    return out
}

/**
 * How full the NVRAM is, in percent. The router's own "size: N bytes (M left)" line (printed on stderr by
 * `nvram show`) says it for any NVRAM size; without it, the size of the dump against the 64 KB of
 * the older routers, or null when it is bigger than that (the real capacity is then unknown).
 */
internal fun parseNvramPercent(sizeLine: String?, dumpBytes: Long?): Double? {
    val m = Regex("""size:\s*(\d+)\s*bytes\s*\((\d+)\s*left\)""").find(sizeLine.orEmpty())
    if (m != null) {
        val used = m.groupValues[1].toDouble()
        val total = used + m.groupValues[2].toDouble()
        if (total > 0) return (used * 100.0 / total).coerceIn(0.0, 100.0)
    }
    val bytes = dumpBytes?.takeIf { it > 0 } ?: return null
    return (bytes * 100.0 / (64 * 1024)).takeIf { it <= 100.0 }
}

private fun parseWanState(s: String?) = when (s?.trim()) {
    "up" -> WanState.UP
    "connecting" -> WanState.CONNECTING
    else -> WanState.DOWN
}

data class Device(
    val mac: String,
    val ip: String,
    val name: String,
    val iface: String,
    val wireless: Boolean,
    val band: String?,
    val rssi: Int?,
    val leaseExpiresEpoch: Long?,
    val blocked: Boolean,
    /** Reserved (static DHCP) address, or null when the device has none. */
    val staticIp: String? = null,
    /** Connected right now: associated to WiFi, or a live ARP entry on the router. */
    val online: Boolean = true,
) {
    /** A reservation with no MAC set on the router: only a reserved address, not a real device. */
    val noMac get() = mac == NO_MAC

    /** Identifies the entry in the list; reservations without a MAC all share [NO_MAC], so the address is added. */
    val key get() = if (noMac) "$mac $ip" else mac
}

/** How the router stores a reservation whose MAC is "(unset)". Many reservations can share it. */
const val NO_MAC = "00:00:00:00:00:00"

data class WifiNetwork(
    /** nvram prefix of this network: "wl0" on FreshTomato, "wifi_phy0iface0" on Tomato64 */
    val id: String,
    /** Tomato64 (mac80211 / hostapd) instead of FreshTomato (Broadcom wl) */
    val tomato64: Boolean,
    val ifname: String,
    val ssid: String,
    val enabled: Boolean,
    val band: String,
    val channel: String,
    val security: String,
    val password: String,
    val clients: Int,
)

/** High level router operations, all implemented on top of [RouterClient.shell]. */
class RouterApi(val client: RouterShell) {

    suspend fun status(): RouterStatus {
        val out = client.read(
            """
            echo @@name; nvram get router_name
            echo @@model; nvram get t_model_name
            echo @@fw; nvram get os_version
            echo @@uptime; cat /proc/uptime
            echo @@load; cat /proc/loadavg
            echo @@cpu; head -n1 /proc/stat; sleep 1; head -n1 /proc/stat
            echo @@mem; grep -E '^(MemTotal|MemFree|Buffers|Cached):' /proc/meminfo
            echo @@wanip; nvram get wan_ipaddr
            echo @@wanproto; nvram get wan_proto
            echo @@wangw; g=${'$'}(nvram get wan_gateway_get); case "${'$'}g" in ''|0.0.0.0) nvram get wan_gateway ;; *) echo "${'$'}g" ;; esac
            echo @@dns; if [ "${'$'}(nvram get wan_dns_auto)" = 1 ]; then nvram get wan_get_dns; else nvram get wan_dns; [ "${'$'}(nvram get wan_addget)" = 1 ] && nvram get wan_get_dns; fi
            echo @@lanip; nvram get lan_ipaddr
            echo @@lans; for i in "" 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15; do f=${'$'}(nvram get lan${'$'}{i}_ifname); [ -z "${'$'}f" ] && continue; echo "${'$'}i|${'$'}f|${'$'}(nvram get lan${'$'}{i}_ipaddr)|${'$'}(nvram get lan${'$'}{i}_netmask)|${'$'}(nvram get lan${'$'}{i}_proto)|${'$'}(nvram get dhcpd${'$'}{i}_startip)|${'$'}(nvram get dhcpd${'$'}{i}_endip)"; done
            """.trimIndent() + "\n" + IPV6_SH + "\necho @@wanstate\n" + WAN_STATE_SH +
                "\necho @@cputemp\n" + CPU_TEMP_SH + "\n" + DETECT_T64 + "\n" + RADIOS_SH + "\n" + EXTRA_WANS_SH
        )
        val s = sections(out)
        val mem = s["mem"].orEmpty().lines().associate { line ->
            val parts = line.split(Regex("\\s+"))
            parts[0].trimEnd(':') to (parts.getOrNull(1)?.toLongOrNull() ?: 0L)
        }
        val freeKb = (mem["MemFree"] ?: 0) + (mem["Buffers"] ?: 0) + (mem["Cached"] ?: 0)
        return RouterStatus(
            routerName = s["name"].orEmpty(),
            model = s["model"].orEmpty(),
            firmware = s["fw"].orEmpty(),
            uptimeSeconds = s["uptime"].orEmpty().substringBefore(' ').substringBefore('.').toLongOrNull() ?: 0,
            load = s["load"].orEmpty().split(' ').take(3).joinToString("  "),
            memTotalKb = mem["MemTotal"] ?: 0,
            memFreeKb = freeKb,
            wanIp = s["wanip"].orEmpty(),
            wanProto = s["wanproto"].orEmpty(),
            wanGateway = s["wangw"].orEmpty(),
            // same list as the router's Overview (static + received, per its DNS settings), without the default :53
            dns = s["dns"].orEmpty().split(Regex("\\s+")).filter { it.isNotBlank() }
                .map { it.removeSuffix(":53") }.distinct().joinToString("\n"),
            lanIp = s["lanip"].orEmpty(),
            lanAddresses = parseLans(s["lans"]).map { "${it.ifname} (LAN${it.index}) - ${it.ip}/${it.prefix}" },
            dhcpRanges = parseLans(s["lans"]).filter { it.dhcp && it.start.isNotEmpty() }.map { "${it.ifname} (LAN${it.index}) - ${it.start} - ${it.end}" },
            wanState = parseWanState(s["wanstate"]),
            extraWans = parseExtraWans(s),
            wanIp6 = s["v6wan"].orEmpty().trim().substringBefore('/'),
            lanIp6 = s["v6lan"].orEmpty().trim().substringBefore('/'),
            dns6 = s["v6dns"].orEmpty().split(Regex("\\s+")).filter { ':' in it }.distinct().take(2).joinToString("\n"),
            cpuUsage = parseCpuUsage(s["cpu"]),
            cpuTempC = parseCpuTemp(s["cputemp"]),
            radios = parseRadios(s).sortedBy { it.unit },
        )
    }

    /** Light poll for the top bar's status pill. */
    suspend fun wanState(): WanState = pulse().wan

    /**
     * What the router reports on each poll: [cpuStat] is the first line of /proc/stat (for the CPU
     * share, from two polls), [loadAvg] the load average text, [memUsedKb] / [memTotalKb] the RAM,
     * [nvramPct] how full the NVRAM is, [wifiTempC] / [wifi5TempC] the 2.4 and 5 GHz radios (null if unknown).
     */
    class Pulse(
        val wan: WanState,
        val uptime: Long?,
        val cpuTempC: Int?,
        val loadAvg: String? = null,
        val cpuStat: String? = null,
        val memTotalKb: Long? = null,
        val memUsedKb: Long? = null,
        val nvramPct: Double? = null,
        /** Tomato64 only simulates NVRAM (on its storage), so how full it is means nothing there. */
        val emulatedNvram: Boolean = false,
        val wifiTempC: Int? = null,
        val wifi5TempC: Int? = null,
    )

    /** Light poll for the header and the Monitor's router data: internet status, uptime, temperatures and load. */
    suspend fun pulse(): Pulse {
        val s = sections(
            client.read(
                "echo @@wanstate\n$WAN_STATE_SH\necho @@uptime; cat /proc/uptime\necho @@cputemp\n$CPU_TEMP_SH\n" +
                    "echo @@load; cat /proc/loadavg\necho @@stat; head -n1 /proc/stat\n" +
                    "echo @@mem; grep -E '^(MemTotal|MemFree|Buffers|Cached):' /proc/meminfo\n" +
                    // Tomato64 runs on x86_64 / arm64 (FreshTomato on MIPS / 32-bit ARM), with or without WiFi
                    "case \"\$(uname -m)\" in x86_64|aarch64) echo @@emunvram; echo 1 ;; *) " +
                    "echo @@nvramsize; nvram show 2>&1 >/dev/null | grep '^size:'; " +
                    "echo @@nvram; nvram show 2>/dev/null | wc -c ;; esac\n" +
                    "echo @@radiotemps\n$DETECT_T64\n$RADIO_TEMPS_SH",
            ),
        )
        val radioTemps = parseRadioTemps(s["radiotemps"])
        val mem = s["mem"].orEmpty().lines().associate { l ->
            val p = l.split(Regex("\\s+"))
            p[0].trimEnd(':') to (p.getOrNull(1)?.toLongOrNull() ?: 0L)
        }
        val total = mem["MemTotal"]
        val free = mem["MemFree"]
        val used = if (total != null && free != null) total - free - (mem["Buffers"] ?: 0L) - (mem["Cached"] ?: 0L) else null
        return Pulse(
            parseWanState(s["wanstate"]),
            s["uptime"]?.substringBefore(' ')?.substringBefore('.')?.trim()?.toLongOrNull(),
            parseCpuTemp(s["cputemp"]),
            loadAvg = s["load"]?.split(Regex("\\s+"))?.take(3)?.joinToString(" "),
            cpuStat = s["stat"]?.lines()?.firstOrNull { it.startsWith("cpu ") },
            memTotalKb = total,
            memUsedKb = used?.coerceAtLeast(0L),
            nvramPct = parseNvramPercent(s["nvramsize"], s["nvram"]?.trim()?.toLongOrNull()),
            emulatedNvram = "emunvram" in s,
            wifiTempC = radioTemps[RouterApi.bandName("2")],
            wifi5TempC = radioTemps[RouterApi.bandName("1")],
        )
    }

    suspend fun devices(): List<Device> {
        val out = client.read(
            """
            $DETECT_T64
            echo @@arp; cat /proc/net/arp
            echo @@alive
            $PERM_ARP_PROBE_SH
            echo @@leases; $LEASES_SH
            echo @@bands
            ${WL_BANDS_SH.replace("\n", "\n            ")}
            echo @@wl
            ${WL_CLIENTS_SH.replace("\n", "\n            ")}
            echo @@blocked; iptables -L $BLOCK_CHAIN -n 2>/dev/null | grep -o 'MAC [0-9A-Fa-f:]*'
            echo @@lanip; nvram get lan_ipaddr
            echo @@static; nvram get dhcpd_static
            """.trimIndent()
        )
        val s = sections(out)

        val names = mutableMapOf<String, String>()
        val ips = linkedMapOf<String, String>()
        val ifaces = mutableMapOf<String, String>()
        val leases = mutableMapOf<String, Long>()
        // reservations per MAC: address to name (one MAC can have several)
        val reserved = mutableMapOf<String, MutableList<Pair<String, String>>>()
        val unset = mutableListOf<Device>()
        val arpLive = mutableSetOf<String>()

        // static DHCP: "MAC<IP<NAME<ARP>MAC<IP<NAME<ARP>..." (MAC may be "a,b")
        val lanPrefix = s["lanip"].orEmpty().trim().substringBeforeLast('.', "")
        s["static"].orEmpty().split('>').forEach { entry ->
            val f = entry.split('<')
            if (f.size >= 3) {
                // some builds store only the last octet
                val ip = if (f[1].isNotEmpty() && f[1].all(Char::isDigit) && lanPrefix.isNotEmpty()) "$lanPrefix.${f[1]}" else f[1]
                val macs = f[0].split(',').mapNotNull { normMac(it) }.filter { it != NO_MAC }
                macs.forEach { mac ->
                    if (ip.isBlank()) { if (f[2].isNotBlank()) names[mac] = f[2] }
                    else reserved.getOrPut(mac) { mutableListOf() } += ip to f[2]
                }
                // no MAC set: each one is an entry of its own, never merged by the empty MAC
                if (macs.isEmpty() && ip.isNotBlank() && (f[0].isBlank() || NO_MAC in f[0])) unset += Device(
                    mac = NO_MAC, ip = ip, name = f[2], iface = "", wireless = false, band = null, rssi = null,
                    leaseExpiresEpoch = null, blocked = false, staticIp = ip, online = false,
                )
            }
        }
        reserved.forEach { (mac, list) ->
            ips[mac] = list.first().first
            list.firstOrNull { it.second.isNotBlank() }?.let { names[mac] = it.second }
        }
        // dnsmasq leases: "expiry mac ip hostname clientid"
        s["leases"].orEmpty().lines().forEach { line ->
            val f = line.trim().split(Regex("\\s+"))
            if (f.size >= 4) {
                val mac = normMac(f[1]) ?: return@forEach
                ips[mac] = f[2]
                if (f[3] != "*" && !names.containsKey(mac)) names[mac] = f[3]
                f[0].toLongOrNull()?.let { leases[mac] = it }
            }
        }
        // ARP: "IP HWtype Flags HWaddress Mask Device"
        // Permanent entries (flag 0x4, static ARP for static DHCP IPs) never expire, so they say
        // nothing about the device being on; those count as online only if they answered a probe.
        val alive = s["alive"].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        s["arp"].orEmpty().lines().drop(1).forEach { line ->
            val f = line.trim().split(Regex("\\s+"))
            val flags = f.getOrNull(2)?.removePrefix("0x")?.toIntOrNull(16) ?: 0
            if (f.size >= 6 && flags != 0) {
                val mac = normMac(f[3]) ?: return@forEach
                if (mac == NO_MAC) return@forEach
                ips[mac] = f[0]
                ifaces[mac] = f[5]
                if (flags and 0x4 == 0 || f[0] in alive) arpLive += mac
            }
        }
        val bandOfIf = s["bands"].orEmpty().lines().mapNotNull { line ->
            val f = line.trim().split(' ')
            if (f.size >= 2) f[0] to bandName(f[1]) else null
        }.toMap()
        val wireless = mutableMapOf<String, Pair<String, Int?>>()
        s["wl"].orEmpty().lines().forEach { line ->
            val f = line.trim().split(Regex("\\s+"))
            if (f.size >= 2) {
                val mac = normMac(f[1]) ?: return@forEach
                wireless[mac] = f[0] to f.getOrNull(2)?.toIntOrNull()
            }
        }
        val blocked = s["blocked"].orEmpty().lines().mapNotNull { normMac(it.removePrefix("MAC").trim()) }.toSet()

        // remember who uses WiFi, so they still show as WiFi devices while offline
        DeviceMemory.rememberWireless(wireless.mapValues { (_, w) -> bandOfIf[w.first] })
        val all = LinkedHashSet<String>().apply { addAll(ips.keys); addAll(wireless.keys); addAll(blocked); remove(NO_MAC) }
        return all.map { mac ->
            val wl = wireless[mac]
            // with several reservations, the one for the address the device has now
            val res = reserved[mac]?.let { list -> list.firstOrNull { it.first == ips[mac] } ?: list.first() }
            Device(
                mac = mac,
                ip = ips[mac].orEmpty(),
                name = res?.second?.ifBlank { null } ?: names[mac].orEmpty(),
                iface = wl?.first ?: ifaces[mac].orEmpty(),
                // on WiFi now; or offline and last seen on WiFi (online but not on WiFi = wired right now)
                wireless = wl != null || (mac !in arpLive && DeviceMemory.wirelessBand(mac) != null),
                band = wl?.first?.let { bandOfIf[it] } ?: if (mac !in arpLive) DeviceMemory.wirelessBand(mac)?.ifEmpty { null } else null,
                rssi = wl?.second,
                leaseExpiresEpoch = leases[mac],
                blocked = mac in blocked,
                staticIp = res?.first,
                online = wl != null || mac in arpLive,
            )
        }.plus(unset.distinctBy { it.ip }).sortedWith(DEVICE_ORDER)
    }

    /**
     * Blocks a device from reaching the internet (FORWARD chain, matches by MAC).
     * Lives until the firewall restarts / the router reboots.
     */
    suspend fun setBlocked(mac: String, block: Boolean) {
        val m = normMac(mac) ?: throw RouterException(Err.BAD_MAC)
        val rule = "-m mac --mac-source $m -j DROP"
        val cmd = if (block) {
            """
            for t in iptables ip6tables; do
              ${'$'}t -N $BLOCK_CHAIN 2>/dev/null
              ${'$'}t -L FORWARD -n 2>/dev/null | grep -q '^$BLOCK_CHAIN ' || ${'$'}t -I FORWARD 1 -j $BLOCK_CHAIN 2>/dev/null
              ${'$'}t -D $BLOCK_CHAIN $rule 2>/dev/null
              ${'$'}t -A $BLOCK_CHAIN $rule 2>/dev/null
            done
            echo ok
            """.trimIndent()
        } else {
            """
            for t in iptables ip6tables; do
              while ${'$'}t -D $BLOCK_CHAIN $rule 2>/dev/null; do :; done
            done
            echo ok
            """.trimIndent()
        }
        client.shell(cmd)
    }

    suspend fun wakeOnLan(mac: String): String {
        val m = normMac(mac) ?: throw RouterException(Err.BAD_MAC)
        val lan = "\$(nvram get lan_ifname)"
        return client.shell("ether-wake -b -i $lan $m 2>&1 || ether-wake -i $lan $m 2>&1; echo done")
    }

    /**
     * WiFi networks on either firmware:
     *  - FreshTomato: one per radio, wlN_ssid / wlN_radio / wlN_wpa_psk..., clients from `wl assoclist`
     *  - Tomato64: every access-point interface wifi_phyNifaceM_* (essid / enable / key / encryption),
     *    band and channel on the radio (wifi_phyN_band / _channel), clients from `iw station dump`
     */
    suspend fun wifiNetworks(): List<WifiNetwork> {
        val out = client.read(
            """
            $DETECT_T64
            if [ -n "${'$'}T64" ]; then
              for p in 0 1 2 3 4 5 6 7; do
                [ ${'$'}p -ge ${'$'}T64N ] && break
                n=${'$'}(nvram get wifi_phy${'$'}{p}_ifaces); [ -z "${'$'}n" ] && continue
                j=0
                while [ ${'$'}j -lt ${'$'}n ]; do
                  t=wifi_phy${'$'}{p}iface${'$'}{j}
                  m=${'$'}(nvram get ${'$'}{t}_mode)
                  if [ -z "${'$'}m" ] || [ "${'$'}m" = ap ]; then
                    i=${'$'}(nvram get ${'$'}{t}_ifname); [ -z "${'$'}i" ] && i=phy${'$'}p-ap${'$'}j
                    echo "@@${'$'}t"
                    echo "t64=1"
                    echo "ifname=${'$'}i"
                    echo "ssid=${'$'}(nvram get ${'$'}{t}_essid)"
                    echo "radio=${'$'}(nvram get ${'$'}{t}_enable)"
                    echo "nband=${'$'}(nvram get wifi_phy${'$'}{p}_band)"
                    echo "channel=${'$'}(nvram get wifi_phy${'$'}{p}_channel)"
                    echo "security=${'$'}(nvram get ${'$'}{t}_encryption)"
                    echo "psk=${'$'}(nvram get ${'$'}{t}_key)"
                    echo "clients=${'$'}(iw dev ${'$'}i station dump 2>/dev/null | grep -c '^Station')"
                  fi
                  j=${'$'}((j+1))
                done
              done
            else
              for u in 0 1 2 3; do
                i=${'$'}(nvram get wl${'$'}{u}_ifname); [ -z "${'$'}i" ] && continue
                echo "@@wl${'$'}u"
                echo "ifname=${'$'}i"
                echo "ssid=${'$'}(nvram get wl${'$'}{u}_ssid)"
                echo "radio=${'$'}(nvram get wl${'$'}{u}_radio)"
                echo "nband=${'$'}(nvram get wl${'$'}{u}_nband)"
                echo "channel=${'$'}(nvram get wl${'$'}{u}_channel)"
                echo "security=${'$'}(nvram get wl${'$'}{u}_security_mode)"
                echo "psk=${'$'}(nvram get wl${'$'}{u}_wpa_psk)"
                echo "clients=${'$'}(wl -i ${'$'}i assoclist 2>/dev/null | wc -l)"
              done
            fi
            """.trimIndent()
        )
        return sections(out).mapNotNull { (id, body) ->
            if (!WIFI_ID.matches(id)) return@mapNotNull null
            val kv = body.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            val t64 = kv["t64"] == "1"
            WifiNetwork(
                id = id,
                tomato64 = t64,
                ifname = kv["ifname"].orEmpty(),
                ssid = kv["ssid"].orEmpty(),
                enabled = if (t64) kv["radio"] == "1" else kv["radio"] != "0",
                band = bandName(kv["nband"].orEmpty()),
                channel = kv["channel"].orEmpty().let { if (it.isEmpty() || it == "auto") "0" else it },
                security = kv["security"].orEmpty(),
                password = kv["psk"].orEmpty(),
                clients = kv["clients"]?.trim()?.toIntOrNull() ?: 0,
            )
        }
    }

    /**
     * The WiFi networks around the router, like Tools > Wireless Survey, plus the router's own
     * networks (marked [NearbyNetwork.mine], without a signal level).
     * Without [rescan] this only reads what the radios already found (nothing changes on the
     * router). With [rescan] every radio that is on scans again first; while it does, the
     * router's WiFi pauses for a few seconds.
     */
    suspend fun nearbyNetworks(rescan: Boolean): List<NearbyNetwork> {
        val r = if (rescan) "1" else ""
        val script = "echo @@nearby\nR=$r\n$DETECT_T64\n$RADIOS_SH\n" + """
            if [ -n "${'$'}T64" ]; then
              for p in 0 1 2 3 4 5 6 7; do
                [ ${'$'}p -ge ${'$'}T64N ] && break
                [ -z "${'$'}(nvram get wifi_phy${'$'}{p}_ifaces)" ] && continue
                [ "${'$'}(nvram get wifi_phy${'$'}{p}iface0_enable)" = 1 ] || continue
                i=${'$'}(nvram get wifi_phy${'$'}{p}iface0_ifname); [ -z "${'$'}i" ] && i=phy${'$'}p-ap0
                [ -n "${'$'}R" ] && iw dev ${'$'}i scan ap-force >/dev/null 2>&1
                echo "@@scan${'$'}p"; iw dev ${'$'}i scan dump 2>/dev/null
              done
            else
              L=
              for u in 0 1 2 3; do
                i=${'$'}(nvram get wl${'$'}{u}_ifname); [ -z "${'$'}i" ] && continue
                [ "${'$'}(wl -i ${'$'}i isup 2>/dev/null)" = 1 ] && L="${'$'}L ${'$'}u:${'$'}i"
              done
              if [ -n "${'$'}R" ] && [ -n "${'$'}L" ]; then
                for x in ${'$'}L; do wl -i ${'$'}{x#*:} scan >/dev/null 2>&1; done
                sleep 5
              fi
              for x in ${'$'}L; do echo "@@scan${'$'}{x%%:*}"; wl -i ${'$'}{x#*:} scanresults 2>/dev/null; done
            fi
        """.trimIndent()
        val s = sections(if (rescan) client.shell(script) else client.read(script))
        val radios = parseRadios(s).filter { it.enabled && it.channel != null }
        val mine = radios.map { rd ->
            val ch = rd.channel!!
            NearbyNetwork(
                ssid = rd.ssid, bssid = rd.mac.uppercase(), band = bandKey(rd.band), channel = ch,
                widthMhz = rd.widthMhz ?: 20, center = rd.centerChannel ?: ch.toDouble(),
                rssi = null, security = "", mine = true,
            )
        }
        val own = mine.map { it.bssid }.filter { it.isNotEmpty() }.toSet()
        val found = radios.flatMap { rd ->
            val text = s["scan${rd.unit}"].orEmpty()
            if (rd.tomato64) parseIwScan(text) else parseWlScan(text)
        }
            .filter { it.bssid !in own }
            // both radios can hear the same network: keep it once
            .distinctBy { it.bssid.ifEmpty { "${it.ssid}/${it.channel}" } }
        return mine + found.sortedByDescending { it.rssi ?: -200 }
    }

    /** Turns a WiFi network on/off immediately and saves the setting. */
    suspend fun setRadio(n: WifiNetwork, on: Boolean) {
        require(WIFI_ID.matches(n.id))
        val v = if (on) 1 else 0
        client.shell(
            if (n.tomato64) {
                "nvram set ${n.id}_enable=$v; nvram commit >/dev/null; (sleep 1; service wifi reload) >/dev/null 2>&1 &"
            } else {
                "nvram set ${n.id}_radio=$v; nvram commit >/dev/null; " +
                    "wl -i ${q(n.ifname)} radio ${if (on) "on" else "off"}; " +
                    "(sleep 1; service wireless restart) >/dev/null 2>&1 &"
            }
        )
    }

    /** Changes SSID and/or WPA password, saves, and restarts / reloads WiFi. */
    suspend fun updateWifi(n: WifiNetwork, ssid: String, password: String?) {
        require(WIFI_ID.matches(n.id))
        if (ssid.isEmpty() || ssid.toByteArray().size > 32) throw RouterException(Err.BAD_SSID)
        if (password != null && (password.length !in 8..63)) throw RouterException(Err.BAD_WIFI_PASS)
        val p = n.id
        val sb = StringBuilder()
        if (n.tomato64) {
            sb.append("nvram set ${p}_essid=${q(ssid)}; ")
            if (password != null) {
                sb.append("nvram set ${p}_key=${q(password)}; ")
                // an open network gets WPA2-PSK when a password is set (owe / none have no key)
                sb.append("case \"\$(nvram get ${p}_encryption)\" in none|owe|\"\") nvram set ${p}_encryption=psk2; nvram set ${p}_cipher=auto;; esac; ")
            }
            sb.append("nvram commit >/dev/null; (sleep 1; service wifi reload) >/dev/null 2>&1 &")
        } else {
            sb.append("nvram set ${p}_ssid=${q(ssid)}; ")
            if (password != null) {
                sb.append("nvram set ${p}_wpa_psk=${q(password)}; ")
                sb.append("case \"\$(nvram get ${p}_security_mode)\" in disabled|\"\") nvram set ${p}_security_mode=wpa2_personal; nvram set ${p}_crypto=aes;; esac; ")
            }
            sb.append("nvram commit >/dev/null; (sleep 1; service wireless restart) >/dev/null 2>&1 &")
        }
        client.shell(sb.toString())
    }

    suspend fun ping(host: String, count: Int, size: Int): String {
        val h = checkHost(host)
        return client.read("ping -c ${count.coerceIn(1, 20)} -s ${size.coerceIn(8, 1472)} -W 2 $h 2>&1")
    }

    suspend fun traceroute(host: String): String {
        val h = checkHost(host)
        return client.read("traceroute -w 2 -q 1 -m 20 $h 2>&1")
    }

    suspend fun nslookup(host: String): String {
        val h = checkHost(host)
        return client.read("nslookup $h 2>&1")
    }

    suspend fun reboot() {
        client.shell("(sleep 2; reboot) >/dev/null 2>&1 &")
    }

    suspend fun run(command: String): String = client.shell("$command 2>&1")

    companion object {
        const val BLOCK_CHAIN = "TTRBLOCK"

        /** Devices A–Z by name (any language, ignoring case); unnamed ones last, by IP. */
        private val NAME_COLLATOR: java.text.Collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.SECONDARY }
        val DEVICE_ORDER: Comparator<Device> = compareBy<Device> { it.name.isBlank() }
            .thenComparator { a, b -> NAME_COLLATOR.compare(a.name.trim(), b.name.trim()) }
            .thenBy { ipSortKey(it.ip) }

        /**
         * Probes every permanent (static) ARP entry in parallel and prints the IPs that answer.
         * arping gets a reply even from PCs whose firewall drops ping; ping is the fallback.
         * One line, so it can be dropped into an indented script.
         */
        const val PERM_ARP_PROBE_SH =
            "A=\$(command -v arping); awk 'NR>1 && \$3!=\"0x0\" && \$3!=\"0x2\" {print \$1, \$6}' /proc/net/arp | " +
                "{ while read i d; do ( if [ -n \"\$A\" ]; then arping -q -f -c1 -w1 -I \$d \$i; else ping -c1 -W1 \$i; fi " +
                ">/dev/null 2>&1 && echo \$i ) & done; wait; }"
        private val HOST_RE = Regex("^[A-Za-z0-9.:\\-]{1,253}$")

        fun checkHost(host: String): String {
            val h = host.trim()
            if (!HOST_RE.matches(h) || h.startsWith("-")) throw RouterException(Err.BAD_HOST)
            return h
        }

        /** "wl0" (FreshTomato) or "wifi_phy0iface0" (Tomato64) */
        private val WIFI_ID = Regex("^(wl[0-3]|wifi_phy[0-7]iface[0-9]+)$")

        fun normMac(s: String): String? {
            val m = s.trim().uppercase()
            return if (Regex("^([0-9A-F]{2}:){5}[0-9A-F]{2}$").matches(m)) m else null
        }

        /** FreshTomato wlX_nband (2 / 1 / 4) or Tomato64 wifi_phyX_band (2g / 5g / 6g). */
        fun bandName(nband: String) = when (nband.trim()) {
            "2", "2g" -> "2.4GHz"
            "1", "5g" -> "5GHz"
            "4", "6g" -> "6GHz"
            "60g" -> "60GHz"
            else -> "WiFi"
        }

        /**
         * Shell prelude that sets T64=1 on Tomato64. Tomato64 runs WiFi with mac80211 / hostapd:
         * no Broadcom `wl` tool, settings in wifi_phyN* / wifi_phyNifaceM_* instead of wlN_*.
         */
        const val DETECT_T64 = "T64=; if ! command -v wl >/dev/null 2>&1 && [ -n \"\$(nvram get wifi_phy0_ifaces)\" ]; then T64=1; fi; " +
            // T64N = radios that really exist, as on Tomato64's own WiFi page
            // (nvram also keeps default settings for radios the router doesn't have)
            "T64N=\$(nvram get wifi_phy_count); if [ -z \"\$T64N\" ] || [ \"\$T64N\" = 0 ]; then T64N=\$(nvram get wifi_phy_count_expected); fi; [ -z \"\$T64N\" ] && T64N=8"

        /**
         * Prints "ifname band" for every wireless (access point) interface, on either firmware.
         * Needs [DETECT_T64] first.
         */
        val WL_BANDS_SH = """
            if [ -n "${'$'}T64" ]; then
              for p in 0 1 2 3 4 5 6 7; do [ ${'$'}p -ge ${'$'}T64N ] && break; n=${'$'}(nvram get wifi_phy${'$'}{p}_ifaces); [ -z "${'$'}n" ] && continue; b=${'$'}(nvram get wifi_phy${'$'}{p}_band); j=0
                while [ ${'$'}j -lt ${'$'}n ]; do i=${'$'}(nvram get wifi_phy${'$'}{p}iface${'$'}{j}_ifname); [ -z "${'$'}i" ] && i=phy${'$'}p-ap${'$'}j; echo "${'$'}i ${'$'}b"; j=${'$'}((j+1)); done
              done
            else
              for u in 0 1 2 3; do i=${'$'}(nvram get wl${'$'}{u}_ifname); [ -n "${'$'}i" ] && echo "${'$'}i ${'$'}(nvram get wl${'$'}{u}_nband)"; done
            fi
        """.trimIndent()

        /** Prints "ifname MAC rssi" for every associated wireless client, on either firmware. */
        val WL_CLIENTS_SH = """
            if [ -n "${'$'}T64" ]; then
              for i in ${'$'}(iw dev 2>/dev/null | awk '/Interface/{print ${'$'}2}'); do
                iw dev ${'$'}i station dump 2>/dev/null | awk -v i=${'$'}i '/^Station/{m=${'$'}2} /^[ \t]*signal:/{print i, m, ${'$'}2}'
              done
            else
              for i in ${'$'}(nvram get wl_ifnames); do for m in ${'$'}(wl -i ${'$'}i assoclist 2>/dev/null | awk '{print ${'$'}2}'); do echo "${'$'}i ${'$'}m ${'$'}(wl -i ${'$'}i rssi ${'$'}m 2>/dev/null)"; done; done
            fi
        """.trimIndent()

        private fun ipSortKey(ip: String): Long =
            ip.split('.').mapNotNull { it.toLongOrNull() }.let { p ->
                if (p.size == 4) (p[0] shl 24) + (p[1] shl 16) + (p[2] shl 8) + p[3] else Long.MAX_VALUE
            }

        /** Splits "@@key\n...\n@@key2\n..." output into a map. */
        fun sections(out: String): Map<String, String> {
            val map = linkedMapOf<String, String>()
            var key: String? = null
            val sb = StringBuilder()
            for (line in out.lines()) {
                if (line.startsWith("@@")) {
                    key?.let { map[it] = sb.toString().trim() }
                    key = line.removePrefix("@@").trim()
                    sb.clear()
                } else if (key != null) {
                    sb.append(line).append('\n')
                }
            }
            key?.let { map[it] = sb.toString().trim() }
            return map
        }
    }
}

/** Busy share between two "cpu ..." lines of /proc/stat (idle + iowait count as idle). */
internal fun parseCpuUsage(text: String?): Float? {
    val samples = text.orEmpty().lines().filter { it.startsWith("cpu ") }
        .map { l -> l.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() } }
    if (samples.size < 2 || samples[0].size < 4 || samples[1].size < 4) return null
    val (a, b) = samples
    val idle = (b[3] + b.getOrElse(4) { 0 }) - (a[3] + a.getOrElse(4) { 0 })
    val total = b.sum() - a.sum()
    if (total <= 0) return null
    return (1f - idle.toFloat() / total).coerceIn(0f, 1f)
}

internal data class LanInfo(val index: Int, val ifname: String, val ip: String, val prefix: Int, val dhcp: Boolean, val start: String, val end: String)

/** Lines "i|ifname|ip|netmask|proto|dhcp start|dhcp end" for LAN0..15 (FreshTomato has 4 bridges, Tomato64 more); unused bridges are skipped. */
internal fun parseLans(text: String?): List<LanInfo> = text.orEmpty().lines().mapNotNull { line ->
    val f = line.trim().split('|')
    if (f.size < 7 || f[1].isBlank() || f[2].isBlank()) return@mapNotNull null
    val prefix = f[3].split('.').mapNotNull { it.toIntOrNull() }.sumOf { Integer.bitCount(it and 0xFF) }
    LanInfo(f[0].toIntOrNull() ?: 0, f[1], f[2], prefix, f[4] == "dhcp", f[5], f[6])
}

/** A WiFi network the router can hear (or one of its own, [mine]). */
data class NearbyNetwork(
    val ssid: String,
    val bssid: String,
    /** "2" (2.4 GHz), "5" or "6" */
    val band: String,
    /** control (primary) channel */
    val channel: Int,
    val widthMhz: Int,
    /** middle of the channels the network takes up */
    val center: Double,
    /** dBm; null for the router's own networks */
    val rssi: Int?,
    /** "open", "wep", "wpa", "wpa2", "wpa2/3", "wpa3", or "" when unknown */
    val security: String,
    val mine: Boolean,
)

private fun bandKey(b: String) = when {
    b.startsWith("2") -> "2"
    b.startsWith("6") -> "6"
    else -> "5"
}

private fun bandOfChannel(ch: Int) = if (ch <= 14) "2" else "5"

/**
 * FreshTomato `wl scanresults`: one block per network, starting with `SSID: "name"`, with
 * `RSSI: -77 dBm`, `BSSID: ..`, `Channel: 6u`, `Chanspec: 2.4GHz channel 4 40MHz`,
 * `Primary channel: 6` and RSN / WPA sections.
 */
internal fun parseWlScan(text: String): List<NearbyNetwork> =
    text.split(Regex("(?m)^(?=SSID: )")).filter { it.startsWith("SSID: ") }.mapNotNull { b ->
        val ssid = Regex("^SSID: \"(.*)\"").find(b)?.groupValues?.get(1).orEmpty()
        val rssi = Regex("""RSSI: (-?\d+) dBm""").find(b)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it < 0 } // 0 = not measured
        val bssid = Regex("""BSSID: ((?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2})""").find(b)?.groupValues?.get(1)?.uppercase().orEmpty()
        val prim = Regex("""Primary channel: (\d+)""").find(b)?.groupValues?.get(1)?.toIntOrNull()
        val cs = Regex("""Chanspec: ([\d.]+)GHz channel (\d+) (\d+)MHz""").find(b)
        var t = Regex("""\bChannel: (\S+)""").find(b)?.groupValues?.get(1)?.let { parseChanspec(it) }
        if (cs != null) {
            val c = cs.groupValues[2].toInt()
            val w = cs.groupValues[3].toInt()
            val p = prim ?: t?.first ?: c
            if (t == null || w > t.second) t = Triple(p, w, if (w <= 20) p.toDouble() else c.toDouble())
        }
        val (ch, w, center) = t ?: return@mapNotNull null
        val band = when (cs?.groupValues?.get(1)) {
            "2.4" -> "2"
            "5" -> "5"
            "6" -> "6"
            else -> bandOfChannel(ch)
        }
        val rsn = Regex("(?m)^RSN:").containsMatchIn(b)
        val sae = "Unknown-RSN(#8)" in b || "SAE" in b
        val psk = "WPA-PSK" in b || "WPA2-PSK" in b
        val sec = when {
            rsn && sae && psk -> "wpa2/3"
            rsn && sae -> "wpa3"
            rsn -> "wpa2"
            Regex("(?m)^WPA:").containsMatchIn(b) -> "wpa"
            Regex("Capability:[^\n]*WEP").containsMatchIn(b) -> "wep"
            else -> "open"
        }
        NearbyNetwork(ssid, bssid, band, ch, w, center, rssi, sec, false)
    }

/**
 * Tomato64 `iw dev X scan dump`: blocks starting with "BSS aa:bb:..", with `freq: 2437`,
 * `signal: -77.00 dBm`, `SSID: name`, HT `primary channel` / `secondary channel offset` and
 * VHT `channel width` / `center freq segment 1`.
 */
internal fun parseIwScan(text: String): List<NearbyNetwork> =
    text.split(Regex("(?m)^(?=BSS [0-9a-fA-F]{2}:)")).filter { it.startsWith("BSS ") }.mapNotNull { b ->
        val bssid = Regex("""^BSS ((?:[0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2})""").find(b)?.groupValues?.get(1)?.uppercase() ?: return@mapNotNull null
        val freq = Regex("""freq: (\d+)""").find(b)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
        val rssi = Regex("""signal: (-?\d+)""").find(b)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it < 0 }
        val ssid = Regex("""(?m)^\s*SSID: ?(.*)$""").find(b)?.groupValues?.get(1)?.trim().orEmpty()
        val band = when {
            freq < 3000 -> "2"
            freq < 5925 -> "5"
            else -> "6"
        }
        val fromFreq = when (band) {
            "2" -> if (freq == 2484) 14 else (freq - 2407) / 5
            "5" -> (freq - 5000) / 5
            else -> (freq - 5950) / 5
        }
        val ch = Regex("""primary channel: (\d+)""").find(b)?.groupValues?.get(1)?.toIntOrNull() ?: fromFreq
        val vht = Regex("""\* channel width: (\d)""").find(b)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val seg1 = Regex("""center freq segment 1: (\d+)""").find(b)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val off = Regex("""secondary channel offset: (\w+)""").find(b)?.groupValues?.get(1)
        val (w, center) = when {
            vht in 1..3 && seg1 > 0 -> (if (vht == 1) 80 else 160) to seg1.toDouble()
            off == "above" -> 40 to ch + 2.0
            off == "below" -> 40 to ch - 2.0
            else -> 20 to ch.toDouble()
        }
        val rsn = Regex("""(?m)^\s*RSN:""").containsMatchIn(b)
        val sec = when {
            rsn && "SAE" in b && "PSK" in b -> "wpa2/3"
            rsn && "SAE" in b -> "wpa3"
            rsn -> "wpa2"
            Regex("""(?m)^\s*WPA:""").containsMatchIn(b) -> "wpa"
            Regex("capability:[^\n]*Privacy").containsMatchIn(b) -> "wep"
            else -> "open"
        }
        NearbyNetwork(ssid, bssid, band, ch, w, center, rssi, sec, false)
    }
