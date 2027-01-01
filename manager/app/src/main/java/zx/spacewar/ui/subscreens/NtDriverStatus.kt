/*
 * Copyright (C) 2026-2027 Zexshia
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package zx.spacewar.ui.subscreens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import zx.spacewar.R
import zx.spacewar.ipc.SpacewarIpcClient
import zx.spacewar.ui.theme.azShape

/** drivers/thermal/nt_thermal_interface.c */
private const val NT_BOARD_SENSOR = "/sys/class/thermal/thermal_message/board_sensor"

/** drivers/nothing_thermal/nothing_virtual_ntc.c: max shell temperature in mC */
private const val NT_NTC_DATA = "/sys/class/virtual_temp/shell/data"

private val NT_NTC_ZONES =
    setOf("shell_front", "shell_frame", "shell_back", "shell_max", "shell_ambient")

private const val MAX_THERMAL_ZONES = 200
private const val POLL_MS = 5000L

private enum class NtDriverState { Checking, Connected, Waiting, NotDetected }

private data class NtDriverStatus(
    val thermalInterface: NtDriverState = NtDriverState.Checking,
    val virtualNtc: NtDriverState = NtDriverState.Checking
)

private fun read(path: String): String? = SpacewarIpcClient.readSysfsFile(path)?.trim()

/** Zone numbers are contiguous, so the first unreadable one ends the scan. */
private fun hasShellZone(): Boolean =
    (0 until MAX_THERMAL_ZONES).asSequence()
        .map { read("/sys/class/thermal/thermal_zone$it/type") }
        .takeWhile { it != null }
        .any { it in NT_NTC_ZONES }

private fun probeNtDrivers(zoneFound: Boolean): NtDriverStatus {
    // Daemon unreachable: we know nothing, so do not report "not detected".
    if (read("/proc/version") == null) return NtDriverStatus()

    val sensor = read(NT_BOARD_SENSOR)
    val shellMilliC = read(NT_NTC_DATA)?.toIntOrNull()

    return NtDriverStatus(
        thermalInterface = if (sensor != null && sensor != "invalid") {
            NtDriverState.Connected
        } else {
            NtDriverState.NotDetected
        },
        virtualNtc = when {
            shellMilliC == null || !zoneFound -> NtDriverState.NotDetected
            // Registered, but reads 0 until userspace writes a temperature.
            shellMilliC > 0 -> NtDriverState.Connected
            else -> NtDriverState.Waiting
        }
    )
}

@Composable
internal fun NtDriverStatusRow() {
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(NtDriverStatus()) }

    LaunchedEffect(lifecycleOwner) {
        var zoneFound = false
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                status = withContext(Dispatchers.IO) {
                    // Zones are registered at boot: stop scanning once found.
                    if (!zoneFound) zoneFound = hasShellZone()
                    probeNtDrivers(zoneFound)
                }
                delay(POLL_MS)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NtDriverTile("NT_interface", status.thermalInterface, Modifier.weight(1f))
        NtDriverTile("NT_virtual_ntc", status.virtualNtc, Modifier.weight(1f))
    }
}

@Composable
private fun NtDriverTile(name: String, state: NtDriverState, modifier: Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val dark = colorScheme.surface.luminance() < 0.5f
    // Waiting means the driver is up but nothing has written a temperature yet.
    val connected = state == NtDriverState.Connected || state == NtDriverState.Waiting

    val panel = when {
        connected -> if (dark) Color(0xFF4A2E12) else Color(0xFFFFDDB8)
        else -> colorScheme.surfaceContainerHighest
    }
    val onPanel = when {
        connected -> if (dark) Color(0xFFFFCF9E) else Color(0xFF6B3A00)
        else -> colorScheme.onSurfaceVariant
    }
    val statusColor = when {
        connected -> if (dark) Color(0xFFFFB066) else Color(0xFF8F4E00)
        else -> colorScheme.onSurfaceVariant
    }
    val statusText = stringResource(
        when (state) {
            NtDriverState.Checking -> R.string.thermalcore_nt_checking
            NtDriverState.Connected -> R.string.thermalcore_nt_connected
            NtDriverState.Waiting -> R.string.thermalcore_nt_waiting
            NtDriverState.NotDetected -> R.string.thermalcore_nt_not_detected
        }
    )

    Surface(
        modifier = modifier,
        color = colorScheme.surfaceContainerLow,
        shape = azShape(26.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                color = panel,
                contentColor = onPanel,
                shape = azShape(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (state == NtDriverState.NotDetected) {
                            Icons.Rounded.LinkOff
                        } else {
                            Icons.Rounded.Link
                        },
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
