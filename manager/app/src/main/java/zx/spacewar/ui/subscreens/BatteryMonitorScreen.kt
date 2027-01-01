package zx.spacewar.ui.subscreens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import zx.spacewar.R
import zx.spacewar.service.BatteryMonitorService
import zx.spacewar.ui.util.BatteryLive
import zx.spacewar.ui.util.BatteryLog
import zx.spacewar.ui.util.BatteryNodes
import zx.spacewar.ui.util.BatteryReport
import zx.spacewar.ui.util.DrainCapture
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryMonitorScreen(navController: NavController) {
    val context = LocalContext.current
    val prefs = remember { BatteryMonitorService.prefs(context) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var fullOnly by remember { mutableStateOf(prefs.getBoolean("full_only", false)) }
    var tab by remember { mutableIntStateOf(0) }
    var version by remember { mutableIntStateOf(0) }
    var live by remember { mutableStateOf<BatteryLive?>(null) }
    var report by remember { mutableStateOf(BatteryReport()) }
    var nodes by remember { mutableStateOf(emptyMap<String, String>()) }
    var health by remember { mutableStateOf(emptyMap<String, String>()) }

    var power by remember { mutableStateOf(emptyMap<String, String>()) }
    var drain by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        drain = withContext(Dispatchers.IO) { DrainCapture.read(context) }
        health = withContext(Dispatchers.IO) { BatteryNodes.health() }
        while (true) {
            live = withContext(Dispatchers.IO) { BatteryLog.live(context) }
            nodes = withContext(Dispatchers.IO) { BatteryNodes.live() }
            power = withContext(Dispatchers.IO) { BatteryNodes.spacewar() }
            delay(2_000)
        }
    }

    LaunchedEffect(Unit) { BatteryMonitorService.sync(context) }
    LaunchedEffect(tab, fullOnly, enabled, version) {
        while (true) {
            withContext(Dispatchers.IO) {
                val all = BatteryLog.read(context)
                val now = System.currentTimeMillis()
                val window = when (tab) {
                    0 -> BatteryLog.sinceCharge(all, fullOnly)
                    1 -> all.filter { now - it.time <= 24L * 3_600_000 }
                    else -> all
                }
                report = BatteryLog.analyse(window)
            }
            delay(10_000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.batmon_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val tabs = listOf(R.string.batmon_since_charge, R.string.batmon_24h, R.string.batmon_7d)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = tab == index,
                            onClick = { tab = index },
                            shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                        ) { Text(stringResource(label)) }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(live?.let { "${it.level}%" } ?: "…", style = MaterialTheme.typography.displayMedium)
                        LivePower(nodes, live)
                        LevelGraph(report)
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Stat(R.string.batmon_screen_on, duration(report.onMs))
                        Stat(R.string.batmon_screen_off, duration(report.offMs))
                        Stat(R.string.batmon_deep_sleep, duration(report.deepSleepMs))
                        Stat(R.string.batmon_consumed, "${report.consumed}%")
                        Stat(R.string.batmon_active_drain, rate(report.activeRate))
                        Stat(R.string.batmon_idle_drain, rate(report.idleRate))
                        Stat(R.string.batmon_active_ma, report.activeMa?.let { "%.0f mA".format(it) } ?: "—")
                        Stat(R.string.batmon_idle_ma, report.idleMa?.let { "%.0f mA".format(it) } ?: "—")
                        val left = live?.level?.let { level -> report.activeRate?.takeIf { it > 0 }?.let { level / it } }
                        Stat(R.string.batmon_time_left, left?.let { duration((it * 3_600_000).toLong()) } ?: "—")
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        fun value(key: String) = health[key]?.toLongOrNull()?.takeIf { it > 0 }
                        Stat(R.string.batmon_health, value("soh")?.let { "$it%" } ?: "—")
                        Stat(R.string.batmon_cycles, health["cycles"] ?: "—")
                        Stat(R.string.batmon_full, value("full")?.let { "${it / 1000} mAh" } ?: "—")
                        Stat(R.string.batmon_design, value("design")?.let { "${it / 1000} mAh" } ?: "—")
                        // Unit is set by the gauge firmware, so show it raw.
                        Stat(R.string.batmon_resistance, health["resistance"] ?: "—")
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Nothing Phone (1) power", style = MaterialTheme.typography.titleMedium)
                        Text("4500 mAh · 33 W wired · 15 W wireless · 5 W power share")
                        Text(chargeSummary(nodes, power))
                        power["share_status"]?.let { Text("Power share status: $it") }
                        power["slow"]?.let { value ->
                            SwitchRow("Slow charging", value == "1") { on ->
                                scope.launch(Dispatchers.IO) { BatteryNodes.setSlowCharge(on) }
                            }
                        }
                        power["share"]?.let { value ->
                            SwitchRow("Power share", value == "1") { on ->
                                scope.launch(Dispatchers.IO) { BatteryNodes.setPowerShare(on) }
                            }
                        }
                        if (drain.isNotEmpty()) {
                            Text("High idle drain captures", style = MaterialTheme.typography.titleMedium)
                            Text(drain, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Toggle(R.string.batmon_service, enabled) {
                    enabled = it
                    prefs.edit().putBoolean("enabled", it).apply()
                    BatteryMonitorService.sync(context)
                }
            }
            item {
                Toggle(R.string.batmon_full_only, fullOnly) {
                    fullOnly = it
                    prefs.edit().putBoolean("full_only", it).apply()
                }
            }
            item {
                OutlinedButton(onClick = { BatteryLog.reset(context); version++ }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.batmon_reset))
                }
            }
        }
    }
}

