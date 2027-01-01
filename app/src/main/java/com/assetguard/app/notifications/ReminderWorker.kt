package com.assetguard.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.assetguard.app.data.local.AppPreferences
import com.assetguard.app.data.local.AssetGuardDatabase
import com.assetguard.app.data.local.LocalAssetGuardRepository
import com.assetguard.app.util.FormatUtils
import com.assetguard.app.util.ReminderEngine
import com.assetguard.app.util.WarrantyReminderCandidate
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * Daily (non-exact) WorkManager check: syncs the Room-backed warranty
 * reminder schedule offline, then posts any due local notifications that
 * have not been notified before. No exact-alarm permission is used and OS
 * battery policy may defer execution; this is never an exact alarm.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        try {
            val preferences = AppPreferences(applicationContext)
            val settings = preferences.reminderSettings
            val repository = LocalAssetGuardRepository(
                AssetGuardDatabase.getInstance(applicationContext)
            )
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)

            // Keep the in-app schedule current even when notifications are off
            // or permission is denied; delivery below is gated separately.
            repository.syncAutoReminders(settings, today)

            if (!settings.notificationsEnabled) return Result.success()
            if (!ReminderNotifications.areNotificationsAllowed(applicationContext)) {
                return Result.success()
            }

            val alreadyNotified = preferences.notifiedReminderKeys.toMutableSet()
            val newlyNotified = mutableSetOf<String>()

            val assets = repository.listAssets()
            val assetNameById = assets.associate { it.id to it.name }
            val candidates = assets.mapNotNull { asset ->
                val warrantyEnd = FormatUtils.fromEpoch(asset.warrantyEnd, zone)
                    ?: return@mapNotNull null
                WarrantyReminderCandidate(
                    assetId = asset.id,
                    assetName = asset.name,
                    warrantyEnd = warrantyEnd
                )
            }
            val dueWarranty = ReminderEngine.dueWarrantyReminders(
                candidates = candidates,
                today = today,
                settings = settings,
                alreadyNotifiedKeys = alreadyNotified
            )
            dueWarranty.forEach { due ->
                if (ReminderNotifications.postDueWarranty(applicationContext, due)) {
                    newlyNotified += due.key
                }
            }

            repository.listAllReminders()
                .filter { reminder ->
                    reminder.rule == ReminderEngine.RULE_MANUAL &&
                        (reminder.status == ReminderEngine.STATUS_PENDING ||
                            reminder.status == ReminderEngine.STATUS_SNOOZED)
                }
                .forEach { reminder ->
                    val dueDate = FormatUtils.fromEpoch(reminder.dueAt, zone)
                        ?: return@forEach
                    if (dueDate.isAfter(today)) return@forEach
                    val key = ReminderEngine.manualReminderKey(reminder.id, reminder.dueAt)
                    if (key in alreadyNotified || key in newlyNotified) return@forEach
                    val assetName = assetNameById[reminder.assetId] ?: "Asset"
                    if (
                        ReminderNotifications.postManualReminder(
                            applicationContext,
                            reminder,
                            assetName
                        )
                    ) {
                        newlyNotified += key
                    }
                }

            if (newlyNotified.isNotEmpty()) {
                preferences.addNotifiedReminderKeys(newlyNotified)
            }
            return Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            return Result.retry()
        }
    }
}

/** Enqueues (once) the daily periodic reminder check. Safe to call repeatedly. */
object ReminderScheduler {
    const val UNIQUE_WORK_NAME = "assetguard_daily_reminder_check"

    fun scheduleDaily(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }
}
