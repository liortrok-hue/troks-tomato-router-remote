package com.troks.tomatorouters.data

/**
 * The router's own update check, the one behind "New version of FreshTomato / Tomato64 X is now
 * available" on its Status > Overview. Both firmwares share it: with tomatoanon_notify=1 the router
 * runs `tomatoanon checkver` once a day and writes "have_update=2026.6" (or "have_update=no") to
 * /tmp/anon.version. FreshTomato compares with the FreshTomato project's version, Tomato64 with the
 * latest Tomato64 release on GitHub (tomato64/package/others/others/tomatoanon).
 */
class FirmwareCheck(
    /** The router has the update check (tomatoanon; older firmwares may not). */
    val supported: Boolean,
    /** The router's daily update check is on (Administration > TomatoAnon). */
    val notify: Boolean,
    /** The installed version, e.g. "2026.5". */
    val current: String,
    /** The newer version the router found, or null when there is none (or it hasn't checked yet). */
    val latest: String?,
    /** Tomato64 rather than FreshTomato. */
    val tomato64: Boolean = false,
) {
    /** "FreshTomato" or "Tomato64", for "<name> 2026.6 is available". */
    val firmwareName get() = firmwareName(tomato64)
    /** Where the router's own notice sends people to download a new version. */
    val downloadUrl get() = firmwareSite(tomato64)
}

fun firmwareName(tomato64: Boolean) = if (tomato64) "Tomato64" else "FreshTomato"

/** The link in the router's own "Click here to download" (tomato.js anon_update()). */
fun firmwareSite(tomato64: Boolean) = if (tomato64) "https://tomato64.org/" else "https://freshtomato.org/"

/**
 * Prints 1 on Tomato64: its web pages carry "Tomato64" as the title (FreshTomato's say "FreshTomato");
 * Tomato64 also runs on x86_64 / arm64, which FreshTomato never does.
 */
internal const val IS_TOMATO64_SH =
    "{ grep -qs '>Tomato64<' /www/admin-upgrade.asp || case \"\$(uname -m)\" in x86_64|aarch64) true ;; *) false ;; esac; } && echo 1"

/** "have_update=2026.6" → "2026.6"; "have_update=no", nothing or anything else → null. */
internal fun parseHaveUpdate(text: String?): String? {
    val v = Regex("""have_update=(\S+)""").find(text.orEmpty())?.groupValues?.get(1) ?: return null
    return v.takeIf { it != "no" && it.any(Char::isDigit) }
}

/**
 * Reads the router's last update check. With [now] the router checks again first (it asks the
 * project over the internet, so this takes a few seconds).
 */
suspend fun RouterApi.firmwareCheck(now: Boolean = false): FirmwareCheck {
    val s = RouterApi.sections(
        client.read(
            "echo @@tool; [ -x /usr/sbin/tomatoanon ] && echo 1\n" +
                "echo @@t64; $IS_TOMATO64_SH\n" +
                "echo @@notify; nvram get tomatoanon_notify\n" +
                "echo @@cur; nvram get os_version | cut -d' ' -f1\n" +
                (if (now) "[ \"\$(nvram get tomatoanon_notify)\" = 1 ] && /usr/sbin/tomatoanon checkver >/dev/null 2>&1\n" else "") +
                "echo @@ver; cat /tmp/anon.version 2>/dev/null",
        ),
    )
    val supported = s["tool"]?.trim() == "1"
    return FirmwareCheck(
        supported = supported,
        notify = s["notify"]?.trim() == "1",
        current = s["cur"]?.trim().orEmpty(),
        latest = if (supported) parseHaveUpdate(s["ver"]) else null,
        tomato64 = s["t64"]?.trim() == "1",
    )
}

/** Turns the router's daily update check on (as on Administration > TomatoAnon) and checks right away. */
suspend fun RouterApi.enableFirmwareCheck(): FirmwareCheck {
    client.shell("nvram set tomatoanon_notify=1; nvram commit >/dev/null 2>&1")
    return firmwareCheck(now = true)
}
