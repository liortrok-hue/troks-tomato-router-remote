package com.troks.tomatorouters.data

import java.io.InputStream

/**
 * What Administration > Upgrade shows before an upgrade (admin-upgrade.asp): the installed version,
 * the file it came from, free memory / space, and what blocks an upgrade. The page differs between
 * FreshTomato and Tomato64, and so does what it accepts; [tomato64] says which rules apply.
 */
class FirmwareInfo(
    /** Full version line, e.g. "2026.5 K26ARM USB AIO-64K" or "2026.5 x86_64 AIO". */
    val version: String,
    /** t_model_name, e.g. "Asus RT-AC68U" or (Tomato64) "x86_64", "GL.iNet GL-MT6000". */
    val model: String,
    /** Name of the image the router was flashed with (/rom/filename), or "". */
    val currentFile: String,
    /** Bytes of RAM free (FreshTomato buffers the whole image in RAM), or null when unknown. */
    val freeRam: Long?,
    /** Tomato64: bytes free on the root file system, where an update archive is unpacked. */
    val freeDisk: Long?,
    /** Tomato64 x86_64: "uefi" or "bios" (t_boot_type), or "". */
    val bootType: String,
    /** JFFS is mounted and not unmounted for upgrades: the router page refuses to upgrade. */
    val jffsBlocks: Boolean,
    /** Administration > Admin Access > "Allow remote upgrade" is off. */
    val remoteUpgradeOff: Boolean,
    val tomato64: Boolean,
)

suspend fun RouterApi.firmwareInfo(): FirmwareInfo {
    val s = RouterApi.sections(
        client.read(
            "echo @@ver; nvram get os_version\n" +
                "echo @@model; nvram get t_model_name\n" +
                // the same command both router pages run to show "Current File"
                "echo @@rom; ls -1 /rom/filename 2>/dev/null | head -n1\n" +
                "echo @@ram; awk '/^(MemFree|Buffers|Cached):/{s+=\$2} END{print s*1024}' /proc/meminfo\n" +
                "echo @@disk; df -k / 2>/dev/null | awk 'NR==2{print \$4*1024}'\n" +
                "echo @@boot; nvram get t_boot_type\n" +
                "echo @@jffs; echo \"\$(nvram get jffs2_on)/\$(nvram get jffs2_auto_unmount)\"\n" +
                "echo @@remote; nvram get remote_upgrade\n" +
                "echo @@t64; $IS_TOMATO64_SH",
        ),
    )
    val jffs = s["jffs"]?.trim().orEmpty().split('/')
    fun bytes(k: String) = s[k]?.trim()?.toDoubleOrNull()?.toLong()?.takeIf { it > 0 }
    return FirmwareInfo(
        version = s["ver"]?.trim().orEmpty(),
        model = s["model"]?.trim().orEmpty(),
        currentFile = s["rom"]?.trim()?.substringAfterLast('/').orEmpty(),
        freeRam = bytes("ram"),
        freeDisk = bytes("disk"),
        bootType = s["boot"]?.trim().orEmpty().lowercase(),
        // admin-upgrade.asp (both): jffs2_on != 0 && jffs2_auto_unmount == 0
        jffsBlocks = jffs.getOrNull(0).let { it != null && it != "" && it != "0" } && jffs.getOrNull(1).let { it == null || it == "" || it == "0" },
        remoteUpgradeOff = s["remote"]?.trim() != "1",
        tomato64 = s["t64"]?.trim() == "1",
    )
}

/** Why a chosen file can't be sent: the same refusals as the router's own page and upgrade.c. */
sealed interface FirmwareFileProblem {
    /** Wrong kind of file; [expected] like ".bin / .trx / .chk", ".tzst", "-sysupgrade.bin". */
    class Extension(val expected: String) : FirmwareFileProblem
    data object TooSmall : FirmwareFileProblem
    class TooLarge(val maxBytes: Long) : FirmwareFileProblem
    /** FreshTomato keeps the whole image in RAM until it's checked. */
    data object NoRam : FirmwareFileProblem
    /** Tomato64 unpacks the archive on its disk. */
    data object NoDisk : FirmwareFileProblem
    /** Tomato64: the name is that of another device's image ("UPGRADE BLOCKED"). */
    class WrongDevice(val device: String) : FirmwareFileProblem
    /** Tomato64 x86_64: a BIOS image on a UEFI router, or the other way round. */
    class WrongBoot(val router: String, val file: String) : FirmwareFileProblem
}

