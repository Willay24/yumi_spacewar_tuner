package zx.spacewar.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import zx.spacewar.R
import zx.spacewar.ui.util.BatteryLog
import zx.spacewar.ui.util.DrainCapture
import kotlin.concurrent.thread

/** Samples on screen and power events, plus every 30 s while awake. Holds no wake lock. */
class BatteryMonitorService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var screenOn = true

    private var lastLogged = 0L

    private val tick = object : Runnable {
        override fun run() {
            if (SystemClock.elapsedRealtime() - lastLogged >= 30_000) log()
            update()
            if (screenOn) handler.postDelayed(this, 5_000)
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            var plugged: Boolean? = null
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> { screenOn = true; capture(false) }
                Intent.ACTION_SCREEN_OFF -> { screenOn = false; capture(true) }
                Intent.ACTION_POWER_CONNECTED -> plugged = true
                Intent.ACTION_POWER_DISCONNECTED -> plugged = false
            }
            handler.removeCallbacks(tick)
            log(plugged)
            update()
            if (screenOn) handler.postDelayed(tick, 5_000)
        }
    }

    private fun log(plugged: Boolean? = null) {
        BatteryLog.record(this, screenOn, plugged = plugged)
        lastLogged = SystemClock.elapsedRealtime()
    }

    private fun capture(screenOff: Boolean) {
        val app = applicationContext
        thread { runCatching { if (screenOff) DrainCapture.start(app) else DrainCapture.finish(app) } }
    }

    private fun update() {
        getSystemService(NotificationManager::class.java).notify(ID, build())
    }

    private fun build(): Notification {
        val open = packageManager.getLaunchIntentForPackage(packageName)
            ?.let { PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE) }
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
        val live = BatteryLog.live(this)
            ?: return builder.setContentTitle(getString(R.string.batmon_title)).build()
        val now = BatteryLog.sample(this, screenOn)
        val window = BatteryLog.sinceCharge(
            BatteryLog.read(this) + listOfNotNull(now), prefs(this).getBoolean("full_only", false))
        val r = BatteryLog.analyse(window)
        val ma = kotlin.math.abs(live.milliAmps)
        val state = if (live.plugged) "Plugged in" else "Discharging"
        val title = "%d%% · %.0f°C · %s %.1f W · %d mA"
            .format(live.level, live.tempC, state, ma * live.volts / 1000, ma)
        fun rate(v: Float?) = v?.let { "%.2f".format(it) } ?: "—"
        fun share(part: Long) = if (r.offMs <= 0) "—" else "%.1f%%".format(part * 100f / r.offMs)
        val body = listOf(
            "Active drain: ${rate(r.activeRate)}%/h · idle drain: ${rate(r.idleRate)}%/h",
            "Screen on: ${span(r.onMs)} (${r.onDrop}%)",
            "Screen off: ${span(r.offMs)} (${r.offDrop}%)",
            "Deep sleep: ${span(r.deepSleepMs)} (${share(r.deepSleepMs)})",
            "Awake: ${span(r.offMs - r.deepSleepMs)} (${share(r.offMs - r.deepSleepMs)})",
        ).joinToString("\n")
        return builder.setContentTitle(title)
            .setContentText(body.substringBefore('\n'))
            .setStyle(Notification.BigTextStyle().bigText(body))
            .build()
    }

    private fun span(ms: Long): String {
        val s = ms / 1000
        return when {
            s >= 3600 -> "${s / 3600}h ${s / 60 % 60}m"
            s >= 60 -> "${s / 60}m ${s % 60}s"
            else -> "${s}s"
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        // A channel's importance is fixed once created, so the old MIN channel is replaced.
        manager.deleteNotificationChannel("battery_monitor")
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.batmon_title), NotificationManager.IMPORTANCE_LOW)
        )
        screenOn = getSystemService(PowerManager::class.java).isInteractive
        BatteryLog.trim(this)
        BatteryLog.record(this, screenOn, fresh = true)
        lastLogged = SystemClock.elapsedRealtime()
        val notification = build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID, notification)
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        handler.postDelayed(tick, 5_000)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        unregisterReceiver(receiver)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "battery_monitor_live"
        private const val ID = 7301
        private const val PREFS = "battery_monitor"

        fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        fun sync(context: Context) {
            val intent = Intent(context, BatteryMonitorService::class.java)
            if (prefs(context).getBoolean("enabled", false)) {
                runCatching { ContextCompat.startForegroundService(context, intent) }
            } else {
                context.stopService(intent)
            }
        }
    }
}

class BatteryBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) BatteryMonitorService.sync(context)
    }
}
