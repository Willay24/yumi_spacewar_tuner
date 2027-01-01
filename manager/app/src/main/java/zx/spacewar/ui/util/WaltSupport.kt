package zx.spacewar.ui.util

import zx.spacewar.ipc.SpacewarIpcClient

/** Whether the running kernel has WALT. Asks the daemon, so call off the main thread. */
object WaltSupport {
    private val nodes = listOf(
        "/proc/sys/walt",
        "/proc/sys/kernel/sched_walt_rotate_big_tasks",
        "/sys/devices/system/cpu/cpu0/cpufreq/walt",
    )

    fun available(): Boolean = nodes.any { SpacewarIpcClient.spacewarExec("exists", it).first }
}