/** Battery-side power, plus charger input when USB is connected. Falls back without root. */
@Composable
private fun LivePower(nodes: Map<String, String>, live: BatteryLive?) {
    fun num(key: String) = nodes[key]?.toFloatOrNull()
    val volts = num("voltage")?.div(1_000_000) ?: live?.volts ?: return
    val amps = num("current")?.div(1_000_000) ?: (live?.milliAmps ?: 0) / 1000f
    val temp = num("temp")?.div(10) ?: live?.tempC ?: 0f
    // The sign convention differs between firmwares; the status string does not.
    val sign = if (nodes["status"] == "Charging") "+" else "−"
    nodes["status"]?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
    Text("%s%.0f mA · %.2f W · %.1f °C".format(sign, kotlin.math.abs(amps) * 1000, kotlin.math.abs(amps) * volts, temp))
    Text("%.3f V".format(volts) + (num("ocv")?.let { " · OCV %.3f V".format(it / 1_000_000) } ?: ""))
    if (nodes["usb_online"] == "1") {
        val inV = (num("usb_v") ?: 0f) / 1_000_000
        val inA = kotlin.math.abs(num("usb_i") ?: 0f) / 1_000_000
        val pump = if (nodes["pump"] == "1") " · charge pump" else ""
        Text("USB ${nodes["usb_type"].orEmpty()}: %.2f V · %.2f A · %.1f W".format(inV, inA, inV * inA) + pump)
    }
}

/** Speed class is judged from measured input power; the thresholds are our own. */
private fun chargeSummary(nodes: Map<String, String>, power: Map<String, String>): String {
    fun watts(map: Map<String, String>, v: String, i: String) =
        (map[v]?.toFloatOrNull() ?: 0f) / 1_000_000 * kotlin.math.abs(map[i]?.toFloatOrNull() ?: 0f) / 1_000_000
    val (source, input) = when {
        power["wls_online"] == "1" -> "Wireless" to watts(power, "wls_v", "wls_i")
        nodes["usb_online"] == "1" -> "Wired" to watts(nodes, "usb_v", "usb_i")
        else -> return "Not on a charger"
    }
    if (power["charging_en"] == "0") return "$source: charging disabled"
    val speed = when {
        input >= 15f -> "fast"
        input >= 7.5f -> "normal"
        else -> "slow"
    }
    return "%s: %.1f W in (%s)".format(source, input, speed)
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }

@Composable
private fun LevelGraph(report: BatteryReport) {
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(140.dp).padding(top = 12.dp)) {
        for (i in 0..4) {
            val y = size.height * i / 4
            drawLine(grid, Offset(0f, y), Offset(size.width, y))
        }
        val s = report.samples
        if (s.size < 2) return@Canvas
        val start = s.first().time
        val span = (s.last().time - start).coerceAtLeast(1)
        fun point(time: Long, level: Int) =
            Offset(size.width * (time - start) / span, size.height * (1 - level / 100f))
        for ((a, b) in s.zipWithNext()) {
            if (!b.fresh) drawLine(color, point(a.time, a.level), point(b.time, b.level), 3.dp.toPx())
        }
    }
}

@Composable
private fun Stat(label: Int, value: String) = Row(Modifier.fillMaxWidth()) {
    Text(stringResource(label), Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Toggle(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f))
        Switch(checked, onChange)
    }

private fun duration(ms: Long) = "%dh %02dm".format(ms / 3_600_000, ms / 60_000 % 60)

private fun rate(value: Float?) = value?.let { "%.2f %%/h".format(it) } ?: "—"
