package com.troks.tomatorouters.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/** One reading: when (epoch seconds) and how hot (°C). */
data class TempSample(val at: Long, val c: Int)

/**
 * The router's CPU temperature over the last 24 hours, for the graph on the Overview.
 * The router keeps no such history, so the app writes down what it reads while it is open
 * (at most one reading a minute), per profile, in a small file. Time the app was closed shows
 * as a gap in the graph.
 */
object TempHistory {
    private const val KEEP_SECONDS = 24 * 3600L
    private const val MIN_SPACING = 55L

    private var key: String? = null
    private val _samples = MutableStateFlow<List<TempSample>>(emptyList())
    val samples: StateFlow<List<TempSample>> = _samples.asStateFlow()

    private fun file(ctx: Context, key: String) =
        File(ctx.filesDir, "cputemp-" + key.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".txt")

    /** Shows the history of [key] (a profile), reading it from disk the first time. */
    suspend fun open(ctx: Context, key: String) {
        if (this.key == key) return
        this.key = key
        val now = System.currentTimeMillis() / 1000
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                file(ctx, key).takeIf { it.exists() }?.readLines()?.mapNotNull { line ->
                    val p = line.split(' ')
                    val at = p.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                    val c = p.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                    TempSample(at, c)
                }
            }.getOrNull().orEmpty().filter { now - it.at <= KEEP_SECONDS }
        }
        if (this.key == key) _samples.value = loaded
    }

    /** Adds a reading of the open profile (ignored when the last one is under a minute old). */
    suspend fun add(ctx: Context, key: String, c: Int) {
        open(ctx, key)
        val now = System.currentTimeMillis() / 1000
        val list = _samples.value
        if (list.isNotEmpty() && now - list.last().at < MIN_SPACING) return
        val next = (list + TempSample(now, c)).filter { now - it.at <= KEEP_SECONDS }
        _samples.value = next
        withContext(Dispatchers.IO) {
            runCatching { file(ctx, key).writeText(next.joinToString("\n") { "${it.at} ${it.c}" }) }
        }
    }

    /** Forgets a profile's history (when the profile is deleted). */
    fun delete(ctx: Context, key: String) {
        runCatching { file(ctx, key).delete() }
        if (this.key == key) { this.key = null; _samples.value = emptyList() }
    }
}
