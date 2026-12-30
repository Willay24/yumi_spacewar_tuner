package zx.spacewar.ui.util

import com.topjohnwu.superuser.Shell

/**
 * Read-only view of Spacewar's qti_battery_charger nodes. Every read is a round trip
 * to the DSP fuel gauge, so each group is fetched in one root command.
 */
object BatteryNodes {
    private const val BAT = "/sys/class/power_supply/battery"
    private const val USB = "/sys/class/power_supply/usb"
    private const val QC = "/sys/class/qcom-battery"

    private val liveNodes = mapOf(
        "status" to "$BAT/status", "current" to "$BAT/current_now",
        "voltage" to "$BAT/voltage_now", "ocv" to "$BAT/voltage_ocv", "temp" to "$BAT/temp",
        "usb_online" to "$USB/online", "usb_v" to "$USB/voltage_now", "usb_i" to "$USB/current_now",
        "usb_type" to "$QC/usb_real_type", "pump" to "$QC/charge_pump_enable",
    )
    private const val WLS = "/sys/class/power_supply/wireless"

    /** Nothing Phone (1) charging state, from this kernel's qti_battery_charger. */
    private val spacewarNodes = mapOf(
        "wls_online" to "$WLS/online", "wls_v" to "$WLS/voltage_now", "wls_i" to "$WLS/current_now",
        "slow" to "$QC/slowcharge_en", "share" to "$QC/wireless_boost_en",
        "share_status" to "$QC/wls_reverse_status", "charging_en" to "$QC/charging_en",
    )

    fun spacewar() = read(spacewarNodes)

    fun setSlowCharge(on: Boolean) = write("$QC/slowcharge_en", on)
    fun setPowerShare(on: Boolean) = write("$QC/wireless_boost_en", on)

    private fun write(path: String, on: Boolean) {
        Shell.cmd("echo ${if (on) 1 else 0} > $path").exec()
    }

    private val healthNodes = mapOf(
        "soh" to "$QC/soh", "cycles" to "$BAT/cycle_count", "full" to "$BAT/charge_full",
        "design" to "$BAT/charge_full_design", "resistance" to "$QC/resistance",
    )

    fun live() = read(liveNodes)
    fun health() = read(healthNodes)

    private fun read(nodes: Map<String, String>): Map<String, String> {
        val script = nodes.entries.joinToString("; ") { (key, path) ->
            "[ -r $path ] && echo \"$key=$(cat $path 2>/dev/null)\""
        }
        return Shell.cmd(script).exec().out
            .associate { it.substringBefore('=') to it.substringAfter('=').trim() }
            .filterValues { it.isNotEmpty() }
    }
}
