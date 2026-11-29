package com.troks.tomatorouters.data

/*
 * Static DHCP / IP reservations (basic-static.asp), stored in nvram "dhcpd_static":
 *   MAC<IP<HOSTNAME<BIND_ARP>MAC<IP<HOSTNAME<BIND_ARP>...
 * MAC may hold several addresses separated by ",". Older builds have no BIND_ARP field;
 * any extra fields we don't know are kept as-is when saving.
 */

data class StaticLease(
    val macs: List<String>,
    val ip: String,
    val hostname: String,
    val bindArp: Boolean,
    val extra: List<String> = emptyList(),
) {
    val mac get() = macs.firstOrNull().orEmpty()
}

private val HOSTNAME_RE = Regex("^[A-Za-z0-9._-]*$")

fun isValidHostname(s: String) = HOSTNAME_RE.matches(s) && s.length <= 63

suspend fun RouterApi.staticLeases(): List<StaticLease> {
    val v = nvramGet(listOf("dhcpd_static", "lan_ipaddr")).first
    val raw = v["dhcpd_static"].orEmpty()
    // some builds store only the last octet; expand it with the LAN prefix
    val lanPrefix = v["lan_ipaddr"].orEmpty().substringBeforeLast('.', "192.168.1")
    return raw.split('>').mapNotNull { e ->
        val f = e.split('<')
        if (f.size < 3) return@mapNotNull null
        // an empty MAC field means "(unset)": keep the entry, or saving the list would delete it
        val macs = f[0].split(',').mapNotNull { RouterApi.normMac(it) }.ifEmpty { if (f[0].isBlank()) listOf(NO_MAC) else emptyList() }
        if (macs.isEmpty()) return@mapNotNull null
        StaticLease(
            macs = macs,
            ip = if (f[1].isNotEmpty() && f[1].all(Char::isDigit)) "$lanPrefix.${f[1]}" else f[1],
            hostname = f[2],
            bindArp = f.getOrNull(3) == "1",
            extra = if (f.size > 4) f.drop(4) else emptyList(),
        )
    }
}

suspend fun RouterApi.saveStaticLeases(list: List<StaticLease>) {
    list.forEach { l ->
        if (l.macs.isEmpty() || l.macs.any { RouterApi.normMac(it) == null }) throw RouterException(Err.BAD_MAC)
        if (!isIp(l.ip)) throw RouterException(Err.BAD_HOST)
        if (!isValidHostname(l.hostname)) throw RouterException(Err.BAD_VALUE)
    }
    val value = list.joinToString("") { l ->
        (listOf(l.macs.joinToString(","), l.ip.trim(), l.hostname.trim(), if (l.bindArp) "1" else "0") + l.extra)
            .joinToString("<") + ">"
    }
    // dhcpd = dnsmasq; arpbind applies the "bind to MAC" option
    nvramSet(mapOf("dhcpd_static" to value), listOf("dnsmasq", "arpbind"))
}

/** The reservation of [mac] for [ip]. The address decides when several share a MAC (above all [NO_MAC]). */
fun List<StaticLease>.indexOfLease(mac: String, ip: String?): Int {
    val exact = indexOfFirst { mac in it.macs && it.ip == ip }
    return if (exact >= 0 || mac == NO_MAC) exact else indexOfFirst { mac in it.macs }
}

/**
 * Adds or updates the reservation for one device and applies it. [oldIp] is the address it has now
 * (null = none yet).
 */
suspend fun RouterApi.reserveIp(mac: String, oldIp: String?, ip: String, hostname: String, bindArp: Boolean) {
    val m = RouterApi.normMac(mac) ?: throw RouterException(Err.BAD_MAC)
    val list = staticLeases().toMutableList()
    val i = list.indexOfLease(m, oldIp)
    // without a MAC there is nothing else to find it by (it was changed meanwhile)
    if (i < 0 && m == NO_MAC) throw RouterException(Err.BAD_MAC)
    if (list.withIndex().any { (n, l) -> n != i && l.ip == ip }) throw RouterException(Err.IP_IN_USE)
    if (i >= 0) list[i] = list[i].copy(ip = ip, hostname = hostname, bindArp = bindArp)
    else list.add(StaticLease(listOf(m), ip, hostname, bindArp))
    saveStaticLeases(list)
}

/** Removes the reservation of one device for [ip] and applies it. */
suspend fun RouterApi.removeReservation(mac: String, ip: String?) {
    val m = RouterApi.normMac(mac) ?: throw RouterException(Err.BAD_MAC)
    val list = staticLeases().toMutableList()
    val i = list.indexOfLease(m, ip)
    if (i < 0) throw RouterException(Err.BAD_MAC)
    val rest = list[i].macs.filter { it != m }
    if (rest.isEmpty()) list.removeAt(i) else list[i] = list[i].copy(macs = rest)
    saveStaticLeases(list)
}
