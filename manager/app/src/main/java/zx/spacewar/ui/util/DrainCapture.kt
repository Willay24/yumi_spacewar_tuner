package zx.spacewar.ui.util

import android.content.Context
import android.os.SystemClock
import com.topjohnwu.superuser.Shell
import java.io.File
import java.util.Date

/**
 * Records which wakeup sources were active over a long screen-off period that drained fast.
 * Needs root. State is held in memory, so a service restart drops the period.
 */
object DrainCapture {
    private const val FILE = "drain_report.txt"
    private const val MIN_MS = 30 * 60_000L
    private const val LIMIT_PER_HOUR = 2f

    private var before: Map<String, Long>? = null
    private var startAt = 0L
    private var startUptime = 0L
    private var startLevel = 0

    private fun wakeups(): Map<String, Long> =
        Shell.cmd("for d in /sys/class/wakeup/*; do echo \"\$(cat \$d/name)|\$(cat \$d/total_time_ms)\"; done")
            .exec().out
            .mapNotNull { line ->
                line.substringAfterLast('|').toLongOrNull()?.let { line.substringBeforeLast('|') to it }
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.sum() }

    @Synchronized
    fun start(context: Context) {
        val live = BatteryLog.live(context) ?: return
        before = null
        if (live.plugged) return
        startAt = SystemClock.elapsedRealtime()
        startUptime = SystemClock.uptimeMillis()
        startLevel = live.level
        before = wakeups()
    }

    @Synchronized
    fun finish(context: Context) {
        val old = before ?: return
        before = null
        val live = BatteryLog.live(context) ?: return
        val ms = SystemClock.elapsedRealtime() - startAt
        if (live.plugged || ms < MIN_MS) return
        val rate = (startLevel - live.level) * 3_600_000f / ms
        if (rate < LIMIT_PER_HOUR) return
        val awake = SystemClock.uptimeMillis() - startUptime
        val top = wakeups().map { (name, total) -> name to total - (old[name] ?: 0) }
            .filter { it.second > 0 }.sortedByDescending { it.second }.take(8)
        val report = buildString {
            appendLine("${Date()}: %.1f %%/h over %d min, awake %d min".format(rate, ms / 60_000, awake / 60_000))
            top.forEach { appendLine("  ${it.first}: ${it.second / 1000}s") }
        }
        val file = File(context.filesDir, FILE)
        val previous = if (file.exists()) file.readText() else ""
        file.writeText((report + previous).take(8_000))
    }

    fun read(context: Context): String =
        File(context.filesDir, FILE).let { if (it.exists()) it.readText() else "" }
}
