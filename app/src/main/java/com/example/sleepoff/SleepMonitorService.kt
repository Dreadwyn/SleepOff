package com.example.sleepoff

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Foreground service with:
 * - Native chronometer countdown notification + HyperOS Focus/Dynamic Island extras
 * - Lightweight accelerometer stillness detector for Auto-sleep mode
 * - Optional media volume fade-out during the final minute
 */
class SleepMonitorService : Service(), SensorEventListener {

    private val handler = Handler(Looper.getMainLooper())
    private var sensorManager: SensorManager? = null
    private var accel: Sensor? = null

    private var activeMode = SleepScheduler.MODE_TIMER
    private var plannedAt = 0L
    private var lastMotionTime = 0L
    private var prevMag = 9.81f
    private var warnShown = false
    private var fadeSteps = 0

    private val checkLoop = object : Runnable {
        override fun run() {
            val prefs = getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("active", false)) {
                stopSelf()
                return
            }
            val now = System.currentTimeMillis()
            if (activeMode == SleepScheduler.MODE_TIMER) {
                if (plannedAt > 0L && prefs.getBoolean("fade_volume", false)) {
                    val rem = plannedAt - now
                    if (rem in 1000L..60_000L && fadeSteps < 4) {
                        stepVolumeDown()
                        fadeSteps++
                    }
                }
                handler.postDelayed(this, 10_000L)
            } else {
                // Auto-sleep mode: requires BOTH no touch AND phone stillness for idleMinutes
                val target = AppTarget.fromId(prefs.getString("target", AppTarget.ALL.id))
                val idleMins = prefs.getInt("auto_mins", 10).coerceIn(2, 120)
                val idleMs = idleMins * 60_000L
                val fgPkg = SleepAccessibilityService.currentPackage
                val inTarget = target.matches(fgPkg)

                val lastActivity = maxOf(SleepAccessibilityService.lastTouchTime, lastMotionTime)
                val idleElapsed = (now - lastActivity).coerceAtLeast(0L)

                prefs.edit().putLong("idle_elapsed_ms", idleElapsed).apply()

                if (inTarget && idleElapsed >= idleMs) {
                    SleepScheduler.executeSleep(this@SleepMonitorService)
                    stopSelf()
                    return
                }
                if (inTarget && prefs.getBoolean("warn_enabled", true) && !warnShown &&
                    idleElapsed >= (idleMs - 30_000L).coerceAtLeast(5_000L)
                ) {
                    warnShown = true
                    showWarningNotification()
                }
                handler.postDelayed(this, 5_000L)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        lastMotionTime = System.currentTimeMillis()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        activeMode = intent?.getIntExtra(EXTRA_MODE, prefs.getInt("active_mode", SleepScheduler.MODE_TIMER))
            ?: SleepScheduler.MODE_TIMER
        plannedAt = intent?.getLongExtra(EXTRA_PLANNED, prefs.getLong("planned", 0L)) ?: 0L
        warnShown = false
        fadeSteps = 0

        ensureChannels()
        val notif = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (_: Exception) {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_ID, notif)
        }

        sensorManager?.unregisterListener(this)
        if (activeMode == SleepScheduler.MODE_AUTO && accel != null) {
            lastMotionTime = System.currentTimeMillis()
            sensorManager?.registerListener(this, accel, SensorManager.SENSOR_DELAY_NORMAL)
        }

        handler.removeCallbacks(checkLoop)
        handler.postDelayed(checkLoop, 3_000L)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(checkLoop)
        sensorManager?.unregisterListener(this)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID)
        nm.cancel(WARN_NOTIF_ID)
        super.onDestroy()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val mag = sqrt(x * x + y * y + z * z)
        val delta = abs(mag - prevMag)
        prevMag = mag

        val sens = getSharedPreferences("sleepoff", Context.MODE_PRIVATE).getInt("sens", 1)
        val threshold = when (sens) {
            0 -> 0.55f // strict (tiny movement resets idle)
            2 -> 1.45f // relaxed (ignores small bed shifts)
            else -> 0.90f // balanced
        }
        if (delta > threshold) {
            lastMotionTime = System.currentTimeMillis()
            warnShown = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    private fun stepVolumeDown() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (cur > 0) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, (cur - 1).coerceAtLeast(0), 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun ensureChannels() {
        val prefs = getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        val lang = prefs.getString("lang", Strings.defaultLang()) ?: Strings.LANG_RU
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, Strings.notifChannel(lang), NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(WARN_CHANNEL_ID, Strings.notifWarnTitle(lang), NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
            }
        )
    }

