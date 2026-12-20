package com.example.sleepoff

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.KeyEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SleepScheduler {

    const val MODE_TIMER = 0
    const val MODE_AUTO = 1

    const val ACTION_SLEEP_NOW = "com.example.sleepoff.ACTION_SLEEP_NOW"
    const val ACTION_WARN = "com.example.sleepoff.ACTION_WARN"
    const val ACTION_EXTEND_5 = "com.example.sleepoff.ACTION_EXTEND_5"
    const val ACTION_AWAKE_10 = "com.example.sleepoff.ACTION_AWAKE_10"
    const val ACTION_STOP = "com.example.sleepoff.ACTION_STOP"

    private const val REQ_SLEEP = 10
    private const val REQ_SHOW = 11
    private const val REQ_WARN = 12

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(ComponentName(context, SleepDeviceAdmin::class.java))
    }

    fun canLockScreen(context: Context): Boolean =
        SleepAccessibilityService.isEnabled(context) || isDeviceAdminActive(context)

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= 31) {
            val i = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
        }
    }

    fun startTimer(context: Context, durationMin: Int): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) return false
        val now = System.currentTimeMillis()
        val at = now + durationMin * 60_000L
        return scheduleAt(context, at, at - now)
    }

    fun scheduleAt(context: Context, at: Long, total: Long): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) return false

        val show = PendingIntent.getActivity(
            context, REQ_SHOW, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), sleepPendingIntent(context))

        val prefs = context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("active", true)
            .putInt("active_mode", MODE_TIMER)
            .putLong("planned", at)
            .putLong("total", total.coerceAtLeast(1000L))
            .putBoolean("warn_shown", false)
            .apply()

        cancelWarning(context)
        val warnAt = at - 60_000L
        if (prefs.getBoolean("warn_enabled", true) && warnAt > System.currentTimeMillis() + 5_000L) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, warnAt, warnPendingIntent(context))
            } catch (_: Exception) {
            }
        }

        SleepMonitorService.start(context, MODE_TIMER, at)
        return true
    }

    fun startAutoSleep(context: Context) {
        val prefs = context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        SleepAccessibilityService.lastTouchTime = now
        prefs.edit()
            .putBoolean("active", true)
            .putInt("active_mode", MODE_AUTO)
            .putLong("planned", 0L)
            .putLong("auto_started_at", now)
            .putBoolean("warn_shown", false)
            .apply()
        SleepMonitorService.start(context, MODE_AUTO, 0L)
    }

    fun extendByMinutes(context: Context, deltaMin: Int): Boolean {
        val prefs = context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        val active = prefs.getBoolean("active", false)
        if (!active) return false
        val activeMode = prefs.getInt("active_mode", MODE_TIMER)
        if (activeMode == MODE_AUTO) {
            // Reset idle timer by pretending user interacted now
            SleepAccessibilityService.lastTouchTime = System.currentTimeMillis() + deltaMin * 60_000L
            prefs.edit().putBoolean("warn_shown", false).apply()
            SleepMonitorService.start(context, MODE_AUTO, 0L)
            return true
        }
        val planned = prefs.getLong("planned", 0L)
        val now = System.currentTimeMillis()
        if (planned <= now) return false
        val newAt = (planned + deltaMin * 60_000L).coerceAtLeast(now + 15_000L)
        val total = (prefs.getLong("total", newAt - now) + deltaMin * 60_000L).coerceAtLeast(newAt - now)
        return scheduleAt(context, newAt, total)
    }

    fun stopAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(sleepPendingIntent(context))
        cancelWarning(context)
        context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("active", false)
            .putLong("planned", 0L)
            .putBoolean("warn_shown", false)
            .apply()
        SleepMonitorService.stop(context)
    }

    fun cancelWarning(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(warnPendingIntent(context))
    }

    /** Executes pause media -> optional Home -> lock screen. */
    fun executeSleep(context: Context): Boolean {
        val prefs = context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        val doPause = prefs.getBoolean("pause_media", true)
        val doHome = prefs.getBoolean("go_home", true)
        val target = AppTarget.fromId(prefs.getString("target", AppTarget.ALL.id))
        val mode = prefs.getInt("active_mode", MODE_TIMER)

        stopAll(context)

        if (doPause) pauseMedia(context)
        if (doHome) SleepAccessibilityService.instance?.goHome()

        var locked = SleepAccessibilityService.instance?.lockScreen() == true
        if (!locked && isDeviceAdminActive(context)) {
            locked = try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                dpm.lockNow()
                true
            } catch (_: Exception) {
                false
            }
        }
        recordHistory(context, target, mode, locked)
        val lang = prefs.getString("lang", Strings.defaultLang()) ?: Strings.LANG_RU
        prefs.edit().putString("last", if (locked) Strings.msgSlept(lang) else Strings.msgLockFailed(lang)).apply()
        return locked
    }

    fun pauseMedia(context: Context) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))
        } catch (_: Exception) {
        }
    }

    fun gentleVibrate(context: Context) {
        try {
            val pattern = longArrayOf(0, 100, 100, 100)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                @Suppress("DEPRECATION")
                v.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        } catch (_: Exception) {
        }
    }

    fun recordHistory(context: Context, target: AppTarget, mode: Int, ok: Boolean) {
        val prefs = context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
        val lang = prefs.getString("lang", Strings.defaultLang()) ?: Strings.LANG_RU
        val stamp = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date())
        val mName = if (mode == MODE_AUTO) Strings.tabAuto(lang) else Strings.tabTimer(lang)
        val status = if (ok) (if (lang == Strings.LANG_EN) "Locked" else "Выключен")
        else (if (lang == Strings.LANG_EN) "Failed" else "Ошибка")
        val entry = "$stamp · $mName · ${Strings.targetName(target, lang)} · $status"
        val prev = prefs.getString("history", "") ?: ""
        val items = prev.split("\n").filter { it.isNotBlank() }.toMutableList()
        items.add(0, entry)
        prefs.edit().putString("history", items.take(8).joinToString("\n")).apply()
    }

    fun getHistory(context: Context): List<String> {
        val raw = context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
            .getString("history", "") ?: ""
        return raw.split("\n").filter { it.isNotBlank() }
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
            .edit().putString("history", "").apply()
    }

    private fun sleepPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SleepReceiver::class.java).setAction(ACTION_SLEEP_NOW)
        return PendingIntent.getBroadcast(
            context, REQ_SLEEP, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun warnPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SleepReceiver::class.java).setAction(ACTION_WARN)
        return PendingIntent.getBroadcast(
            context, REQ_WARN, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
