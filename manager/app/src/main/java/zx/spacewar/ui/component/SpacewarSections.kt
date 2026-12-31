// Added by the Spacewar Tuner fork: Nothing Touch, Glyph torch and OEM unlock
package zx.spacewar.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role

import android.net.Uri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.ImageDecoderDecoder
import java.io.File
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import zx.spacewar.R

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectHorizontalDragGestures

private object Touch {
    // order matches touch.sh: on glove charger edge game deadzone slop retap
    var v by mutableStateOf(List(8) { 0 })
    var linked by mutableStateOf(false)
    var extras by mutableStateOf(false)
    var scanning by mutableStateOf(false)
    var message by mutableStateOf("Tap Scan to check your kernel")
    var glow by mutableStateOf(false) // Nothing Touch is on, shown on the banner

    suspend fun load(action: String) {
        scanning = action == "scan"
        val out = script("touch", action).second
        scanning = false
        val found = out.firstOrNull() == "LINKED"
        glow = found && out.getOrNull(2) == "1"
        if (action != "scan") return
        linked = found
        if (found) {
            extras = out.getOrNull(1) == "1"
            v = List(8) { out.getOrNull(it + 2)?.toIntOrNull() ?: 0 }
            message = "Nothing Touch nodes detected"
        } else message = "Not supported by this kernel"
    }
}

private val lock = Mutex() // one hardware write at a time, in tap order

internal suspend fun script(name: String, args: String): Pair<Boolean, List<String>> = lock.withLock {
    withContext(Dispatchers.IO) {
        val r = Shell.cmd("sh /data/adb/modules/Spacewar/scripts/$name.sh $args").exec()
        r.isSuccess to r.out.joinToString(" ").trim().split(Regex("\\s+"))
    }
}


/* ---------- Building blocks from the old WebUI ---------- */

private val Tile = RoundedCornerShape(20.dp)

@Composable
private fun SectionTitle(text: String) = Text(
    text, Modifier.padding(start = 20.dp, top = 8.dp, bottom = 4.dp),
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary
)

/** Grouped rows: 20dp outer corners, 4dp inner, 2dp gap. */
@Composable
private fun GroupRow(first: Boolean = false, last: Boolean = false, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val t = if (first) 20.dp else 4.dp
    val b = if (last) 20.dp else 4.dp
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(t, t, b, b))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content
    )
}

@Composable
private fun Labels(title: String, sub: String?, modifier: Modifier = Modifier) = Column(modifier) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SwitchLine(title: String, sub: String?, checked: Boolean, enabled: Boolean = true, icon: ImageVector? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (icon != null) Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Labels(title, sub, Modifier.weight(1f))
        Switch(checked, onChange, enabled = enabled)
    }
}

/* ---------- Nothing Touch, Glyph torch, OEM unlock ---------- */

@Composable
fun SpacewarSections(rooted: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NothingTouchSection(rooted)
        GlyphSection(rooted)
        OemSection(rooted)
    }
}

