package zx.spacewar.ui.util

import com.topjohnwu.superuser.Shell

object WaltSupport {
    private const val CPUFREQ = "/sys/devices/system/cpu/cpufreq/policy0"
    private val nodes = listOf(
        "/proc/sys/kernel/sched_window_stats_policy",
        "/proc/sys/walt",
        "$CPUFREQ/walt",
        "$CPUFREQ/schedutil/hispeed_load",
    )

    /** Root round trip, call off the main thread. Fixed until reboot. */
    val available: Boolean by lazy {
        Shell.cmd(nodes.joinToString(" || ") { "[ -e $it ]" }).exec().isSuccess
    }
}
