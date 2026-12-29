package com.troks.tomatorouters.data

/**
 * FreshTomato's own update check, the one behind "New version of FreshTomato X is now available" on
 * the router's Status > Overview. With tomatoanon_notify=1 the router runs `tomatoanon checkver` once a
 * day: it compares its version with the newest one on the FreshTomato project and writes
 * "have_update=2026.6" (or "have_update=no") to /tmp/anon.version.
 */
class FirmwareCheck(
    /** The router has FreshTomato's update check (not Tomato64 or an older firmware). */
    val supported: Boolean,
    /** The router's daily update check is on (Administration > TomatoAnon). */
    val notify: Boolean,
    /** The installed version, e.g. "2026.5". */
    val current: String,
    /** The newer version the router found, or null when there is none (or it hasn't checked yet). */
    val latest: String?,
)

/** Where the router's own notice sends people to download a new version. */
const val FRESHTOMATO_DOWNLOAD_URL = "https://freshtomato.org/"

/** "have_update=2026.6" → "2026.6"; "have_update=no", nothing or anything else → null. */
internal fun parseHaveUpdate(text: String?): String? {
    val v = Regex("""have_update=(\S+)""").find(text.orEmpty())?.groupValues?.get(1) ?: return null
    return v.takeIf { it != "no" && it.any(Char::isDigit) }
}

/**
 * Reads the router's last update check. With [now] the router checks again first (it asks the
 * FreshTomato project over the internet, so this takes a few seconds).
 */
suspend fun RouterApi.firmwareCheck(now: Boolean = false): FirmwareCheck {
    val s = RouterApi.sections(
        client.read(
            // Tomato64 runs on x86_64 / arm64 and has no FreshTomato version to compare with
            "echo @@tool; case \"\$(uname -m)\" in x86_64|aarch64) ;; *) [ -x /usr/sbin/tomatoanon ] && echo 1 ;; esac\n" +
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
    )
}

/** Turns the router's daily update check on (as on Administration > TomatoAnon) and checks right away. */
suspend fun RouterApi.enableFirmwareCheck(): FirmwareCheck {
    client.shell("nvram set tomatoanon_notify=1; nvram commit >/dev/null 2>&1")
    return firmwareCheck(now = true)
}
