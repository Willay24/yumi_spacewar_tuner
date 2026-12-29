// Added by the Spacewar Tuner fork: Nothing Touch, Glyph torch and OEM unlock
package zx.azenith.ui.component

import android.net.Uri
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
import zx.azenith.R

private var glyphLit by mutableStateOf(false)

private val lock = Mutex() // one hardware write at a time, in tap order

private suspend fun script(name: String, args: String): Pair<Boolean, List<String>> = lock.withLock {
    withContext(Dispatchers.IO) {
        val r = Shell.cmd("sh /data/adb/modules/AZenith/scripts/$name.sh $args").exec()
        r.isSuccess to r.out.joinToString(" ").trim().split(Regex("\\s+"))
    }
}

@Composable
fun SpacewarSections() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NothingTouchCard()
        GlyphCard()
        OemCard()
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun NothingTouchCard() {
    val scope = rememberCoroutineScope()
    // order matches touch.sh: on glove charger edge game deadzone slop retap
    var v by remember { mutableStateOf(List(8) { 0 }) }
    var linked by remember { mutableStateOf(false) }
    var extras by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Tap Scan to check your kernel") }
    suspend fun load(action: String) {
        val out = script("touch", action).second
        linked = out.firstOrNull() == "LINKED"
        if (linked) {
            extras = out.getOrNull(1) == "1"
            v = List(8) { out.getOrNull(it + 2)?.toIntOrNull() ?: 0 }
            status = "Nothing Touch nodes detected"
        } else if (action == "scan") status = "Not supported by this kernel"
    }
    LaunchedEffect(linked, v) { if (linked) glyphLit = v[0] == 1 }
    fun set(i: Int, value: Int) {
        val before = v
        v = v.toMutableList().also { it[i] = value }
        val args = v.joinToString(" ")
        scope.launch {
            if (!script("touch", "apply $args").first) { v = before; status = "Could not apply settings" }
        }
    }
    LaunchedEffect(Unit) { load("state") }

    @Composable
    fun choice(label: String, i: Int, items: List<Pair<String, Int>>) {
        Text(label)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (name, value) -> FilterChip(v[i] == value, { set(i, value) }, { Text(name) }) }
        }
    }

    Section("Nothing Touch") {
        Text(status, style = MaterialTheme.typography.bodySmall)
        if (!linked) Button({ scope.launch { load("scan") } }) { Text("Scan node") }
        else {
            Toggle("Enable Nothing Touch", v[0] == 1) { set(0, if (it) 1 else 0) }
            Toggle("Glove mode", v[1] == 1) { set(1, if (it) 1 else 0) }
            Toggle("Force charger noise filter", v[2] == 1) { set(2, if (it) 1 else 0) }
            choice("Edge rejection", 3, listOf("Off" to 0, "USB right" to 1, "USB left" to 2))
            if (extras) {
                Toggle("Game mode", v[4] == 1) { set(4, if (it) 1 else 0) }
                choice("Side mistouch guard", 5, listOf("Off" to 0, "Low" to 15, "Mid" to 30, "High" to 50))
                choice("Tap stabiliser", 6, listOf("Off" to 0, "Low" to 6, "Mid" to 12, "High" to 20))
                choice("Ghost tap filter", 7, listOf("Off" to 0, "25 ms" to 25, "40 ms" to 40, "60 ms" to 60))
            }
        }
    }
}

