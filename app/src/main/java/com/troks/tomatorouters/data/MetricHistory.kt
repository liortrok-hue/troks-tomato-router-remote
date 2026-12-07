package com.troks.tomatorouters.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * One reading of the router's data, for the Monitor's "Router data" graphs. Every value is
 * null when the router didn't report it.
 */
data class MetricSample(
    val at: Long,
    /** 1-minute load average */
    val load: Double?,
    /** CPU busy share, 0..100 */
    val cpuPct: Double?,
    /** RAM in use, 0..100 */
    val ramPct: Double?,
    /** NVRAM in use, 0..100 */
    val nvramPct: Double?,
    val cpuTempC: Int?,
    /** 2.4 GHz radio temperature */
    val wifiTempC: Int?,
    /** 5 GHz radio temperature */
    val wifi5TempC: Int? = null,
    /** 5 and 15 minute load averages */
    val load5: Double? = null,
    val load15: Double? = null,
)

/**
 * Keeps the router's data for the last 24 hours, per profile, in a small file, the same way as
 * the temperature history. The app writes a reading at most once a minute while it is open;
 * the time it was closed shows as a gap.
 */
object MetricHistory {
    private const val KEEP_SECONDS = 24 * 3600L
    private const val MIN_SPACING = 55L

    private val lock = Mutex()
    private var key: String? = null
    private val byKey = HashMap<String, List<MetricSample>>()
    private var lastStat: LongArray? = null
    private val _samples = MutableStateFlow<List<MetricSample>>(emptyList())
    val samples: StateFlow<List<MetricSample>> = _samples.asStateFlow()

    private val emulated = HashSet<String>()
    private val _emulatedNvram = MutableStateFlow(false)
    /** The shown profile's router only simulates NVRAM, so there is no NVRAM graph for it. */
    val emulatedNvram: StateFlow<Boolean> = _emulatedNvram.asStateFlow()

    private fun file(ctx: Context, key: String) =
        File(ctx.filesDir, "metrics-" + key.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".txt")

    // caller holds the lock
    private suspend fun showLocked(ctx: Context, key: String) {
        if (this.key == key) return
        this.key = key
        val now = System.currentTimeMillis() / 1000
        val list = byKey[key] ?: withContext(Dispatchers.IO) {
            runCatching {
                file(ctx, key).takeIf { it.exists() }?.readLines()?.mapNotNull { parse(it) }
            }.getOrNull().orEmpty().filter { now - it.at <= KEEP_SECONDS }
        }
        byKey[key] = list
        _samples.value = list
        _emulatedNvram.value = key in emulated
    }

    /** Shows the history of [key] (a profile), reading it from disk the first time. */
    suspend fun open(ctx: Context, key: String) = lock.withLock { showLocked(ctx, key) }

    /** Adds one poll of the router to the history of [key]. */
    suspend fun record(ctx: Context, key: String, p: RouterApi.Pulse) {
        lock.withLock {
            showLocked(ctx, key)
            if (p.emulatedNvram) emulated.add(key) else emulated.remove(key)
            _emulatedNvram.value = p.emulatedNvram
            val now = System.currentTimeMillis() / 1000
            val cpu = cpuShare(p.cpuStat)
            val list = byKey[key].orEmpty()
            if (list.isNotEmpty() && now - list.last().at < MIN_SPACING) return
            val ram = if (p.memTotalKb != null && p.memUsedKb != null && p.memTotalKb > 0) p.memUsedKb * 100.0 / p.memTotalKb else null
            val loads = p.loadAvg?.trim()?.split(Regex("\\s+"))?.map { it.toDoubleOrNull() }.orEmpty()
            val sample = MetricSample(
                at = now,
                load = loads.getOrNull(0),
                cpuPct = cpu,
                ramPct = ram,
                nvramPct = p.nvramPct,
                cpuTempC = p.cpuTempC,
                wifiTempC = p.wifiTempC,
                wifi5TempC = p.wifi5TempC,
                load5 = loads.getOrNull(1),
                load15 = loads.getOrNull(2),
            )
            val next = (list + sample).filter { now - it.at <= KEEP_SECONDS }
            byKey[key] = next
            _samples.value = next
            withContext(Dispatchers.IO) {
                runCatching { file(ctx, key).writeText(next.joinToString("\n") { format(it) }) }
            }
        }
    }

    /** Forgets a profile's history (when the profile is deleted). */
    fun delete(ctx: Context, key: String) {
        runCatching { file(ctx, key).delete() }
        byKey.remove(key)
        if (this.key == key) { this.key = null; _samples.value = emptyList() }
    }

    // CPU share since the previous poll, from the first line of /proc/stat; null on the first poll
    private fun cpuShare(line: String?): Double? {
        val f = line?.trim()?.split(Regex("\\s+"))?.drop(1)?.mapNotNull { it.toLongOrNull() } ?: return null
        if (f.size < 5) return null
        val idle = f[3] + f[4]
        val total = f.take(8).sum()
        val prev = lastStat
        lastStat = longArrayOf(idle, total)
        if (prev == null) return null
        val dTotal = total - prev[1]
        val dIdle = idle - prev[0]
        if (dTotal <= 0) return null
        return ((1.0 - dIdle.toDouble() / dTotal) * 100.0).coerceIn(0.0, 100.0)
    }

    private fun format(s: MetricSample): String =
        listOf(
            s.at.toString(), s.load?.toString() ?: "-", s.cpuPct?.toString() ?: "-", s.ramPct?.toString() ?: "-",
            s.nvramPct?.toString() ?: "-", s.cpuTempC?.toString() ?: "-", s.wifiTempC?.toString() ?: "-",
            s.wifi5TempC?.toString() ?: "-", s.load5?.toString() ?: "-", s.load15?.toString() ?: "-",
        ).joinToString(" ")

    private fun parse(line: String): MetricSample? {
        val p = line.split(' ')
        if (p.size < 7) return null
        return MetricSample(
            at = p[0].toLongOrNull() ?: return null,
            load = p[1].toDoubleOrNull(),
            cpuPct = p[2].toDoubleOrNull(),
            ramPct = p[3].toDoubleOrNull(),
            // older versions measured against 64 KB, which is wrong on routers with more NVRAM
            nvramPct = p[4].toDoubleOrNull()?.takeIf { it <= 100.0 },
            cpuTempC = p[5].toIntOrNull(),
            wifiTempC = p[6].toIntOrNull(),
            wifi5TempC = p.getOrNull(7)?.toIntOrNull(),
            load5 = p.getOrNull(8)?.toDoubleOrNull(),
            load15 = p.getOrNull(9)?.toDoubleOrNull(),
        )
    }
}