@Composable
fun ScanNodeButton() {
    val scope = rememberCoroutineScope()
    FilledTonalButton({ scope.launch { Touch.load("scan") } }, enabled = !Touch.scanning) {
        Icon(Icons.Rounded.Radar, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Scan node")
    }
}

@Composable
private fun NothingTouchSection(rooted: Boolean) {
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    val v = Touch.v
    val usable = Touch.linked
    val live = usable && v[0] == 1
    fun set(i: Int, value: Int) {
        val before = Touch.v
        Touch.v = before.toMutableList().also { it[i] = value }
        val args = Touch.v.joinToString(" ")
        scope.launch {
            if (script("touch", "apply $args").first) Touch.glow = Touch.v[0] == 1
            else { Touch.v = before; Touch.message = "Could not apply settings" }
        }
    }

    @Composable
    fun choice(title: String, sub: String, i: Int, items: List<Pair<String, Int>>) = GroupRow {
        Labels(title, sub)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (name, value) ->
                val on = v[i] == value
                OutlinedButton(
                    { set(i, value) }, Modifier.weight(1f), enabled = live, contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = if (on) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors()
                ) { Text(name, maxLines = 1) }
            }
        }
    }

    // Quick card
    Row(
        Modifier.fillMaxWidth().clip(Tile).background(MaterialTheme.colorScheme.surfaceContainer).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(if (usable) Icons.Rounded.TouchApp else Icons.Rounded.DoNotTouch, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
        Labels(if (usable) "Nothing Touch ready" else "Nothing Touch locked", Touch.message, Modifier.weight(1f))
        Button({ scope.launch { Touch.load("scan") } }, enabled = !Touch.scanning) { Text(if (Touch.scanning) "Scanning…" else "Scan node") }
    }

    Column {
        SectionTitle("Nothing Touch")
        Column(Modifier.alpha(if (usable) 1f else .42f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            GroupRow(first = true) { SwitchLine("Enable Nothing Touch", if (v[0] == 1) "On" else "Off", v[0] == 1, usable, Icons.Rounded.TouchApp) { set(0, if (it) 1 else 0) } }
            GroupRow { SwitchLine("Glove mode", "Higher sensitivity for gloved fingers", v[1] == 1, live) { set(1, if (it) 1 else 0) } }
            GroupRow { SwitchLine("Force charger noise filter", "The kernel already enables it while charging", v[2] == 1, live) { set(2, if (it) 1 else 0) } }
            if (Touch.extras) GroupRow { SwitchLine("Game response", "Always on. When off, only the performance profile uses it", v[4] == 1, live) { set(4, if (it) 1 else 0) } }
            GroupRow(last = !open || !usable, onClick = if (usable) ({ open = !open }) else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Labels(if (open) "Show less" else "Show more", if (Touch.extras) "Touch filters and edge rejection" else "Edge rejection", Modifier.weight(1f))
                    Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            AnimatedVisibility(open && usable) {
                Column(Modifier.clip(RoundedCornerShape(4.dp, 4.dp, 20.dp, 20.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (Touch.extras) {
                        choice("Side mistouch guard", "Ignores touches from the left or right edge. Off in the performance profile", 5, listOf("Off" to 0, "Low" to 15, "Medium" to 30, "High" to 50))
                        choice("Tap stabiliser", "Holds small finger wobble. Not used in game mode", 6, listOf("Off" to 0, "Low" to 6, "Medium" to 12, "High" to 20))
                        choice("Ghost tap filter", "Drops an instant second tap on the same spot", 7, listOf("Off" to 0, "25 ms" to 25, "40 ms" to 40, "60 ms" to 60))
                    }
                    choice("Edge rejection", "For landscape grip. The system may change this on rotation", 3, listOf("Off" to 0, "USB right" to 1, "USB left" to 2))
                }
            }
        }
    }
}

@Composable
private fun GlyphSection(rooted: Boolean) {
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(false) }
    var on by remember { mutableStateOf(false) }
    var red by remember { mutableStateOf(false) }
    var level by remember { mutableIntStateOf(50) }
    var fill by remember { mutableIntStateOf(100) }
    fun apply() {
        val args = "$level $fill"
        val lit = on
        val dot = red
        scope.launch {
            script("glyph_torch", if (lit) "apply 1 $args" else "save $args")
            if (dot) script("glyph_torch", "red 1 ${args.substringBefore(' ')}")
        }
    }
    LifecycleResumeEffect(rooted) {
        val job = scope.launch {
        if (!rooted) return@launch
        val s = script("glyph_torch", "state").second
        ready = s.size >= 5 && s[0] == "READY"
        if (ready) {
            on = s[1] == "1"; level = s[2].toIntOrNull() ?: 50; fill = s[3].toIntOrNull() ?: 100; red = s[4] == "1"
        }
        }
        onPauseOrDispose { job.cancel() }
    }

    Column {
        SectionTitle("Glyph Torch")
        Column(Modifier.alpha(if (ready) 1f else .42f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            GroupRow(first = true) {
                SwitchLine("Glyph torch", if (!ready) "No Glyph LED node found" else if (on) "On" else "Off", on, ready, Icons.Rounded.FlashlightOn) {
                    on = it
                    scope.launch { script("glyph_torch", "apply ${if (it) 1 else 0} $level $fill") }
                }
            }
            GroupRow {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Labels("Fill", "$fill%", Modifier.weight(1f))
                    ThinSlider(fill, 0, 100, ready, Modifier.width(130.dp), bar = false, onChange = { fill = it }, onDone = { apply() })
                }
                RedDotPill(red, ready, Modifier.align(Alignment.End)) {
                    red = !red
                    scope.launch { script("glyph_torch", "red ${if (red) 1 else 0} $level") }
                }
                GlyphFill(fill, on, red, ready) { next -> if (next != fill) { fill = next; apply() } }
            }
            GroupRow(last = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Labels("Brightness", "$level%", Modifier.weight(1f))
                    OutlinedButton({ level = (level - 10).coerceAtLeast(1); apply() }, enabled = ready && level > 1) {
                        Icon(Icons.Rounded.Remove, null, Modifier.size(18.dp)); Text("Lower")
                    }
                    OutlinedButton({ level = (level + 10).coerceAtMost(100); apply() }, enabled = ready && level < 100) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Text("Higher")
                    }
                }
                ThinSlider(level, 1, 100, ready, Modifier.fillMaxWidth(), bar = true, onChange = { level = it }, onDone = { apply() })
            }
        }
    }
}

private val Sweeps = listOf(
    Triple(0f, 4.5f,
        "M800,1496 L800,1500"),
    Triple(4.5f, 40.5f,
        "M799.3,1441.0 L799.4,1431.0 L799.3,1419.0 L799.2,1407.0 L799.2,1395.0 L799.2,1383.0 L799.2,1371.0 L799.2,1359.0 L799.2,1347.0 L799.2,1335.0 L799.2,1323.0 L799.2,1311.0 L799.2,1299.0 L799.3,1287.0 L799.6,1277.0 L799.6,1277.0"),
    Triple(40.5f, 50f,
        "M802.0,1185.9 L814.1,1185.4 L826.2,1184.8 L838.2,1183.8 L850.3,1182.4 L862.2,1180.7 L874.1,1178.5 L885.9,1176.1 L897.6,1173.3 L909.3,1170.1 L920.8,1166.6 L932.2,1162.6 L943.4,1158.4 L954.6,1153.8 L965.6,1149.1 L976.4,1143.9 L987.0,1138.4 L997.4,1132.5 L1007.7,1126.3 L1017.7,1119.9 L1027.6,1113.2 L1037.2,1106.2 L1046.6,1098.9 L1055.8,1091.3 L1064.7,1083.4 L1073.4,1075.3 L1081.9,1067.0 L1090.0,1058.3 L1098.0,1049.4 L1105.5,1040.1 L1111.6,1030.1 L1115.5,1018.9 L1116.8,1007.2 L1117.0,995.2 L1117.0,983.2 L1117.0,971.2 L1117.0,959.2 L1117.0,947.2 L1117.0,935.2 L1117.0,923.2 L1117.0,911.2 L1117.0,899.2 L1117.0,887.2 L1117.0,875.2 L1117.0,863.2 L1117.0,851.2 L1117.0,839.2 L1117.0,827.2 L1116.9,815.2 L1116.6,804.2 L1116.5,802.2"),
    Triple(40.5f, 50f,
        "M802.0,1185.9 L789.9,1185.7 L777.8,1185.0 L765.7,1184.1 L753.7,1182.9 L741.7,1181.2 L729.7,1179.4 L717.9,1177.0 L706.1,1174.2 L694.5,1171.1 L682.9,1167.7 L671.4,1164.0 L660.0,1159.9 L648.8,1155.5 L637.7,1150.6 L626.8,1145.6 L616.0,1140.2 L605.5,1134.4 L595.2,1128.2 L585.0,1121.8 L575.0,1115.2 L565.2,1108.2 L555.6,1101.0 L546.4,1093.4 L537.3,1085.5 L528.5,1077.3 L519.9,1069.1 L511.5,1060.4 L503.5,1051.5 L495.7,1042.2 L489.0,1032.1 L484.5,1020.7 L482.7,1008.6 L482.5,996.5 L482.7,984.5 L482.8,972.5 L482.8,960.5 L482.8,948.5 L482.8,936.5 L482.8,924.5 L482.8,912.5 L482.8,900.5 L482.8,888.5 L482.8,878.5 L482.8,878.5"),
    Triple(50f, 75f,
        "M482.8,878.5 L482.7,859.0 L482.6,847.0 L482.6,835.0 L482.7,823.0 L482.8,811.0 L482.8,799.0 L482.8,787.0 L482.6,775.0 L482.6,763.0 L482.8,751.0 L482.8,739.0 L482.8,727.0 L482.8,715.0 L482.8,703.0 L482.8,691.0 L482.8,679.0 L482.8,667.0 L482.8,655.0 L482.8,643.0 L482.8,631.0 L482.8,619.0 L482.8,607.0 L482.8,595.0 L482.7,582.9 L483.2,570.1 L485.5,557.0 L490.9,545.3 L498.6,535.0 L507.1,525.3 L515.9,515.9 L524.9,506.7 L533.7,498.4 L541.5,491.7 L549.6,484.9 L559.5,477.2 L569.4,469.6 L579.7,462.5 L590.2,455.7 L600.9,449.4 L611.6,443.2 L622.5,437.3 L633.6,431.9 L644.8,426.9 L656.2,422.4 L667.7,418.1 L679.2,414.2 L690.9,410.7 L702.6,407.5 L714.4,404.6 L726.3,402.1 L738.2,400.1 L750.2,398.4 L762.3,397.1 L774.3,396.0 L786.4,395.2 L798.5,394.9 L810.6,395.2 L822.7,395.8 L834.8,396.8 L846.8,398.0 L858.8,399.6 L870.7,401.7 L882.6,404.0 L894.4,406.6 L906.1,409.6 L917.7,413.2 L929.1,417.1 L940.4,421.1 L951.7,425.6 L962.8,430.4 L973.7,435.5 L984.4,441.0 L995.0,446.9 L1005.4,453.0 L1015.6,459.4 L1025.7,466.1 L1035.5,473.2 L1045.1,480.5 L1054.4,488.2 L1063.6,496.1 L1072.6,504.2 L1081.2,512.7 L1089.5,521.5 L1097.4,530.2 L1100.3,533.5"),
    Triple(75f, 87.5f,
        "M927.6,289.2 L934.1,281.6 L941.8,272.4 L949.4,263.1 L957.2,253.9 L965.0,244.9 L972.6,235.6 L980.2,226.3 L988.0,217.1 L995.9,208.1 L1003.6,198.9 L1011.3,189.6 L1019.0,180.4 L1026.7,171.2 L1034.2,161.9 L1042.0,152.8 L1049.8,143.6 L1057.5,134.4 L1064.4,125.9 L1065.7,124.3"),
    Triple(87.5f, 100f,
        "M637,160 L637,163.5 C637,122 604,89 562.5,89 C521,89 488,122 488,163.5 L488,300.5 C488,342 521,375 562.5,375 C604,375 637,342 637,300.5 L637,260"),
)

private fun sweepPaths() = Sweeps.map { Triple(it.first, it.second, path(it.third)) }

private fun path(d: String) = PathParser().parsePathString(d).toPath()

/** Three passes (wide halo, inner bloom, white core). Call in the 370x768 artwork space. */
private fun DrawScope.drawGlyphs(paths: List<Triple<Float, Float, Path>>, fill: Float, strength: Float) {
    if (strength <= 0f) return
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    val passes = listOf(
        Triple(56f, .45f, android.graphics.BlurMaskFilter(30f, android.graphics.BlurMaskFilter.Blur.NORMAL)),
        Triple(30f, .80f, android.graphics.BlurMaskFilter(11f, android.graphics.BlurMaskFilter.Blur.NORMAL)),
        Triple(17f, 1f, null)
    )
    val lit = paths.mapNotNull { (from, to, full) ->
        val n = ((fill - from) / (to - from)).coerceIn(0f, 1f)
        when (n) {
            0f -> null
            1f -> full.asAndroidPath()
            else -> Path().also { part ->
                val measure = PathMeasure().apply { setPath(full, false) }
                measure.getSegment(0f, measure.length * n, part, true)
            }.asAndroidPath()
        }
    }
    withTransform({ scale(.5f, .5f, Offset.Zero); translate(-431f, -31f) }) {
        passes.forEach { (width, alpha, blur) ->
            paint.strokeWidth = width
            paint.color = Color.White.copy(alpha = alpha * strength).toArgb()
            paint.maskFilter = blur
            lit.forEach { drawContext.canvas.nativeCanvas.drawPath(it, paint) }
        }
    }
}

@Composable
private fun RedDotPill(on: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val red = Color(0xFFFF2A2A)
    val knob by animateDpAsState(if (on) 12.dp else 2.dp, tween(150), label = "knob")
    Row(
        modifier.height(36.dp).clip(CircleShape).border(1.dp, c.secondaryContainer, CircleShape)
            .toggleable(on, enabled, Role.Switch) { onClick() }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(Modifier.size(10.dp)) {
            drawCircle(Brush.radialGradient(listOf(red.copy(alpha = .6f), Color.Transparent), radius = size.width), size.width)
            drawCircle(red)
        }
        Text("Red-dot indicator", fontSize = 13.sp)
        Box(Modifier.size(24.dp, 14.dp).clip(CircleShape).background(if (on) red else c.secondaryContainer)) {
            Box(Modifier.offset(x = knob, y = 2.dp).size(10.dp).clip(CircleShape).background(if (on) Color.White else c.onSurfaceVariant))
        }
    }
}

/** 4dp track; [bar] picks the upright handle (brightness), otherwise a small round knob (fill). */
@Composable
private fun ThinSlider(value: Int, min: Int, max: Int, enabled: Boolean, modifier: Modifier, bar: Boolean, onChange: (Int) -> Unit, onDone: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val active = if (bar) c.primary else c.onSurfaceVariant
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    fun at(x: Float, width: Int) = (min + (x / width).coerceIn(0f, 1f) * (max - min)).toInt()
    Canvas(
        modifier.height(28.dp).alpha(if (enabled) 1f else .38f)
            .pointerInput(enabled) { if (enabled) detectTapGestures { change(at(it.x, size.width)); done() } }
            .pointerInput(enabled) {
                if (enabled) detectHorizontalDragGestures(onDragEnd = { done() }) { e, _ -> change(at(e.position.x, size.width)) }
            }
    ) {
        val x = size.width * (value - min) / (max - min)
        val y = size.height / 2
        drawLine(c.secondaryContainer, Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), StrokeCap.Round)
        drawLine(active, Offset(0f, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
        if (bar) drawLine(active, Offset(x, y - 8.dp.toPx()), Offset(x, y + 8.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
        else drawCircle(c.onSurface, 7.dp.toPx(), Offset(x, y))
    }
}

/** Drag on the phone or the dotted arc to fill the lights in 5% steps. */
@Composable
private fun GlyphFill(fill: Int, on: Boolean, red: Boolean, enabled: Boolean, set: (Int) -> Unit) {
    val art = ImageBitmap.imageResource(R.drawable.glyph_off)
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val sweeps = remember { sweepPaths() }
    val shown by animateFloatAsState(fill.toFloat(), spring(stiffness = 140f), label = "fill")
    val arrows = remember { path("M-148 127l20-2 3 20M-148 688l20 2 3-20M-252 507h-28m9-9l-9 9 9 9") }
    val dashes = remember { path("M-27-52C-60-52-85-25-85 10V155C-85 190-60 216-27 216M-27 585C-60 585-85 615-85 650V772C-85 808-60 835-27 835M-10 147A321 321 0 0 0-10 657") }
    val dots = remember { path("M-128 125Q-328 407-128 690") }
    val current by rememberUpdatedState(fill)
    val update by rememberUpdatedState(set)
    fun snap(x: Float) = (Math.round(x / 5f) * 5).coerceIn(0, 100)

    Box(Modifier.fillMaxWidth().aspectRatio(950f / 905f)) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / 950f
            withTransform({ scale(s, s, Offset.Zero); translate(290f, 60f) }) {
                drawPath(dashes, ink, .12f, Stroke(3f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f))))
                drawPath(dots, ink, .12f, Stroke(7f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(.1f, 16f))))
                drawPath(arrows, ink, .14f, Stroke(5f, cap = StrokeCap.Round))
                drawContext.canvas.nativeCanvas.apply {
                    val paint = android.graphics.Paint().apply {
                        color = ink.copy(alpha = .14f).toArgb(); textSize = 23f; letterSpacing = .08f
                        textAlign = android.graphics.Paint.Align.CENTER; typeface = android.graphics.Typeface.MONOSPACE
                    }
                    save(); translate(-260f, 390f); rotate(-90f); drawText("DRAG TO FILL", 0f, 0f, paint); restore()
                }
                val edge = Path().apply { addRoundRect(RoundRect(18f, 18f, 352f, 750f, CornerRadius(42f))) }
                clipPath(edge) { drawImage(art, dstSize = IntSize(370, 768), alpha = .8f) }
                drawGlyphs(sweeps, shown, if (on) 1f else .85f)
                if (red) {
                    drawCircle(Color(0xFFFF2A2A), 22f, Offset(324f, 129f), .3f)
                    drawCircle(Color(0xFFFF2A2A), 10f, Offset(324f, 129f))
                }
            }
        }
        // Drag area covers the guide and phone; the right side stays free for scrolling
        if (enabled) Box(Modifier.fillMaxHeight().fillMaxWidth(.695f).pointerInput(Unit) {
            var startY = 0f
            var startFill = 0
            detectVerticalDragGestures(onDragStart = { startY = it.y; startFill = current }) { change, _ ->
                update(snap(startFill + (startY - change.position.y) / size.height * 100f))
            }
        })
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("0%\nMin", fontSize = 12.sp, textAlign = TextAlign.Center)
        Canvas(Modifier.weight(1f).aspectRatio(3f).pointerInput(enabled) {
            if (enabled) detectHorizontalDragGestures { change, _ ->
                update(snap((change.position.x / size.width * 300f - 20f) / 260f * 100f))
            }
        }) {
            val s = size.width / 300f
            withTransform({ scale(s, s, Offset.Zero) }) {
                drawPath(path("M20 42Q150 97 280 42"), muted, .8f, Stroke(4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(.1f, 11f))))
                val t = current / 100f
                val knob = Offset(20f + 260f * t, 42f + 110f * t * (1f - t))
                drawCircle(ink, 17f, knob, .18f)
                drawCircle(ink, 10f, knob)
            }
        }
        Text("100%\nMax", fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun OemSection(rooted: Boolean) {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(listOf("")) }
    LaunchedEffect(rooted) { if (rooted) state = script("oem_fix", "state").second }
    val flag = state.first()
    val removed = state.getOrNull(1) == "removed"
    val message = when {
        flag == "unsupported" -> "Needs Android 16 or newer"
        flag == "on" -> if (removed) "OEM unlock property removed" else "The property is still present"
        flag == "off" -> if (removed) "Off. Reboot to restore the property" else "Off"
        else -> "Checking…"
    }
    Column {
        SectionTitle("OEM unlock")
        GroupRow(first = true, last = true) {
            SwitchLine("Hide OEM unlock", message, flag == "on", flag == "on" || flag == "off", Icons.Rounded.Lock) {
                scope.launch { state = script("oem_fix", if (it) "on" else "off").second }
            }
        }
    }
}

/** Phone (1) drawn over the home banner; glyphs light while Nothing Touch is on. */
@Composable
fun SpacewarDevice(rooted: Boolean, modifier: Modifier = Modifier) {
    LaunchedEffect(rooted) { if (rooted) Touch.load("state") }
    val lit by animateFloatAsState(if (Touch.glow) 1f else 0f, tween(1000), label = "glyph")
    val sweeps = remember { sweepPaths() }
    Box(modifier.aspectRatio(370f / 768f)) {
        Image(painterResource(R.drawable.glyph_off), "Nothing Phone 1", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 370f
            withTransform({ scale(k, k, Offset.Zero) }) { drawGlyphs(sweeps, 100f, lit) }
        }
    }
}