@Composable
private fun GlyphCard() {
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(false) }
    var on by remember { mutableStateOf(false) }
    var red by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(50f) }
    var fill by remember { mutableFloatStateOf(100f) }
    fun apply() {
        val args = "${level.toInt()} ${fill.toInt()}"
        val lit = on
        val dot = red
        scope.launch {
            script("glyph_torch", if (lit) "apply 1 $args" else "save $args")
            if (dot) script("glyph_torch", "red 1 ${level.toInt()}")
        }
    }
    LaunchedEffect(Unit) {
        val s = script("glyph_torch", "state").second
        ready = s.size >= 5 && s[0] == "READY"
        if (ready) {
            on = s[1] == "1"; level = s[2].toFloat(); fill = s[3].toFloat(); red = s[4] == "1"
        }
    }

    Section("Glyph Torch") {
        if (!ready) { Text("No Glyph LED node found"); return@Section }
        Toggle("Glyph torch", on) {
            on = it
            scope.launch { script("glyph_torch", "apply ${if (it) 1 else 0} ${level.toInt()} ${fill.toInt()}") }
        }
        // Drag up or down on the phone to fill the lights from the bottom
        Box(
            Modifier.align(Alignment.CenterHorizontally).height(320.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { apply() }) { change, _ ->
                        fill = ((1f - change.position.y / size.height) * 100f).coerceIn(0f, 100f)
                    }
                }
        ) {
            Image(painterResource(R.drawable.glyph_off), null, Modifier.fillMaxHeight(), contentScale = ContentScale.FillHeight)
            Image(
                painterResource(R.drawable.glyph_on), "Glyph fill", contentScale = ContentScale.FillHeight,
                modifier = Modifier.fillMaxHeight().drawWithContent {
                    clipRect(top = size.height * (1f - fill / 100f)) { this@drawWithContent.drawContent() }
                }
            )
        }
        Text("Fill ${fill.toInt()}%")
        Slider(fill, { fill = it }, valueRange = 0f..100f, onValueChangeFinished = { apply() })
        Text("Brightness ${level.toInt()}%")
        Slider(level, { level = it }, valueRange = 1f..100f, onValueChangeFinished = { apply() })
        Toggle("Red-dot indicator", red) {
            red = it
            scope.launch { script("glyph_torch", "red ${if (it) 1 else 0} ${level.toInt()}") }
        }
    }
}

@Composable
private fun OemCard() {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(listOf("")) }
    LaunchedEffect(Unit) { state = script("oem_fix", "state").second }
    Section("OEM unlock") {
        when (state.first()) {
            "on", "off" -> {
                Toggle("Hide OEM unlock", state.first() == "on") {
                    scope.launch { state = script("oem_fix", if (it) "on" else "off").second }
                }
                Text("Property ${state.getOrElse(1) { "unknown" }}. Turning off needs a reboot.", style = MaterialTheme.typography.bodySmall)
            }
            "unsupported" -> Text("Needs Android 16 or newer")
            else -> Text("Checking…")
        }
    }
}

/** Header image with the Phone (1) in the middle; its glyphs light while Nothing Touch is on. */
@Composable
fun SpacewarBanner() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun saved() = context.filesDir.listFiles()?.firstOrNull { it.name.startsWith("sw_banner_") }
    var file by remember { mutableStateOf(saved()) }
    val loader = remember {
        ImageLoader.Builder(context).components { add(ImageDecoderDecoder.Factory()) }.build()
    }
    // A private copy survives reboots and keeps GIF animation; a new name defeats the image cache
    fun store(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            withContext(Dispatchers.IO) {
                val tmp = File(context.filesDir, "banner.tmp")
                val ok = runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                }.isSuccess
                if (ok) {
                    saved()?.delete()
                    tmp.renameTo(File(context.filesDir, "sw_banner_${System.currentTimeMillis()}"))
                }
            }
            file = saved()
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), ::store)
    LaunchedEffect(Unit) {
        val s = script("touch", "state").second
        glyphLit = s.firstOrNull() == "LINKED" && s.getOrNull(2) == "1"
    }
    val lit by animateFloatAsState(if (glyphLit) 1f else 0f, tween(1000), label = "glyph")

    Card(Modifier.fillMaxWidth().height(220.dp), shape = MaterialTheme.shapes.extraLarge) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            file?.let {
                AsyncImage(it, null, loader, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.height(190.dp)) {
                Image(painterResource(R.drawable.glyph_off), "Nothing Phone 1", Modifier.fillMaxHeight(), contentScale = ContentScale.FillHeight)
                Image(painterResource(R.drawable.glyph_on), null, Modifier.fillMaxHeight().alpha(lit), contentScale = ContentScale.FillHeight)
            }
            Row(Modifier.align(Alignment.BottomEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (file != null) FilledTonalButton({ file?.delete(); file = null }) { Text("Reset") }
                FilledTonalButton({
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("Background") }
            }
        }
    }
}
