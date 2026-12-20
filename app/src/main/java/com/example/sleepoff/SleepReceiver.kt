package com.example.sleepoff

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SleepReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        when (intent.action) {
            SleepScheduler.ACTION_EXTEND_5 -> {
                nm.cancel(SleepMonitorService.WARN_NOTIF_ID)
                SleepScheduler.extendByMinutes(app, 5)
            }
            SleepScheduler.ACTION_AWAKE_10 -> {
                nm.cancel(SleepMonitorService.WARN_NOTIF_ID)
                SleepScheduler.extendByMinutes(app, 10)
            }
            SleepScheduler.ACTION_STOP -> {
                nm.cancel(SleepMonitorService.WARN_NOTIF_ID)
                SleepScheduler.stopAll(app)
            }
            SleepScheduler.ACTION_WARN -> {
                SleepScheduler.gentleVibrate(app)
                val lang = app.getSharedPreferences("sleepoff", Context.MODE_PRIVATE)
                    .getString("lang", Strings.defaultLang()) ?: Strings.LANG_RU
                val chId = "sleepoff_warn"
                nm.createNotificationChannel(
                    NotificationChannel(chId, Strings.notifWarnTitle(lang), NotificationManager.IMPORTANCE_HIGH)
                )
                val awakePi = PendingIntent.getBroadcast(
                    app, 31, Intent(app, SleepReceiver::class.java).setAction(SleepScheduler.ACTION_AWAKE_10),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val n = Notification.Builder(app, chId)
                    .setSmallIcon(R.drawable.ic_stat_moon)
                    .setContentTitle(Strings.notifWarnTitle(lang))
                    .setContentText(Strings.notifWarnBody(lang))
                    .setAutoCancel(true)
                    .addAction(Notification.Action.Builder(null, Strings.notifAwake(lang), awakePi).build())
                    .build()
                nm.notify(SleepMonitorService.WARN_NOTIF_ID, n)
            }
            else -> {
                nm.cancel(SleepMonitorService.WARN_NOTIF_ID)
                SleepScheduler.executeSleep(app)
            }
        }
    }
}