/** Tomato64 warns (but lets you go on) when it can't tell the file is for this router. */
sealed interface FirmwareFileWarning {
    data object UnknownModel : FirmwareFileWarning
    /** The name doesn't contain what this router's images are called, e.g. "gl-mt6000". */
    class NameMismatch(val expected: String) : FirmwareFileWarning
}

class FirmwareFileCheck(val problem: FirmwareFileProblem?, val warnings: List<FirmwareFileWarning>, val matchesModel: Boolean)

private const val MB = 1024L * 1024

fun checkFirmwareFile(name: String, size: Long, info: FirmwareInfo): FirmwareFileCheck =
    if (info.tomato64) checkTomato64File(name, size, info) else checkFreshTomatoFile(name, size, info)

/** FreshTomato admin-upgrade.asp (.bin / .trx / .chk) and upgrade.c (1–64 MB, staged in RAM). */
private fun checkFreshTomatoFile(name: String, size: Long, info: FirmwareInfo): FirmwareFileCheck {
    val p = when {
        !Regex("""\.(bin|trx|chk)$""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> FirmwareFileProblem.Extension(".bin / .trx / .chk")
        size in 0 until MB -> FirmwareFileProblem.TooSmall
        size > 64 * MB -> FirmwareFileProblem.TooLarge(64 * MB)
        info.freeRam != null && size > 0 && size + MB > info.freeRam -> FirmwareFileProblem.NoRam
        else -> null
    }
    return FirmwareFileCheck(p, emptyList(), matchesModel = false)
}

/** One Tomato64 device, as in admin-upgrade.asp's `devices` table. */
private class T64Device(val regex: Regex, val name: String, val message: String)

/** BCM53XX models (t_model_name → update file slug), admin-upgrade.asp `bcm53xxDevices`; they take a bare .trx. */
private val BCM53XX = linkedMapOf(
    "Asus RT-AC56U (BCM4708)" to "asus-rt-ac56u",
    "Asus RT-AC68U (BCM4708)" to "asus-rt-ac68u",
    "Buffalo WZR-1750DHP (BCM4708)" to "buffalo-wzr-1750dhp",
    "Linksys EA6300 V1" to "linksys-ea6300-v1",
    "Linksys EA6500 V2" to "linksys-ea6500-v2",
    "Linksys EA6900" to "linksys-ea6900",
    "Netgear R6250 V1 (BCM4708)" to "netgear-r6250",
    "Netgear R6300 V2 (BCM4708)" to "netgear-r6300-v2",
    "Netgear R6400" to "netgear-r6400",
    "Netgear R6400v2" to "netgear-r6400-v2",
    "Asus RT-N18U (BCM47081)" to "asus-rt-n18u",
    "Buffalo WZR-600DHP2 (BCM47081)" to "buffalo-wzr-600dhp2",
    "Buffalo WZR-900DHP (BCM47081)" to "buffalo-wzr-900dhp",
    "ASUS RT-AC3200" to "asus-rt-ac3200",
    "Asus RT-AC87U" to "asus-rt-ac87u",
    "Buffalo WXR-1900DHP" to "buffalo-wxr-1900dhp",
    "Linksys EA9200" to "linksys-ea9200",
    "Netgear R6900" to "netgear-r6900",
    "Netgear R7000" to "netgear-r7000",
    "Netgear R7900" to "netgear-r7900",
    "Netgear R8000" to "netgear-r8000",
    "TP-LINK Archer C9 V1" to "tplink-archer-c9-v1",
    "ASUS RT-AC3100" to "asus-rt-ac3100",
    "ASUS RT-AC5300" to "asus-rt-ac5300",
    "ASUS RT-AC88U" to "asus-rt-ac88u",
    "D-Link DIR-885L" to "dlink-dir-885l",
    "D-Link DIR-890L" to "dlink-dir-890l",
    "Linksys EA9500" to "linksys-panamera",
    "Netgear R8500" to "netgear-r8500",
    "Phicomm K3" to "phicomm-k3",
    "D-Link DWL-8610AP" to "dlink-dwl-8610ap",
)

private fun ri(p: String) = Regex(p, RegexOption.IGNORE_CASE)

private val T64_DEVICES: Map<String, T64Device> = linkedMapOf(
    "x86_64" to T64Device(ri("x86_64"), "x86_64", "x86_64"),
    "ARM64 SystemReady" to T64Device(ri("armsr"), "armsr", "armsr"),
    "GL.iNet GL-MT6000" to T64Device(ri("gl-mt6000"), "GL-MT6000", "gl-mt6000"),
    "GL.iNet GL-MT3600BE" to T64Device(ri("gl-mt3600be"), "GL-MT3600BE", "gl-mt3600be"),
    "Tenda BE12 Pro" to T64Device(ri("tenda-be12-pro"), "BE12 Pro", "tenda-be12-pro"),
    "GL.iNet GL-BE14000" to T64Device(ri("be14000"), "GL-BE14000", "be14000"),
    "Banana Pi BPI-R3" to T64Device(ri("bpi-r3(?!-mini)"), "BPI-R3", "bpi-r3 (not bpi-r3-mini)"),
    "Banana Pi BPI-R3 Mini" to T64Device(ri("bpi-r3-mini"), "BPI-R3 Mini", "bpi-r3-mini"),
    "Raspberry Pi 4 Model B" to T64Device(ri("rpi4(?!\\d)"), "RPI4", "rpi4"),
    "FriendlyElec NanoPi R6S" to T64Device(ri("r6s(?!\\d)"), "R6S", "r6s"),
    "FriendlyElec NanoPi R5S" to T64Device(ri("r5s(?!\\d)"), "R5S", "r5s"),
    "FriendlyElec NanoPi R76S" to T64Device(ri("r76s(?!\\d)"), "R76S", "r76s"),
).apply {
    for ((model, slug) in BCM53XX) {
        val short = slug.replace(Regex("^[^-]+-"), "")
        // not followed by a hardware revision: netgear-r6400 must not match netgear-r6400-v2
        val notRev = "(?!-?v\\d)"
        var re = Regex.escape(slug) + notRev
        if (short.length >= 4) re += "|\\b" + Regex.escape(short) + "\\b" + notRev
        put(model, T64Device(ri(re), model, slug + if (short.length >= 4) " / $short" else ""))
    }
}

/**
 * Tomato64 admin-upgrade.asp: the file type for this model (fwExpectedExt), the "UPGRADE BLOCKED"
 * checks (another device's image, x86_64 BIOS/UEFI), the warnings, and upgrade.c's limits (1 MB – 1 GB,
 * enough free disk to unpack).
 */
private fun checkTomato64File(name: String, size: Long, info: FirmwareInfo): FirmwareFileCheck {
    val model = info.model
    val ext = when {
        model == "GL.iNet GL-MT3600BE" || model == "Tenda BE12 Pro" -> "-sysupgrade.bin"
        model in BCM53XX -> ".trx"
        else -> ".tzst"
    }
    val device = T64_DEVICES[model]
    val problem: FirmwareFileProblem? = when {
        !name.endsWith(ext, ignoreCase = true) -> FirmwareFileProblem.Extension(ext)
        device != null && T64_DEVICES.any { (k, d) -> k != model && d.regex.containsMatchIn(name) } ->
            FirmwareFileProblem.WrongDevice(T64_DEVICES.entries.first { (k, d) -> k != model && d.regex.containsMatchIn(name) }.value.name)
        model == "x86_64" && info.bootType == "uefi" && ri("bios").containsMatchIn(name) -> FirmwareFileProblem.WrongBoot("UEFI", "BIOS")
        model == "x86_64" && info.bootType == "bios" && ri("uefi").containsMatchIn(name) -> FirmwareFileProblem.WrongBoot("BIOS", "UEFI")
        size in 0 until MB -> FirmwareFileProblem.TooSmall
        size > 1024 * MB -> FirmwareFileProblem.TooLarge(1024 * MB)
        ext == ".tzst" && info.freeDisk != null && size > info.freeDisk -> FirmwareFileProblem.NoDisk
        else -> null
    }
    val matches = device != null && device.regex.containsMatchIn(name)
    val warnings = buildList {
        if (device == null) add(FirmwareFileWarning.UnknownModel)
        else if (!matches) add(FirmwareFileWarning.NameMismatch(device.message))
    }
    return FirmwareFileCheck(problem, warnings, matches)
}

sealed interface UpgradeResult {
    /**
     * The router answered with its reboot page: it is writing the image (or has) and restarts by
     * itself. [note] is a message it showed on that page (a warning, or on Tomato64 an error that
     * still ends in a restart), or null.
     */
    class Started(val note: String?) : UpgradeResult
    /** The router refused the image (its message, e.g. "Invalid file: too small"); nothing was written. */
    class Refused(val message: String) : UpgradeResult
    /** The whole file was sent but no answer came back: the router may be writing it. */
    data object NoAnswer : UpgradeResult
}

/**
 * Sends the image to upgrade.cgi, exactly as Administration > Upgrade does. FreshTomato stores and
 * checks it first (a wrong or broken image is refused before the flash is touched); Tomato64 writes
 * it while it arrives. Both answer with their reboot page and restart.
 */
suspend fun RouterApi.upgradeFirmware(
    fileName: String,
    size: Long,
    open: () -> InputStream,
    onProgress: (sent: Long) -> Unit,
): UpgradeResult = client.uploadFirmware(fileName, size, open, onProgress)

/**
 * Reads upgrade.cgi's answer. Both firmwares' reboot.asp (it has `resreset` and `wait_time`) and
 * error.asp print the router's message as `resmsg='...'`; reboot.asp also declares an empty
 * `resmsg = ''` before it, so the printed one is the last.
 */
internal fun parseUpgradeAnswer(page: String): UpgradeResult {
    val msg = Regex("""resmsg\s*=\s*'((?:\\.|[^'\\])*)'""").findAll(page).lastOrNull()
        ?.let { RouterClient.unescapeJs(it.groupValues[1]).trim() }?.takeIf { it.isNotEmpty() }
    if (page.contains("resreset") || page.contains("wait_time")) return UpgradeResult.Started(msg)
    if (msg != null) return UpgradeResult.Refused(msg)
    return UpgradeResult.Refused(page.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim().take(200).ifEmpty { "?" })
}

/**
 * The address the image is posted to. NEVER erases NVRAM: upgrade.c (FreshTomato and Tomato64) reads
 * `_reset` from this address only (the multipart body is read raw, not as form fields) and erases the
 * router's settings when it is "1". The app always sends "0", and refuses to send anything else;
 * erasing stays on the router's own Administration > Upgrade page. Tomato64 x86_64's `_fastreboot`
 * is left out (a normal restart). The token goes in the address as form.addIdAction() does.
 */
internal fun firmwareUploadUrl(baseUrl: String, httpId: String): String {
    require(httpId.all { it.isLetterOrDigit() }) { "bad token" }
    val url = "$baseUrl/upgrade.cgi?_reset=0&_http_id=$httpId"
    check(NVRAM_KEPT.matches(url.substringAfter('?'))) { "an upgrade must keep NVRAM" }
    return url
}

private val NVRAM_KEPT = Regex("""_reset=0&_http_id=[A-Za-z0-9]*""")
