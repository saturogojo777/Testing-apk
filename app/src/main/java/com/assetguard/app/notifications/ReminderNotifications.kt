package com.assetguard.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.assetguard.app.MainActivity
import com.assetguard.app.R
import com.assetguard.app.data.local.Reminder
import com.assetguard.app.util.DueWarrantyReminder

/**
 * Local notification posting for warranty reminders. Notifications are only
 * posted when the master switch is on and (Android 13+) the contextual
 * POST_NOTIFICATIONS permission has been granted. All tap actions use
 * FLAG_IMMUTABLE pending intents (Android 12+ requirement). No exact alarms.
 */
object ReminderNotifications {

    const val POST_NOTIFICATIONS_PERMISSION = "android.permission.POST_NOTIFICATIONS"
    const val EXTRA_ASSET_ID = "assetguard_asset_id"

    private const val CHANNEL_ID = "warranty_reminders"
    private const val CHANNEL_NAME = "Warranty reminders"
    private const val TEST_NOTIFICATION_ID = 7919

    fun areNotificationsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            POST_NOTIFICATIONS_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    /** True on Android 13+ before the user has been asked in context. */
    fun needsPermissionRequest(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !areNotificationsAllowed(context)

    fun ensureChannel(context: Context) {
        val manager = notificationManager(context) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Local warranty expiry reminders checked once a day"
        }
        manager.createNotificationChannel(channel)
    }

    /** Posts one due warranty notification. Returns false when not allowed. */
    fun postDueWarranty(context: Context, due: DueWarrantyReminder): Boolean {
        if (!areNotificationsAllowed(context)) return false
        ensureChannel(context)
        val notification = baseBuilder(context, due.assetId, due.key)
            .setContentTitle(due.title)
            .setContentText(due.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(due.body))
            .build()
        notificationManager(context)?.notify(stableNotificationId(due.key), notification)
        return true
    }

    /** Posts one due manual reminder notification. */
    fun postManualReminder(context: Context, reminder: Reminder, assetName: String): Boolean {
        if (!areNotificationsAllowed(context)) return false
        ensureChannel(context)
        val title = reminder.title.ifBlank { "Reminder" }
        val body = "Due now for $assetName."
        val key = "manual:${reminder.id}:${reminder.dueAt}"
        val notification = baseBuilder(context, reminder.assetId, key)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .build()
        notificationManager(context)?.notify(stableNotificationId(key), notification)
        return true
    }

    /** Posts the S-SET-06 test notification. Returns false when not allowed. */
    fun postTest(context: Context): Boolean {
        if (!areNotificationsAllowed(context)) return false
        ensureChannel(context)
        val notification = baseBuilder(context, 0L, "test")
            .setContentTitle("AssetGuard test notification")
            .setContentText("Local notifications are working on this device.")
            .build()
        notificationManager(context)?.notify(TEST_NOTIFICATION_ID, notification)
        return true
    }

    private fun baseBuilder(
        context: Context,
        assetId: Long,
        pendingKey: String
    ): NotificationCompat.Builder {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (assetId > 0L) putExtra(EXTRA_ASSET_ID, assetId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            stableNotificationId(pendingKey),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_shield)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    }

    /** Deterministic positive id per dedupe key: re-posting replaces, never duplicates. */
    private fun stableNotificationId(key: String): Int =
        key.hashCode() and Int.MAX_VALUE

    private fun notificationManager(context: Context): NotificationManager? =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
}
