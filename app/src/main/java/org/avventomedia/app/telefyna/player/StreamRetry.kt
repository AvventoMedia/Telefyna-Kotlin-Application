package org.avventomedia.app.telefyna.player

import android.os.SystemClock
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Decides when to leave the fillers and try a failed stream again. Trying it in the player interrupts the fillers, so:
 * - an http(s) stream is first requested in the background and only tried once it answers without an error;
 * - each failed try doubles the pause before the next one, up to [MAX_PAUSE_MS] (all protocols).
 */
class StreamRetry(
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val answers: (String) -> Boolean = ::httpAnswers
) {
    companion object {
        const val MAX_PAUSE_MS = 5 * 60_000L
        private const val TIMEOUT_MS = 8000

        private fun httpAnswers(url: String): Boolean = try {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.responseCode in 200..399
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            false
        }
    }

    private var url: String? = null
    private var failures = 0
    private var retryAt = 0L
    private val checking = AtomicBoolean(false)
    @Volatile
    private var answered: String? = null // the stream whose last check succeeded

    /** The player could not play [streamUrl]; [waitMs] is the pause after a first failure. */
    fun failed(streamUrl: String?, waitMs: Long) {
        failures = if (streamUrl == url) failures + 1 else 1
        url = streamUrl
        answered = null
        retryAt = now() + (waitMs shl (failures - 1).coerceAtMost(10)).coerceAtMost(maxOf(MAX_PAUSE_MS, waitMs))
    }

    /** The stream is on air again. */
    fun playing() {
        url = null
        failures = 0
    }

    /**
     * Whether [streamUrl] should be put back on air now. Never blocks: when it has to be checked first this returns
     * false, and [onBack] is called from a background thread once it answers.
     */
    fun due(streamUrl: String?, onBack: () -> Unit): Boolean {
        if (streamUrl == null || streamUrl != url) return true // never failed in the player, e.g. the box was offline
        if (now() < retryAt) return false
        val http = streamUrl.trim().startsWith("http", ignoreCase = true)
        if (!http || answered == streamUrl) return true
        if (checking.compareAndSet(false, true)) {
            Thread({
                val ok = answers(streamUrl.trim())
                if (ok) answered = streamUrl
                checking.set(false)
                if (ok) onBack()
            }, "telefyna-stream-retry").start()
        }
        return false
    }
}
