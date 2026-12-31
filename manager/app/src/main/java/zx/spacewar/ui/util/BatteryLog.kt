package zx.spacewar.ui.util

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import java.io.File

private const val DESIGN_UAH = 4_500_000L

/** One point in time. [fresh] marks a service (re)start: the gap before it is unknown. */
data class BatterySample(
    val time: Long, val elapsed: Long, val uptime: Long,
    val level: Int, val plugged: Boolean, val screenOn: Boolean, val fresh: Boolean, val chargeUah: Long = 0,
)

data class BatteryLive(val level: Int, val plugged: Boolean, val tempC: Float, val volts: Float, val milliAmps: Int)

data class BatteryReport(
    val samples: List<BatterySample> = emptyList(),
    val onMs: Long = 0, val offMs: Long = 0, val deepSleepMs: Long = 0,
    val onDrop: Int = 0, val offDrop: Int = 0,
    val onUah: Long = 0, val offUah: Long = 0, val onCountedMs: Long = 0, val offCountedMs: Long = 0,
) {
    val consumed get() = onDrop + offDrop
    val activeRate get() = rate(onUah, onCountedMs, onDrop, onMs)
    val idleRate get() = rate(offUah, offCountedMs, offDrop, offMs)
    val activeMa get() = milliAmps(onUah, onCountedMs)
    val idleMa get() = milliAmps(offUah, offCountedMs)
    private fun milliAmps(uah: Long, ms: Long) = if (ms < 300_000) null else uah * 3_600f / ms
    /**
     * %/h from the charge counter. Without it, fall back to whole percent steps,
     * which need a long window: one step in 2 minutes would read as 30 %/h.
     */
    private fun rate(uah: Long, countedMs: Long, drop: Int, ms: Long): Float? = when {
        countedMs >= 600_000 && countedMs >= ms / 2 ->
            uah.coerceAtLeast(0) * 100f / DESIGN_UAH * 3_600_000f / countedMs
        ms >= 1_800_000 -> drop * 3_600_000f / ms
        else -> null
    }
}

object BatteryLog {
    private const val FILE = "battery_log.csv"
    private const val KEEP_MS = 7L * 24 * 3_600_000

    private var cache: MutableList<BatterySample>? = null

    fun live(context: Context): BatteryLive? {
        val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val manager = context.getSystemService(BatteryManager::class.java)
        val raw = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        // qti_battery_charger passes current_now through in microamps.
        val ma = if (raw == Int.MIN_VALUE) 0 else raw / 1000
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        return BatteryLive(
            level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale,
            plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0,
            tempC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
            volts = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f,
            milliAmps = ma,
        )
    }

    /**
     * Older builds of this kernel divide the gauge's charge_counter by 100, so its
     * unit may not be the usual microamp-hours. Pick the scale that agrees with the level, or give up (0).
     */
    private fun chargeUah(context: Context, level: Int): Long {
        val raw = context.getSystemService(BatteryManager::class.java)
            .getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        if (raw <= 0 || level < 5) return 0
        val expected = DESIGN_UAH * level / 100
        return longArrayOf(1, 100, 1000).map { raw * it }
            .firstOrNull { kotlin.math.abs(it - expected) < expected / 4 } ?: 0
    }

    @Synchronized
    fun record(context: Context, screenOn: Boolean, fresh: Boolean = false, plugged: Boolean? = null) {
        val s = sample(context, screenOn, fresh, plugged) ?: return
        val all = load(context)
        File(context.filesDir, FILE).appendText(
            listOf(
                s.time, s.elapsed, s.uptime, s.level, if (s.plugged) 1 else 0,
                if (s.screenOn) 1 else 0, if (s.fresh) 1 else 0, s.chargeUah,
            ).joinToString(",") + "\n"
        )
        all.add(s)
    }

    /** A sample of this instant. [plugged] overrides the sticky broadcast, which can lag a plug event. */
    fun sample(context: Context, screenOn: Boolean, fresh: Boolean = false, plugged: Boolean? = null): BatterySample? {
        val now = live(context) ?: return null
        return BatterySample(
            System.currentTimeMillis(), SystemClock.elapsedRealtime(), SystemClock.uptimeMillis(),
            now.level, plugged ?: now.plugged, screenOn, fresh, chargeUah(context, now.level),
        )
    }

    @Synchronized
    fun read(context: Context): List<BatterySample> = load(context).toList()

    @Synchronized
    private fun load(context: Context): MutableList<BatterySample> =
        cache ?: parse(context).toMutableList().also { cache = it }

    private fun parse(context: Context): List<BatterySample> {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return emptyList()
        return file.readLines().mapNotNull { line ->
            val v = line.split(',').mapNotNull { it.toLongOrNull() }
            if (v.size < 7) null
            else BatterySample(v[0], v[1], v[2], v[3].toInt(), v[4] == 1L, v[5] == 1L, v[6] == 1L, v.getOrElse(7) { 0 })
        }
    }

    @Synchronized
    fun trim(context: Context) {
        val file = File(context.filesDir, FILE)
        if (!file.exists()) return
        val cutoff = System.currentTimeMillis() - KEEP_MS
        val kept = file.readLines().filter { (it.substringBefore(',').toLongOrNull() ?: 0) >= cutoff }
        val tmp = File(context.filesDir, "$FILE.tmp")
        tmp.writeText(kept.joinToString("") { "$it\n" })
        tmp.renameTo(file)
        cache = null
    }

    @Synchronized
    fun reset(context: Context) {
        File(context.filesDir, FILE).delete()
        cache = null
    }

    /** Start of the current discharge: the last time the charger was seen (or seen at 100%). */
    fun sinceCharge(all: List<BatterySample>, fullOnly: Boolean): List<BatterySample> {
        val from = all.indexOfLast { it.plugged && (!fullOnly || it.level >= 100) }
        return all.drop(from + 1)
    }

    fun analyse(samples: List<BatterySample>): BatteryReport {
        var onMs = 0L; var offMs = 0L; var deep = 0L; var onDrop = 0; var offDrop = 0
        var onUah = 0L; var offUah = 0L; var onCounted = 0L; var offCounted = 0L
        for ((a, b) in samples.zipWithNext()) {
            val ms = b.elapsed - a.elapsed
            if (b.fresh || a.plugged || ms <= 0) continue
            val drop = (a.level - b.level).coerceAtLeast(0)
            if (a.chargeUah > 0 && b.chargeUah > 0) {
                val used = a.chargeUah - b.chargeUah
                if (a.screenOn) { onUah += used; onCounted += ms } else { offUah += used; offCounted += ms }
            }
            if (a.screenOn) {
                onMs += ms; onDrop += drop
            } else {
                offMs += ms; offDrop += drop
                deep += (ms - (b.uptime - a.uptime)).coerceAtLeast(0)
            }
        }
        return BatteryReport(samples, onMs, offMs, deep, onDrop, offDrop, onUah, offUah, onCounted, offCounted)
    }
}
