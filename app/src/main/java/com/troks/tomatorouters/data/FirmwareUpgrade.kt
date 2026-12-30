package com.troks.tomatorouters.data

import java.io.InputStream

/**
 * What Administration > Upgrade shows before an upgrade (admin-upgrade.asp): the installed version,
 * the file it came from, the free RAM the image is buffered in, and what blocks an upgrade.
 */
class FirmwareInfo(
    /** Full version line, e.g. "2026.5 K26ARM USB AIO-64K". */
    val version: String,
    val model: String,
    /** Name of the image the router was flashed with (/rom/filename), or "". */
    val currentFile: String,
    /** Bytes of RAM free for buffering the image, or null when unknown. */
    val freeRam: Long?,
    /** JFFS is mounted and not unmounted for upgrades: the router page refuses to upgrade. */
    val jffsBlocks: Boolean,
    /** Administration > Admin Access > "Allow remote upgrade" is off. */
    val remoteUpgradeOff: Boolean,
    /** Tomato64 (x86_64 / arm64): upgraded another way, not with a .trx/.bin through upgrade.cgi. */
    val tomato64: Boolean,
)

suspend fun RouterApi.firmwareInfo(): FirmwareInfo {
    val s = RouterApi.sections(
        client.read(
            "echo @@ver; nvram get os_version\n" +
                "echo @@model; nvram get t_model_name\n" +
                // the same command the router page runs to show "Current File"
                "echo @@rom; ls -1 /rom/filename 2>/dev/null | head -n1\n" +
                "echo @@ram; awk '/^(MemFree|Buffers|Cached):/{s+=\$2} END{print s*1024}' /proc/meminfo\n" +
                "echo @@jffs; echo \"\$(nvram get jffs2_on)/\$(nvram get jffs2_auto_unmount)\"\n" +
                "echo @@remote; nvram get remote_upgrade\n" +
                "echo @@arch; uname -m",
        ),
    )
    val jffs = s["jffs"]?.trim().orEmpty().split('/')
    val arch = s["arch"]?.trim().orEmpty()
    return FirmwareInfo(
        version = s["ver"]?.trim().orEmpty(),
        model = s["model"]?.trim().orEmpty(),
        currentFile = s["rom"]?.trim()?.substringAfterLast('/').orEmpty(),
        freeRam = s["ram"]?.trim()?.toDoubleOrNull()?.toLong()?.takeIf { it > 0 },
        // admin-upgrade.asp: jffs2_on != 0 && jffs2_auto_unmount == 0
        jffsBlocks = jffs.getOrNull(0).let { it != null && it != "" && it != "0" } && jffs.getOrNull(1).let { it == null || it == "" || it == "0" },
        remoteUpgradeOff = s["remote"]?.trim() != "1",
        tomato64 = arch == "x86_64" || arch == "aarch64",
    )
}

/** Same file check as the router page (it accepts .bin / .trx / .chk) plus upgrade.c's size limits. */
enum class FirmwareFileProblem { EXTENSION, TOO_SMALL, TOO_LARGE, NO_RAM }

fun firmwareFileProblem(name: String, size: Long, freeRam: Long?): FirmwareFileProblem? = when {
    !Regex("""\.(bin|trx|chk)$""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> FirmwareFileProblem.EXTENSION
    size in 0 until 1024 * 1024 -> FirmwareFileProblem.TOO_SMALL
    size > 64L * 1024 * 1024 -> FirmwareFileProblem.TOO_LARGE
    freeRam != null && size > 0 && size + 1024 * 1024 > freeRam -> FirmwareFileProblem.NO_RAM
    else -> null
}

sealed interface UpgradeResult {
    /** The router accepted the image and is writing it; it restarts by itself. */
    data object Started : UpgradeResult
    /** The router refused the image (its message, e.g. "Invalid file: too small"); nothing was written. */
    class Refused(val message: String) : UpgradeResult
    /** The whole file was sent but no answer came back: the router may be writing it. */
    data object NoAnswer : UpgradeResult
}

/**
 * Sends the image to upgrade.cgi, exactly as Administration > Upgrade does: the router stores it,
 * checks it (current FreshTomato refuses a wrong or broken image before touching the flash), answers
 * with its reboot page, then writes the flash and restarts.
 */
suspend fun RouterApi.upgradeFirmware(
    fileName: String,
    size: Long,
    open: () -> InputStream,
    onProgress: (sent: Long) -> Unit,
): UpgradeResult = client.uploadFirmware(fileName, size, open, onProgress)

/** Reads upgrade.cgi's answer: error.asp carries `resmsg = '...'`, reboot.asp means it's flashing. */
internal fun parseUpgradeAnswer(page: String): UpgradeResult {
    Regex("""resmsg\s*=\s*'((?:\\.|[^'\\])*)'""").find(page)?.let {
        return UpgradeResult.Refused(RouterClient.unescapeJs(it.groupValues[1]).trim().ifEmpty { "?" })
    }
    if (page.contains("resreset") || page.contains("rboot") || page.contains("wait_time")) return UpgradeResult.Started
    return UpgradeResult.Refused(page.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim().take(200).ifEmpty { "?" })
}

/**
 * The address the image is posted to. NEVER erases NVRAM: upgrade.c reads `_reset` from this address
 * only (the multipart body is read raw, not as form fields) and erases the router's settings when it
 * is "1". The app always sends "0", and refuses to send anything else; erasing stays on the router's
 * own Administration > Upgrade page. The token goes in the address as the router page's
 * form.addIdAction() does.
 */
internal fun firmwareUploadUrl(baseUrl: String, httpId: String): String {
    require(httpId.all { it.isLetterOrDigit() }) { "bad token" }
    val url = "$baseUrl/upgrade.cgi?_reset=0&_http_id=$httpId"
    check(NVRAM_KEPT.matches(url.substringAfter('?'))) { "an upgrade must keep NVRAM" }
    return url
}

private val NVRAM_KEPT = Regex("""_reset=0&_http_id=[A-Za-z0-9]*""")
