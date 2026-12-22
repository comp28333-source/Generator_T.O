package com.blik.generatorto

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate

object NotificationHelper {
    const val CHANNEL_TO = "gen_to_channel"
    const val CHANNEL_FUEL = "gen_fuel_channel"
    private const val NOTIF_ID_TO = 1001
    private const val NOTIF_ID_FUEL = 1002
    private const val NOTIF_ID_TEST = 1003
    private const val ALARM_REQ_CODE = 2001
    const val EXTRA_TARGET_TAB = "target_tab"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_TO) == null) {
            val chTo = NotificationChannel(
                CHANNEL_TO,
                "Нагадування про Т/О",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Сповіщення за 2 дні до Т/О, у день Т/О та при простроченні"
                enableVibration(true)
                enableLights(true)
                lightColor = Color.CYAN
            }
            nm.createNotificationChannel(chTo)
        }
        if (nm.getNotificationChannel(CHANNEL_FUEL) == null) {
            val chFuel = NotificationChannel(
                CHANNEL_FUEL,
                "Контроль залишку палива",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Сповіщення про швидке закінчення або вичерпання палива"
                enableVibration(true)
                enableLights(true)
                lightColor = Color.YELLOW
            }
            nm.createNotificationChannel(chFuel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!systemEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    fun schedulePeriodicCheck(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ToFuelAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val firstTrigger = System.currentTimeMillis() + 60_000L
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            firstTrigger,
            AlarmManager.INTERVAL_HALF_DAY,
            pi
        )
    }

    fun checkAndNotify(context: Context, force: Boolean = false): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val model = GenStorage.loadModel(context)
        val today = LocalDate.now()
        val todayIso = today.toString()
        var sentAny = false

        val hoursRes = GenCalc.computeHours(model, today)
        hoursRes.alert?.let { alert ->
            val key = "$todayIso:${alert.level}:${alert.title}"
            if (force || GenStorage.shouldSendToNotif(context, key)) {
                showShadeNotification(
                    context = context,
                    channelId = CHANNEL_TO,
                    notifId = NOTIF_ID_TO,
                    title = alert.title,
                    body = alert.body,
                    level = alert.level,
                    targetTab = "hours"
                )
                GenStorage.markToNotifSent(context, key)
                sentAny = true
            }
        }

        val fuelRes = GenCalc.computeFuel(model, today)
        fuelRes.alert?.let { alert ->
            val key = "$todayIso:${alert.level}:${alert.title}"
            if (force || GenStorage.shouldSendFuelNotif(context, key)) {
                showShadeNotification(
                    context = context,
                    channelId = CHANNEL_FUEL,
                    notifId = NOTIF_ID_FUEL,
                    title = alert.title,
                    body = alert.body,
                    level = alert.level,
                    targetTab = "fuel"
                )
                GenStorage.markFuelNotifSent(context, key)
                sentAny = true
            }
        }

        return sentAny
    }

    fun sendTestOrCurrentNotifications(context: Context) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val sent = checkAndNotify(context, force = true)
        if (!sent) {
            showShadeNotification(
                context = context,
                channelId = CHANNEL_TO,
                notifId = NOTIF_ID_TEST,
                title = "Генератор, Т.О",
                body = "Сповіщення активні. Ви отримаєте нагадування за 2 дні до Т/О, у день Т/О, при простроченні та при закінченні палива.",
                level = AlertLevel.SOON,
                targetTab = "hours"
            )
        }
    }

    private fun showShadeNotification(
        context: Context,
        channelId: String,
        notifId: Int,
        title: String,
        body: String,
        level: AlertLevel,
        targetTab: String
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_TAB, targetTab)
        }
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = when (level) {
            AlertLevel.SOON -> Color.parseColor("#38BDF8")
            AlertLevel.TODAY -> Color.parseColor("#F59E0B")
            AlertLevel.OVERDUE -> Color.parseColor("#EF4444")
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(accentColor)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(pi)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {}
    }
}

class ToFuelAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        NotificationHelper.checkAndNotify(context, force = false)
    }
}

class ToFuelBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        NotificationHelper.ensureChannels(context)
        NotificationHelper.schedulePeriodicCheck(context)
        NotificationHelper.checkAndNotify(context, force = false)
    }
}
