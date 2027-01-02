package zx.spacewar.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zx.spacewar.R
import zx.spacewar.ipc.SpacewarIpcClient

/** Driver presence and the saved choice for [key], a package name or "*". */
private class NtState(val available: Boolean = false, val value: String = "default")

@Composable
private fun rememberNt(key: String): Pair<NtState, (String) -> Unit> {
    var state by remember(key) { mutableStateOf(NtState()) }
    val scope = rememberCoroutineScope()
    suspend fun load() = withContext(Dispatchers.IO) {
        val parts = SpacewarIpcClient.spacewarExec("nt_get", key).second.trim().split(" ")
        if (parts.size == 2) NtState(parts[0] == "1", parts[1]) else NtState()
    }
    LaunchedEffect(key) { state = load() }
    return state to { value: String ->
        scope.launch {
            withContext(Dispatchers.IO) { SpacewarIpcClient.spacewarExec("nt_set", "$key $value") }
            state = load()
        }
    }
}

/** Global switch for the Tweaks screen. */
@Composable
fun NtPerformanceSwitch() {
    val (state, save) = rememberNt("*")
    ExpressiveSwitchItem(
        icon = Icons.Rounded.Memory,
        title = stringResource(R.string.nt_perf_title),
        summary = stringResource(if (state.available) R.string.nt_perf_desc else R.string.nt_perf_unavailable),
        checked = state.available && state.value == "on",
        enabled = state.available,
        onCheckedChange = { save(if (it) "on" else "off") },
    )
}

/** Per-app override: Default follows the global switch. */
@Composable
fun NtPerformanceDropdown(packageName: String) {
    val (state, save) = rememberNt(packageName)
    val values = listOf("default", "on", "off")
    ExpressiveDropdownItem(
        icon = Icons.Rounded.Memory,
        title = stringResource(R.string.nt_perf_title),
        summary = stringResource(if (state.available) R.string.nt_perf_desc else R.string.nt_perf_unavailable),
        items = listOf(
            stringResource(R.string.default_label),
            stringResource(R.string.on_label),
            stringResource(R.string.off_label),
        ),
        enabled = state.available,
        selectedIndex = values.indexOf(state.value).coerceAtLeast(0),
        onItemSelected = { save(values[it]) },
    )
}
