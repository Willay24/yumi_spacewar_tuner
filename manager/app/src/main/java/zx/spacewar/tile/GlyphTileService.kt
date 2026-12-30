package zx.spacewar.tile

import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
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
        val d = Dialog(this, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar)
        val c = d.context
        val accent = if (Build.VERSION.SDK_INT >= 31) c.getColor(android.R.color.system_accent1_200) else Color.WHITE
        val dp = c.resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(24), px(24), px(24), px(16))
        }
        val title = TextView(c).apply { textSize = 20f; gravity = Gravity.CENTER; text = "Glyph torch Strength\n$start%" }
        root.addView(title)
        root.addView(Cone(c, start, accent) { title.text = "Glyph torch Strength\n$it%"; change(it) },
            LinearLayout.LayoutParams(px(160), px(220)))
        val row = LinearLayout(c)
        fun button(label: String, click: () -> Unit) = row.addView(
            Button(c).apply { text = label; setOnClickListener { click() } },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        button("Turn off") { off(); d.dismiss() }
        button("Done") { d.dismiss() }
        root.addView(row, LinearLayout.LayoutParams(px(260), LinearLayout.LayoutParams.WRAP_CONTENT))
        d.setContentView(root)
        return d
    }
}

/** AOSP-style light cone: drag the bar up for brighter, down for dimmer. */
private class Cone(c: Context, var level: Int, val accent: Int, val change: (Int) -> Unit) : View(c) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val top = h * .08f
        val bottom = h * .9f
        val y = bottom - (bottom - top) * level / 100f
        val half = w * (.1f + .2f * level / 100f)
        val cone = Path().apply {
            moveTo(w / 2 - half, y); lineTo(w / 2 + half, y)
            lineTo(w * .56f, h); lineTo(w * .44f, h); close()
        }
        paint.shader = LinearGradient(0f, y, 0f, h, accent and 0x40FFFFFF, accent, Shader.TileMode.CLAMP)
        canvas.drawPath(cone, paint)
        paint.shader = null
        paint.color = accent
        val t = h * .012f
        canvas.drawRoundRect(w * .1f, y - t, w * .9f, y + t, t, t, paint)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN && e.action != MotionEvent.ACTION_MOVE) return true
        parent.requestDisallowInterceptTouchEvent(true)
        val next = ((height * .9f - e.y) / (height * .82f) * 100).toInt().coerceIn(1, 100)
        if (next != level) { level = next; invalidate(); change(next) }
        return true
    }
}
