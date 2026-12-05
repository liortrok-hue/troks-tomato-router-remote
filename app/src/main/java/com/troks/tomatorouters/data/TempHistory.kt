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

/** One reading: when (epoch seconds) and how hot (°C). */
data class TempSample(val at: Long, val c: Int)

/**
 * The router's CPU temperature for the graph on the Overview (the last hour is shown).
 * The router keeps no such history, so the app writes down what it reads while it is open
 * (at most one reading a minute), per profile, in a small file. Time the app was closed shows
 * as a gap in the graph.
 */
object TempHistory {
    /** Kept a bit longer than the hour shown, so nothing the graph needs is dropped. */
    private const val KEEP_SECONDS = 2 * 3600L
    private const val MIN_SPACING = 55L

    private val lock = Mutex()
    private var key: String? = null
    /** Readings per profile key, kept while the app runs, so switching profiles back keeps them. */
    private val byKey = HashMap<String, List<TempSample>>()
    private val _samples = MutableStateFlow<List<TempSample>>(emptyList())
    val samples: StateFlow<List<TempSample>> = _samples.asStateFlow()

    private fun file(ctx: Context, key: String) =
        File(ctx.filesDir, "cputemp-" + key.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".txt")

    /** Shows the history of [key] (a profile), reading it from disk the first time. */
    suspend fun open(ctx: Context, key: String) = lock.withLock { showLocked(ctx, key) }

    // caller holds the lock; the readings of this key are in memory before anything else happens
    private suspend fun showLocked(ctx: Context, key: String) {
        if (this.key == key) return
        this.key = key
        val now = System.currentTimeMillis() / 1000
        val list = byKey[key] ?: withContext(Dispatchers.IO) {
            runCatching {
                file(ctx, key).takeIf { it.exists() }?.readLines()?.mapNotNull { line ->
                    val p = line.split(' ')
                    val at = p.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                    val c = p.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                    TempSample(at, c)
                }
            }.getOrNull().orEmpty().filter { now - it.at <= KEEP_SECONDS }
        }
        byKey[key] = list
        _samples.value = list
    }

    /** Adds a reading of [key] (ignored when the last one is under a minute old). */
    suspend fun add(ctx: Context, key: String, c: Int) {
        lock.withLock {
            // waits for the history of this key to be read first, so a new reading never replaces it
            showLocked(ctx, key)
            val now = System.currentTimeMillis() / 1000
            val list = byKey[key].orEmpty()
            if (list.isNotEmpty() && now - list.last().at < MIN_SPACING) return
            val next = (list + TempSample(now, c)).filter { now - it.at <= KEEP_SECONDS }
            byKey[key] = next
            _samples.value = next
            withContext(Dispatchers.IO) {
                runCatching { file(ctx, key).writeText(next.joinToString("\n") { "${it.at} ${it.c}" }) }
            }
        }
    }

    /** Forgets a profile's history (when the profile is deleted). */
    fun delete(ctx: Context, key: String) {
        runCatching { file(ctx, key).delete() }
        byKey.remove(key)
        if (this.key == key) { this.key = null; _samples.value = emptyList() }
    }
}
