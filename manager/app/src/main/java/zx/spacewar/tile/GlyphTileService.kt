package zx.spacewar.tile

import android.app.Dialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import zx.spacewar.R
import zx.spacewar.ui.component.script

// Process-wide, so the last write still lands after the dialog or service is gone.
// Conflated: while dragging, only the newest value is written.
private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
private val writes = Channel<String>(Channel.CONFLATED).also { ch ->
    scope.launch { for (args in ch) script("glyph_torch", args) }
}

private class State(val on: Boolean, val level: Int, val fill: Int, val red: Boolean)

private suspend fun read(): State? {
    val s = script("glyph_torch", "state").second
    if (s.size < 5 || s[0] != "READY") return null
    return State(s[1] == "1", s[2].toIntOrNull() ?: 50, s[3].toIntOrNull() ?: 100, s[4] == "1")
}

class GlyphTileService : TileService() {
    override fun onStartListening() {
        scope.launch { val s = read(); show(s != null, s?.on == true, s?.level ?: 0) }
    }

    override fun onClick() {
        if (isLocked) unlockAndRun { open() } else open()
    }

    private fun open() {
        scope.launch {
            val s = read() ?: return@launch show(false, false, 0)
            val fill = if (s.fill == 0) 100 else s.fill
            var level = s.level
            fun apply(on: Int) {
                writes.trySend("apply $on $level $fill")
                show(true, on == 1, level)
            }
            apply(1)
            showDialog(dialog(level, { level = it; apply(1); if (s.red) redWith(it) }) { apply(0) })
        }
    }

    private fun redWith(level: Int) {
        scope.launch { script("glyph_torch", "red 1 $level") }
    }

    private fun show(ready: Boolean, on: Boolean, level: Int) {
        val t = qsTile ?: return
        t.state = when {
            !ready -> Tile.STATE_UNAVAILABLE
            on -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= 29) t.subtitle = if (!ready) "Unavailable" else if (on) "$level%" else "Off"
        t.updateTile()
    }

    private fun dialog(start: Int, change: (Int) -> Unit, off: () -> Unit): Dialog {
        val d = Dialog(this, R.style.GlyphDialog)
        val c = d.context
        val night = c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val fg = if (night) Color.WHITE else Color.BLACK
        val bg = if (night) Color.BLACK else Color.WHITE
        // The ROM's own palette, so the sheet is tinted like its QS panel
        val surface = if (Build.VERSION.SDK_INT >= 31)
            c.getColor(if (night) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50) else bg
        val dp = c.resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()

        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(24), px(24), px(24), px(20))
        }
        root.addView(TextView(c).apply { text = "Glyph Torch Strength"; textSize = 24f; setTextColor(fg); gravity = Gravity.CENTER })
        root.addView(Cone(c, start, fg, change), LinearLayout.LayoutParams(px(270), px(291)))

        fun pill(label: String, filled: Boolean, click: () -> Unit) = TextView(c).apply {
            text = label
            textSize = 16f
            setTextColor(if (filled) bg else fg)
            setPadding(px(20), px(11), px(20), px(11))
            background = GradientDrawable().apply {
                cornerRadius = px(50).toFloat()
                if (filled) setColor(fg) else setStroke(px(1), fg and 0x99FFFFFF.toInt())
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { click() }
        }
        val row = FrameLayout(c)
        val wrap = FrameLayout.LayoutParams.WRAP_CONTENT
        row.addView(pill("Turn off", false) { off(); d.dismiss() }, FrameLayout.LayoutParams(wrap, wrap, Gravity.START))
        row.addView(pill("Done", true) { d.dismiss() }, FrameLayout.LayoutParams(wrap, wrap, Gravity.END))
        root.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        d.setContentView(root)

        d.window?.let { w ->
            // Frosted sheet where the ROM allows window blur, near opaque where it does not
            val blur = Build.VERSION.SDK_INT >= 31 &&
                c.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
            w.setBackgroundDrawable(GradientDrawable().apply {
                cornerRadius = px(32).toFloat()
                setColor((surface and 0x00FFFFFF) or ((if (blur) 0x99 else 0xF2) shl 24))
            })
            if (blur && Build.VERSION.SDK_INT >= 31) w.setBackgroundBlurRadius(px(48))
            w.setLayout(minOf(px(360), c.resources.displayMetrics.widthPixels - px(32)), WindowManager.LayoutParams.WRAP_CONTENT)
        }
        return d
    }
}

/** Light cone with level marks over a Phone (1). Drawn in the mockup's 1024px coordinates. */
private class Cone(c: Context, var level: Int, val fg: Int, val change: (Int) -> Unit) : View(c) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val beam = Path().apply {
        moveTo(361f, 200f); lineTo(661f, 200f); lineTo(553f, 638f)
        quadTo(544f, 670f, 511f, 670f); quadTo(478f, 670f, 469f, 638f); close()
    }
    private val phone = Path().apply {
        addRoundRect(465f, 704f, 559f, 881f, 14f, 14f, Path.Direction.CW)
        moveTo(522f, 744f); lineTo(539f, 724f)
        moveTo(540f, 772f); quadTo(512f, 746f, 483f, 774f); lineTo(483f, 819f)
        quadTo(512f, 848f, 541f, 819f); lineTo(541f, 797f)
        moveTo(512f, 845f); lineTo(512f, 864f)
    }
    private val glow = BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL)

    private fun tint(alpha: Int) = (fg and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
    private fun scale() = width / 640f

    override fun onDraw(canvas: Canvas) {
        canvas.scale(scale(), scale())
        canvas.translate(-191f, -200f)

        // Beam: brighter as the level rises, fading out at the top
        paint.style = Paint.Style.FILL
        paint.color = fg
        paint.shader = LinearGradient(0f, 200f, 0f, 670f,
            intArrayOf(tint(0), tint(40 + level), tint(90 + level * 3 / 2)), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
        paint.maskFilter = glow
        canvas.drawPath(beam, paint)
        paint.shader = null
        paint.maskFilter = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 14f
        for ((mark, half) in listOf(100 to 98f, 80 to 83f, 60 to 66f, 40 to 49f, 20 to 33f)) {
            val y = 653f - mark * 3.5f
            if (kotlin.math.abs(mark - level) < 7) continue
            paint.color = tint(if (mark <= level) 255 - mark else 80)
            canvas.drawLine(511f - half + 7f, y, 511f + half - 7f, y, paint)
        }
        val y = 653f - level * 3.5f
        paint.color = fg
        canvas.drawLine(340f, y, 683f, y, paint)

        paint.style = Paint.Style.FILL
        paint.textSize = 50f
        canvas.drawText("$level%", 722f, y + 17f, paint)
        canvas.drawCircle(487f, 726f, 8f, paint)
        canvas.drawCircle(487f, 745f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f
        canvas.drawPath(phone, paint)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN && e.action != MotionEvent.ACTION_MOVE) return true
        parent.requestDisallowInterceptTouchEvent(true)
        val next = ((653f - (e.y / scale() + 200f)) / 3.5f).toInt().coerceIn(1, 100)
        if (next != level) { level = next; invalidate(); change(next) }
        return true
    }
}