    private fun buildNotification(): Notification {
        val prefs = getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        val lang = prefs.getString("lang", Strings.defaultLang()) ?: Strings.LANG_RU
        val accent = AppTheme.fromId(prefs.getString("theme", AppTheme.MOON_SLATE.id)).accent

        val openApp = PendingIntent.getActivity(
            this, 20, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val plus5Pi = PendingIntent.getBroadcast(
            this, 21, Intent(this, SleepReceiver::class.java).setAction(SleepScheduler.ACTION_EXTEND_5),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPi = PendingIntent.getBroadcast(
            this, 22, Intent(this, SleepReceiver::class.java).setAction(SleepScheduler.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val lockNowPi = PendingIntent.getBroadcast(
            this, 23, Intent(this, SleepReceiver::class.java).setAction(SleepScheduler.ACTION_SLEEP_NOW),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setColor(accent)

        val tickerText: String
        if (activeMode == SleepScheduler.MODE_TIMER && plannedAt > System.currentTimeMillis()) {
            val endClock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(plannedAt))
            tickerText = endClock
            builder.setContentTitle(Strings.notifTitleTimer(lang))
                .setContentText(Strings.notifSubTimer(endClock, lang))
                .setWhen(plannedAt)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(Notification.Action.Builder(null, Strings.notifPlus5(lang), plus5Pi).build())
        } else {
            val mins = prefs.getInt("auto_mins", 10)
            tickerText = "${mins}m"
            builder.setContentTitle(Strings.notifTitleAuto(lang))
                .setContentText(Strings.notifSubAuto(mins, lang))
                .setUsesChronometer(true)
                .setWhen(System.currentTimeMillis())
                .addAction(Notification.Action.Builder(null, Strings.notifAwake(lang), plus5Pi).build())
        }
        builder.addAction(Notification.Action.Builder(null, Strings.notifStop(lang), stopPi).build())
        builder.addAction(Notification.Action.Builder(null, Strings.notifLockNow(lang), lockNowPi).build())

        // HyperOS Focus Notification / Dynamic Island metadata
        val extras = Bundle().apply {
            putBoolean("miui.focus.enable", true)
            putString(
                "miui.focus.param",
                "{\"param_v2\":{\"protocol\":1,\"business\":\"sleepoff\",\"ticker\":\"$tickerText\",\"baseInfo\":{\"type\":1,\"title\":\"SleepOff\",\"content\":\"$tickerText\"}}}"
            )
            putBoolean("android.requestPromotedOngoing", true)
        }
        builder.addExtras(extras)
        return builder.build()
    }

    private fun showWarningNotification() {
        val prefs = getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        val lang = prefs.getString("lang", Strings.defaultLang()) ?: Strings.LANG_RU
        SleepScheduler.gentleVibrate(this)

        val awakePi = PendingIntent.getBroadcast(
            this, 30, Intent(this, SleepReceiver::class.java).setAction(SleepScheduler.ACTION_AWAKE_10),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = Notification.Builder(this, WARN_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(Strings.notifWarnTitle(lang))
            .setContentText(Strings.notifWarnBody(lang))
            .setAutoCancel(true)
            .addAction(Notification.Action.Builder(null, Strings.notifAwake(lang), awakePi).build())
            .build()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(WARN_NOTIF_ID, notif)
    }

    companion object {
        private const val CHANNEL_ID = "sleepoff_monitor"
        private const val WARN_CHANNEL_ID = "sleepoff_warn"
        private const val NOTIF_ID = 5201
        const val WARN_NOTIF_ID = 5202
        private const val EXTRA_MODE = "mode"
        private const val EXTRA_PLANNED = "planned"

        fun start(context: Context, mode: Int, plannedAt: Long) {
            val i = Intent(context, SleepMonitorService::class.java)
                .putExtra(EXTRA_MODE, mode)
                .putExtra(EXTRA_PLANNED, plannedAt)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(i)
                else context.startService(i)
            } catch (_: Exception) {
                try { context.startService(i) } catch (_: Exception) {}
            }
        }

        fun stop(context: Context) {
            try { context.stopService(Intent(context, SleepMonitorService::class.java)) } catch (_: Exception) {}
        }
    }
}
