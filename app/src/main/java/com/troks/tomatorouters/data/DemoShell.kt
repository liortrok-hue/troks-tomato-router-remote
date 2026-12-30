package com.troks.tomatorouters.data

import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * A simulated FreshTomato router for demo mode (store screenshots, Google Play review,
 * trying the app without a router). It answers the same shell commands the real API sends.
 *
 * All addresses are fake: LAN 10.0.0.0/24, WAN from the documentation range 203.0.113.0/24,
 * and made-up MAC addresses. Changes are kept in memory only.
 */
class DemoShell(
    /** Act like Tomato64 (mac80211 / hostapd WiFi) instead of FreshTomato; login "demo64" / "demo". */
    private val tomato64: Boolean = false,
) : RouterShell {

    /** Tomato64 interface name for a FreshTomato one (eth1 = 2.4 GHz radio, eth2 = 5 GHz). */
    private fun t64If(i: String?) = when (i) { "eth1" -> "phy0-ap0"; "eth2" -> "phy1-ap0"; else -> i }

    private data class Dev(val mac: String, val ip: String, val name: String, val wlIf: String?, val rssi: Int?, val avgMbit: Double)

    private val devices = listOf(
        Dev("3C:5A:B4:10:22:01", "10.0.0.11", "Living-Room-TV", "eth2", -48, 18.0),
        Dev("A4:83:E7:2B:61:02", "10.0.0.12", "Pixel-9", "eth2", -55, 6.0),
        Dev("F0:18:98:3C:44:03", "10.0.0.13", "iPad-Kids", "eth1", -63, 3.5),
        Dev("00:11:32:5D:08:04", "10.0.0.20", "NAS-Storage", null, null, 9.0),
        Dev("8C:85:90:6E:11:05", "10.0.0.15", "Work-Laptop", "eth2", -52, 4.0),
        Dev("DC:A6:32:7F:91:06", "10.0.0.31", "Game-Console", null, null, 12.0),
        Dev("50:C7:BF:80:2A:07", "10.0.0.40", "Smart-Plug", "eth1", -71, 0.02),
        Dev("30:FD:38:91:3B:08", "10.0.0.41", "Smart-Speaker", "eth1", -60, 0.4),
        Dev("64:16:66:A2:4C:09", "10.0.0.50", "Printer", null, null, 0.01),
        Dev("B8:27:EB:B3:5D:0A", "10.0.0.60", "Home-Server", null, null, 1.5),
    )

    private val blocked = mutableSetOf<String>()

    private val nvram = mutableMapOf(
        "ddnsx0" to "duckdns<<troks-home<<<<1a2b3c4d-demo-token",
        "ddnsx0_refresh" to "28",
        "router_name" to "Troks-Home",
        "t_model_name" to "Netgear R7000",
        "os_version" to "2026.5 K26ARM USB AIO-64K",
        "wan_proto" to "pppoe",
        "wan_iface" to "ppp0",
        "wan_ifname" to "vlan2",
        "wan_ipaddr" to "203.0.113.45",
        "wan_netmask" to "255.255.255.255",
        "wan_gateway" to "203.0.113.1",
        "wan_get_dns" to "1.1.1.1 8.8.8.8",
        "wan_dns" to "1.1.1.1 8.8.8.8",
        "wan_dns_auto" to "0",
        "wan_ppp_username" to "user@isp.example",
        "wan_ppp_passwd" to "demo-password",
        "wan_ppp_service" to "",
        "wan_ppp_demand" to "0",
        "wan_ppp_redialperiod" to "20",
        "wan_ppp_idletime" to "5",
        "wan_mtu_enable" to "0",
        "wan_mtu" to "1492",
        "lan_ipaddr" to "10.0.0.1",
        "lan_ifname" to "br0",
        "mwan_num" to "1",
        "wl_ifnames" to "eth1 eth2",
        "wl0_ifname" to "eth1", "wl0_ssid" to "Troks-Home", "wl0_radio" to "1", "wl0_nband" to "2",
        "wl0_channel" to "6", "wl0_security_mode" to "wpa2_personal", "wl0_wpa_psk" to "DemoPass2026",
        "wl1_ifname" to "eth2", "wl1_ssid" to "Troks-Home-5G", "wl1_radio" to "1", "wl1_nband" to "1",
        "wl1_channel" to "36", "wl1_security_mode" to "wpa2_personal", "wl1_wpa_psk" to "DemoPass2026",
        "portforward" to "1<1<<8443<443<10.0.0.20<NAS web>1<3<<25565<<10.0.0.31<Game server>0<1<<3389<<10.0.0.15<Remote desktop",
        "dmz_enable" to "0", "dmz_ipaddr" to "", "dmz_sip" to "", "dmz_ra" to "1",
        "dhcpd_static" to "00:11:32:5D:08:04<10.0.0.20<NAS-Storage<1>DC:A6:32:7F:91:06<10.0.0.31<Game-Console<0>64:16:66:A2:4C:09<10.0.0.50<Printer<0>",
        "http_enable" to "1", "https_enable" to "1", "http_lanport" to "80", "https_lanport" to "443",
        "remote_management" to "1", "remote_mgt_https" to "1", "http_wanport" to "8443", "rmgt_sip" to "",
        "sshd_eas" to "1", "sshd_port" to "22", "sshd_remote" to "0", "sshd_rport" to "2222", "sshd_pass" to "1",
        "telnetd_eas" to "0", "http_username" to "admin",
        "cstats_enable" to "1",
    )

    // live counters
    private val start = System.nanoTime()
    private var lastTick = start
    private val ifCounters = mutableMapOf(
        "lo" to longArrayOf(1_000_000, 1_000_000),
        "ppp0" to longArrayOf(48_000_000_000, 6_100_000_000),
        "vlan2" to longArrayOf(49_000_000_000, 6_300_000_000),
        "br0" to longArrayOf(7_200_000_000, 51_000_000_000),
        "eth1" to longArrayOf(900_000_000, 6_400_000_000),
        "eth2" to longArrayOf(3_100_000_000, 29_000_000_000),
    )
    private val ipCounters = devices.associate { it.ip to longArrayOf(Random.nextLong(1_000_000_000), Random.nextLong(5_000_000_000)) }

    /** Pretends to upload (about 6 s) and has the router accept the image; nothing is flashed. */
    override suspend fun uploadFirmware(
        fileName: String,
        size: Long,
        open: () -> java.io.InputStream,
        onProgress: (Long) -> Unit,
    ): UpgradeResult {
        val total = size.coerceAtLeast(1)
        for (i in 1..30) { delay(200); onProgress(total * i / 30) }
        delay(2500)
        return UpgradeResult.Started(null)
    }

    override suspend fun shell(command: String): String {
        delay(200)
        tick()
        val c = command
        return when {
            // Administration > Upgrade details (firmwareInfo)
            "echo @@rom" in c -> if (tomato64) "@@ver\n2026.4 x86_64 AIO\n@@model\nx86_64\n@@rom\ntomato64-2026.4-uefi-x86_64_v2+-update.tzst\n" +
                "@@ram\n3221225472\n@@disk\n2147483648\n@@boot\nuefi\n@@jffs\n0/1\n@@remote\n0\n@@t64\n1"
            else "@@ver\n2026.5 K26ARM USB AIO-64K\n@@model\nAsus RT-AC68U\n@@rom\nfreshtomato-RT-AC68U-ARM_NG-2026.5-AIO-64K.trx\n" +
                "@@ram\n183500800\n@@disk\n\n@@boot\n\n@@jffs\n0/1\n@@remote\n0\n@@t64\n"
            "echo @@nearby" in c -> "@@nearby\n" + radiosOut() + nearbyOut()
            // FreshTomato's update check (tomatoanon): a newer version is out
            "echo @@tool" in c -> "@@tool\n1\n@@t64\n${if (tomato64) "1" else ""}\n@@notify\n1\n@@cur\n${if (tomato64) "2026.4" else "2026.5"}\n@@ver\nhave_update=${if (tomato64) "2026.5" else "2026.6"}"
            "echo @@arp" in c -> devicesOut()
            "echo @@name" in c -> statusOut()
            "echo @@wanstate" in c -> "@@wanstate\nup\n@@uptime\n${1_209_600 + (System.nanoTime() - start) / 1_000_000_000}.42 2400000.00\n@@cputemp\n${demoCpuTemp()}" +
                // the Monitor's live router data: load, CPU, RAM, NVRAM and the two radios' temperatures
                "\n@@load\n0.18 0.12 0.09 1/142 4321\n@@stat\ncpu  ${System.nanoTime() / 1_000_000}0 0 500 ${System.nanoTime() / 400_000}0 0 0 0 0 0 0" +
                "\n@@mem\nMemTotal: 255488 kB\nMemFree: 98304 kB\nBuffers: 8192 kB\nCached: 40960 kB" +
                (if (tomato64) "\n@@emunvram\n1" else "\n@@nvramsize\nsize: 24577 bytes (106495 left)\n@@nvram\n24000") +
                "\n@@radiotemps\nw 2 ${64 + Random.nextInt(3)}\nw 1 ${70 + Random.nextInt(3)}"
            "rstats-speed.js" in c -> demoSpeedOut()
            "rstats-history.js" in c -> demoHistoryOut()
            "nvram get log_file)" in c -> demoLogOut()
            "echo @@v0; nvram get ddnsx0" in c -> "@@wanip\n${nvram["wan_ipaddr"]}\n" + (0..1).joinToString("\n") { i ->
                "@@v$i\n${nvram["ddnsx$i"].orEmpty()}\n@@r$i\n${nvram["ddnsx${i}_refresh"] ?: "28"}\n" +
                    "@@s$i\n${nvram["ddnsx${i}_save"] ?: "1"}\n@@ip$i\n${nvram["ddnsx${i}_ip"] ?: "wan"}\n" +
                    "@@ck$i\n${nvram["ddnsx${i}_cktime"] ?: "10"}\n@@o$i\n${nvram["ddnsx${i}_opendns"] ?: "0"}\n@@c$i\n" +
                    (if (i == 0) "${System.currentTimeMillis() / 1000 - 3 * 86400},203.0.113.45\n@@m$i\nUpdate successful.\n@@t$i\n" else "\n@@m$i\n\n@@t$i\n")
            }
            "_ssid)" in c -> wifiOut()
            "echo @@wan; nvram get wan_iface" in c -> ifaceOut()
            c.trim() == "cat /proc/net/dev" -> netDevOut()
            "ipt_account" in c -> iptOut()
            c.startsWith("for k in ") -> nvramGetOut(c)
            "-A ${RouterApi.BLOCK_CHAIN}" in c -> { macIn(c)?.let { blocked += it }; "ok" }
            RouterApi.BLOCK_CHAIN in c -> { macIn(c)?.let { blocked -= it }; "ok" }
            "nvram set " in c -> { nvramSet(c); "ok" }
            c.startsWith("ping") -> pingOut(c)
            c.startsWith("traceroute") -> traceOut(c)
            c.startsWith("nslookup") -> nslookupOut(c)
            "ether-wake" in c -> "done"
            "reboot" in c -> ""
            else -> "demo mode: commands are not run on a real router\n$ ${c.removeSuffix(" 2>&1")}"
        }
    }

    // ---------- simulation ----------

    private fun wave(seconds: Double, period: Double, phase: Double) =
        0.55 + 0.45 * sin(2 * PI * seconds / period + phase)

    private fun tick() {
        val now = System.nanoTime()
        val dt = (now - lastTick) / 1e9
        lastTick = now
        if (dt <= 0) return
        val t = (now - start) / 1e9
        var totalDown = 0.0
        var totalUp = 0.0
        devices.forEachIndexed { i, d ->
            if (d.mac in blocked) return@forEachIndexed
            val k = wave(t, 20.0 + i * 3, i.toDouble()) * (0.7 + Random.nextDouble() * 0.6)
            val down = d.avgMbit * 1e6 / 8 * k
            val up = down * (0.08 + 0.1 * Random.nextDouble())
            totalDown += down
            totalUp += up
            ipCounters[d.ip]?.let { it[0] += (down * dt).toLong(); it[1] += (up * dt).toLong() }
        }
        fun add(name: String, rx: Double, tx: Double) {
            ifCounters[name]?.let { it[0] += (rx * dt).toLong(); it[1] += (tx * dt).toLong() }
        }
        add("ppp0", totalDown, totalUp)
        add("vlan2", totalDown * 1.02, totalUp * 1.02)
        add("br0", totalUp, totalDown) // LAN direction is reversed
        add("eth1", totalUp * 0.2, totalDown * 0.15)
        add("eth2", totalUp * 0.5, totalDown * 0.55)
        add("lo", 200.0, 200.0)
    }

    // ---------- outputs ----------

    private fun statusOut(): String {
        val uptime = 1_209_600 + (System.nanoTime() - start) / 1_000_000_000 // 14 days
        return """
            @@name
            ${nvram["router_name"]}
            @@model
            ${nvram["t_model_name"]}
            @@fw
            ${nvram["os_version"]}
            @@uptime
            $uptime.42 2400000.00
            @@load
            0.18 0.12 0.09 1/142 4321
            @@cpu
            cpu  1000 0 500 8500 0 0 0 0 0 0
            cpu  1006 0 506 8588 0 0 0 0 0 0
            @@mem
            MemTotal:         255488 kB
            MemFree:           98304 kB
            Buffers:            6144 kB
            Cached:            41984 kB
            @@wanip
            ${nvram["wan_ipaddr"]}
            @@wanproto
            ${nvram["wan_proto"]}
            @@wangw
            ${nvram["wan_gateway"]}
            @@dns
            ${nvram["wan_get_dns"]}
            @@lanip
            ${nvram["lan_ipaddr"]}
            @@lans
            |br0|10.0.0.1|255.255.255.0|dhcp|10.0.0.100|10.0.0.199
            @@wanstate
            up
            @@cputemp
            ${demoCpuTemp()}
        """.trimIndent() + "\n" + radiosOut() +
            // a second WAN, only when the demo is switched to a multi-WAN router (mwan_num = 2)
            (if (nvram["mwan_num"] == "2") "\n@@wanx2\nproto=dhcp\nip=198.51.100.7\ngw=198.51.100.1\ndns=9.9.9.9\nstate=up" else "")
    }

    /** A CPU that slowly warms up and cools down, so the temperature graph has something to show. */
    private fun demoCpuTemp(): Int = 58 + (6 * kotlin.math.sin(System.currentTimeMillis() / 600_000.0)).toInt() + Random.nextInt(2)

    private fun radiosOut(): String {
        val sb = StringBuilder()
        for (u in 0..1) {
            val ifn = nvram["wl${u}_ifname"] ?: continue
            sb.append("@@radio$u\nifname=$ifn\nssid=${nvram["wl${u}_ssid"]}\nradio=${nvram["wl${u}_radio"]}\n")
            sb.append("nband=${nvram["wl${u}_nband"]}\nmode=ap\nnet=mixed\nsec=${nvram["wl${u}_security_mode"]}\ncrypto=aes\nclosed=0\n")
            sb.append("mac=00:90:4C:1$u:AB:CD\n")
            if (nvram["wl${u}_radio"] != "0") {
                sb.append("up=1\nchanspec=${if (u == 0) "6u (0x1904)" else "36/80 (0xe02a)"}\nrate=${if (u == 0) "300 Mbps" else "1300 Mbps"}\n")
                sb.append("tempsense=${if (u == 0) 64 else 70} (0x40)\nclients=${devices.count { it.wlIf == ifn && it.mac !in blocked }}\n")
            }
        }
        return sb.toString()
    }

    /** What `wl scanresults` would list around the demo router, for the WiFi tab. */
    private fun nearbyOut(): String {
        fun net(ssid: String, bssid: String, rssi: Int, chan: String, spec: String, prim: Int, sec: String) =
            "SSID: \"$ssid\"\nMode: Managed\tRSSI: $rssi dBm\tSNR: 0 dB\tnoise: -92 dBm\tFlags: RSSI on-channel\tChannel: $chan\n" +
                "BSSID: $bssid\tCapability: ESS ${if (sec == "open") "" else "WEP "}ShortSlot\n" +
                (when (sec) {
                    "wpa2" -> "RSN:\n\tAKM Suites(1): WPA-PSK\n"
                    "wpa3" -> "RSN:\n\tAKM Suites(2): WPA-PSK Unknown-RSN(#8)\n"
                    else -> ""
                }) +
                "Chanspec: $spec\nPrimary channel: $prim\n\n"
        val sb = StringBuilder()
        if (nvram["wl0_radio"] != "0") {
            sb.append("@@scan0\n")
            sb.append(net("Levi_Home", "02:1A:11:F0:00:01", -77, "6", "2.4GHz channel 6 20MHz (0x1006)", 6, "wpa2"))
            sb.append(net("HOT-Box-21", "02:1A:11:F0:00:02", -68, "1", "2.4GHz channel 1 20MHz (0x1001)", 1, "wpa2"))
            sb.append(net("Bezeq-Fiber", "02:1A:11:F0:00:03", -72, "11l", "2.4GHz channel 9 40MHz (0x1809)", 11, "wpa3"))
            sb.append(net("", "02:1A:11:F0:00:04", -79, "6", "2.4GHz channel 6 20MHz (0x1006)", 6, "wpa2"))
            sb.append(net("Galaxy A54", "02:1A:11:F0:00:05", -83, "9", "2.4GHz channel 9 20MHz (0x1009)", 9, "wpa2"))
            sb.append(net("Cafe Guest", "02:1A:11:F0:00:06", -86, "11", "2.4GHz channel 11 20MHz (0x100b)", 11, "open"))
        }
        if (nvram["wl1_radio"] != "0") {
            sb.append("@@scan1\n")
            sb.append(net("Partner-5G", "02:1A:11:F0:00:07", -74, "36/80", "5GHz channel 42 80MHz (0xe02a)", 36, "wpa2"))
            sb.append(net("Levi_Home_5G", "02:1A:11:F0:00:08", -81, "149/80", "5GHz channel 155 80MHz (0xe09b)", 149, "wpa2"))
            sb.append(net("HOT-Box-21-5G", "02:1A:11:F0:00:09", -84, "44/80", "5GHz channel 42 80MHz (0xe12a)", 44, "wpa3"))
        }
        return sb.toString()
    }

    private fun devicesOut(): String {
        val sb = StringBuilder()
        sb.append("@@arp\nIP address       HW type     Flags       HW address            Mask     Device\n")
        devices.forEach { d -> sb.append("${d.ip}  0x1  0x2  ${d.mac.lowercase()}  *  br0\n") }
        sb.append("@@leases\n")
        val exp = System.currentTimeMillis() / 1000 + 80_000
        devices.forEach { d -> sb.append("$exp ${d.mac.lowercase()} ${d.ip} ${d.name} *\n") }
        sb.append(if (tomato64) "@@bands\nphy0-ap0 2g\nphy1-ap0 5g\n@@wl\n" else "@@bands\neth1 2\neth2 1\n@@wl\n")
        devices.filter { it.wlIf != null && it.mac !in blocked }.forEach { d -> sb.append("${if (tomato64) t64If(d.wlIf) else d.wlIf} ${d.mac} ${d.rssi}\n") }
        sb.append("@@blocked\n")
        blocked.forEach { sb.append("MAC $it\n") }
        sb.append("@@lanip\n").append(nvram["lan_ipaddr"]).append('\n')
        sb.append("@@static\n").append(nvram["dhcpd_static"]).append('\n')
        return sb.toString()
    }

    private fun wifiOut(): String = if (tomato64) wifiOutT64() else wifiOutFt()

    /** Tomato64 keeps WiFi in wifi_phyNifaceM_*; values start from the FreshTomato demo ones. */
    private fun wifiOutT64(): String {
        val sb = StringBuilder()
        for (u in 0..1) {
            val t = "wifi_phy${u}iface0"
            val on = (nvram["${t}_enable"] ?: if (nvram["wl${u}_radio"] == "0") "0" else "1") == "1"
            sb.append("@@$t\nt64=1\nifname=phy$u-ap0\n")
            sb.append("ssid=${nvram["${t}_essid"] ?: nvram["wl${u}_ssid"]}\nradio=${if (on) 1 else 0}\n")
            sb.append("nband=${if (u == 0) "2g" else "5g"}\nchannel=${if (u == 0) "auto" else "36"}\n")
            sb.append("security=${nvram["${t}_encryption"] ?: "sae-mixed"}\npsk=${nvram["${t}_key"] ?: nvram["wl${u}_wpa_psk"]}\n")
            sb.append("clients=${if (on) devices.count { t64If(it.wlIf) == "phy$u-ap0" && it.mac !in blocked } else 0}\n")
        }
        return sb.toString()
    }

    private fun wifiOutFt(): String {
        val sb = StringBuilder()
        for (u in 0..1) {
            val ifn = nvram["wl${u}_ifname"] ?: continue
            sb.append("@@wl$u\n")
            sb.append("ifname=$ifn\nssid=${nvram["wl${u}_ssid"]}\nradio=${nvram["wl${u}_radio"]}\n")
            sb.append("nband=${nvram["wl${u}_nband"]}\nchannel=${nvram["wl${u}_channel"]}\n")
            sb.append("security=${nvram["wl${u}_security_mode"]}\npsk=${nvram["wl${u}_wpa_psk"]}\n")
            val on = nvram["wl${u}_radio"] != "0"
            sb.append("clients=${if (on) devices.count { it.wlIf == ifn && it.mac !in blocked } else 0}\n")
        }
        return sb.toString()
    }

    private fun ifaceOut() = "@@wan\nppp0\nvlan2\n@@lan\nbr0\n@@wl\n" + if (tomato64) "phy0-ap0 2g\nphy1-ap0 5g\n" else "eth1 2\neth2 1\n"

    private fun netDevOut(): String {
        val sb = StringBuilder("Inter-|   Receive                                                |  Transmit\n")
        sb.append(" face |bytes    packets errs drop fifo frame compressed multicast|bytes    packets errs drop fifo colls carrier compressed\n")
        ifCounters.forEach { (n, c) ->
            sb.append("%6s: %d %d 0 0 0 0 0 0 %d %d 0 0 0 0 0 0\n".format(n, c[0], c[0] / 1400, c[1], c[1] / 1400))
        }
        return sb.toString()
    }

    private fun iptOut(): String {
        if (nvram["cstats_enable"] != "1") return "@@disabled"
        val sb = StringBuilder()
        ipCounters.forEach { (ip, c) ->
            // bytes_src = sent by the device (upload), bytes_dst = received by it (download)
            sb.append("ip = $ip bytes_src = ${c[1]} 0 0 0 0 packets_src = ${c[1] / 1400} 0 0 0 0 ")
            sb.append("bytes_dst = ${c[0]} 0 0 0 0 packets_dst = ${c[0] / 1400} 0 0 0 0 time = 0\n")
        }
        return sb.toString()
    }

    private fun nvramGetOut(c: String): String {
        val keys = c.removePrefix("for k in ").substringBefore("; do").split(' ').filter { it.isNotBlank() }
        val sb = StringBuilder()
        keys.forEach { k -> sb.append("@@$k\n").append(nvram[k].orEmpty()).append('\n') }
        if ("@@__exists" in c) {
            val wanted = Regex("\\^\\(([^)]*)\\)=").find(c)?.groupValues?.get(1).orEmpty().split('|')
            sb.append("@@__exists\n")
            wanted.filter { it in nvram }.forEach { sb.append(it).append('\n') }
        }
        return sb.toString()
    }

    private val setRe = Regex("nvram set ([a-z0-9_]+)=('(?:[^']|'\\\\'')*'|[^;\\s]*)")

    private fun nvramSet(c: String) {
        // skip the "set security if it was open" fallback inside a case statement
        val plain = c.replace(Regex("case .*?esac;"), "")
        setRe.findAll(plain).forEach { m ->
            var v = m.groupValues[2]
            if (v.startsWith("'") && v.endsWith("'") && v.length >= 2) v = v.substring(1, v.length - 1).replace("'\\''", "'")
            nvram[m.groupValues[1]] = v
        }
    }

    private fun macIn(c: String) = Regex("--mac-source ([0-9A-F:]{17})").find(c)?.groupValues?.get(1)

    private fun hostOf(c: String) = c.split(' ').lastOrNull { it.isNotBlank() && it != "2>&1" } ?: "8.8.8.8"

    private fun pingOut(c: String): String {
        val host = hostOf(c)
        val count = Regex("-c (\\d+)").find(c)?.groupValues?.get(1)?.toIntOrNull() ?: 4
        val ip = if (host.any { it.isLetter() }) "142.250.75.14" else host
        val times = List(count) { 8.0 + Random.nextDouble() * 6 }
        val sb = StringBuilder("PING $host ($ip): 56 data bytes\n")
        times.forEachIndexed { i, t -> sb.append("64 bytes from $ip: seq=$i ttl=116 time=%.3f ms\n".format(t)) }
        sb.append("\n--- $host ping statistics ---\n")
        sb.append("$count packets transmitted, $count packets received, 0% packet loss\n")
        sb.append("round-trip min/avg/max = %.3f/%.3f/%.3f ms\n".format(times.min(), times.average(), times.max()))
        return sb.toString()
    }

    private fun traceOut(c: String): String {
        val host = hostOf(c)
        return """
            traceroute to $host (142.250.75.14), 20 hops max, 38 byte packets
             1  203.0.113.1  2.114 ms
             2  198.51.100.9  4.870 ms
             3  198.51.100.33  6.402 ms
             4  192.0.2.17  8.951 ms
             5  142.250.75.14  ${"%.3f".format(max(9.0, 9 + Random.nextDouble() * 3))} ms
        """.trimIndent()
    }

    private fun nslookupOut(c: String): String {
        val host = hostOf(c)
        return "Server:    127.0.0.1\nAddress 1: 127.0.0.1 localhost\n\nName:      $host\nAddress 1: 142.250.75.14\nAddress 2: 2a00:1450:4001:80b::200e\n"
    }

    // ---------- history (rstats) and system log ----------

    /** Evening-heavy daily curve, in Mbit/s, for minute [m] of the day. */
    private fun dayCurve(m: Int): Double {
        val h = m / 60.0
        return 4 + 26 * max(0.0, sin(PI * (h - 7) / 17)).let { it * it } + Random(m).nextDouble() * 3
    }

    private fun demoSpeedOut(): String {
        val now = java.time.LocalTime.now()
        val nowMin = now.hour * 60 + now.minute
        fun series(scale: Double) = (0 until 1440).joinToString(",") { i ->
            val m = ((nowMin - 1439 + i) % 1440 + 1440) % 1440
            (dayCurve(m) * scale * 1e6 / 8 * 60).toLong().toString()
        }
        return "@@wan\nppp0\nvlan2\n@@data\nspeed_history = {\n'ppp0': { up: 1,\n rx: [${series(1.0)}],\n rx_avg: 0,\n tx: [${series(0.12)}],\n tx_avg: 0},\n_next: 30};\n"
    }

    private fun demoHistoryOut(): String {
        fun x(d: java.time.LocalDate, monthly: Boolean) =
            ((d.year - 1900).toLong() shl 16) or ((d.monthValue - 1).toLong() shl 8) or (if (monthly) 0L else d.dayOfMonth.toLong())
        val today = java.time.LocalDate.now()
        val daily = (61 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            val r = Random(d.toEpochDay())
            val weekend = d.dayOfWeek.value >= 5
            val rxGb = (if (weekend) 38.0 else 24.0) * (0.7 + r.nextDouble() * 0.6) * (if (back == 0) 0.55 else 1.0)
            "[0x%x,0x%x,0x%x]".format(x(d, false), (rxGb * 1024 * 1024).toLong(), (rxGb * 0.11 * 1024 * 1024).toLong())
        }
        val monthly = (11 downTo 0).map { back ->
            val d = today.withDayOfMonth(1).minusMonths(back.toLong())
            val r = Random(d.toEpochDay())
            val rxGb = if (back == 0) 28.0 * today.dayOfMonth else 820.0 * (0.8 + r.nextDouble() * 0.4)
            "[0x%x,0x%x,0x%x]".format(x(d, true), (rxGb * 1024 * 1024).toLong(), (rxGb * 0.1 * 1024 * 1024).toLong())
        }
        return "@@wan\nppp0\nvlan2\n@@data\ndaily_history = [\n${daily.joinToString(",")}];\n\nmonthly_history = [\n${monthly.joinToString(",")}];\n"
    }

    private fun demoLogOut(): String {
        val fmt = java.time.format.DateTimeFormatter.ofPattern("MMM d HH:mm:ss", java.util.Locale.US)
        var t = java.time.LocalDateTime.now().minusMinutes(95)
        val r = Random(7)
        val lines = buildList {
            repeat(60) {
                t = t.plusSeconds(20L + r.nextLong(160))
                val d = devices[r.nextInt(devices.size)]
                val stamp = t.format(fmt).let { if (t.dayOfMonth < 10) it.replaceFirst(" ", "  ") else it }
                add(
                    when (r.nextInt(10)) {
                        0 -> "$stamp router daemon.info httpd[1${r.nextInt(900) + 100}]: login 'admin' successful (GUI) from 10.0.0.12:80"
                        1 -> "$stamp router daemon.warn dnsmasq-dhcp[1123]: not giving name ${d.name} to the DHCP lease of ${d.ip} because the name exists in /etc/hosts.dnsmasq"
                        2 -> "$stamp router kern.notice kernel: ACCEPT IN=ppp0 OUT=br0 SRC=198.51.100.${r.nextInt(250)} DST=${d.ip} PROTO=TCP DPT=443"
                        3 -> "$stamp router daemon.err ntpc[877]: Unable to resolve pool.ntp.org"
                        4 -> "$stamp router daemon.info dnsmasq-dhcp[1123]: DHCPREQUEST(br0) ${d.ip} ${d.mac.lowercase()}"
                        5 -> "$stamp router daemon.info dnsmasq-dhcp[1123]: DHCPACK(br0) ${d.ip} ${d.mac.lowercase()} ${d.name}"
                        6 -> "$stamp router user.notice root: WAN up, connection uptime reset"
                        else -> "$stamp router daemon.info dnsmasq-dhcp[1123]: RTR-ADVERT(br0) 2001:db8:4:3300::"
                    }
                )
            }
        }
        return "@@log\n" + lines.joinToString("\n")
    }
}
