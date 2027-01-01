package com.assetguard.app.data.local

import android.content.Context
import com.assetguard.app.ui.theme.ThemeMode
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency
import com.assetguard.app.util.ReminderSettings

/** Small local-only preferences store for Phase 1 launch and appearance state. */
class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(
        "assetguard_phase1_preferences",
        Context.MODE_PRIVATE
    )

    var onboardingComplete: Boolean
        get() = preferences.getBoolean(KEY_ONBOARDING_COMPLETE, false)
        set(value) {
            preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETE, value).apply()
        }

    var themeMode: ThemeMode
        get() {
            val stored = preferences.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
            return ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.SYSTEM
        }
        set(value) {
            preferences.edit().putString(KEY_THEME_MODE, value.name).apply()
        }

    var displayCurrency: DisplayCurrency
        get() = DisplayCurrency.fromCode(
            preferences.getString(KEY_DISPLAY_CURRENCY, DisplayCurrency.USD.code)
        ) ?: DisplayCurrency.USD
        set(value) {
            preferences.edit().putString(KEY_DISPLAY_CURRENCY, value.code).apply()
        }

    var dateFormat: DateFormat
        get() {
            val stored = preferences.getString(KEY_DATE_FORMAT, DateFormat.DD_MM_YYYY.name)
            return DateFormat.entries.firstOrNull { it.name == stored } ?: DateFormat.DD_MM_YYYY
        }
        set(value) {
            preferences.edit().putString(KEY_DATE_FORMAT, value.name).apply()
        }

    /** S-RMD-03 / S-SET-06 reminder rules and master notification switch. */
    var reminderSettings: ReminderSettings
        get() = ReminderSettings(
            notificationsEnabled = preferences.getBoolean(
                KEY_NOTIFICATIONS_ENABLED, true
            ),
            at30Days = preferences.getBoolean(KEY_REMIND_30_DAYS, true),
            at7Days = preferences.getBoolean(KEY_REMIND_7_DAYS, true),
            at1Day = preferences.getBoolean(KEY_REMIND_1_DAY, true),
            onExpiry = preferences.getBoolean(KEY_REMIND_ON_EXPIRY, true)
        )
        set(value) {
            preferences.edit()
                .putBoolean(KEY_NOTIFICATIONS_ENABLED, value.notificationsEnabled)
                .putBoolean(KEY_REMIND_30_DAYS, value.at30Days)
                .putBoolean(KEY_REMIND_7_DAYS, value.at7Days)
                .putBoolean(KEY_REMIND_1_DAY, value.at1Day)
                .putBoolean(KEY_REMIND_ON_EXPIRY, value.onExpiry)
                .apply()
        }

    /**
     * Keys of notifications already posted by the daily worker. Persisting
     * them makes repeated worker runs duplicate-free across process death.
     */
    var notifiedReminderKeys: Set<String>
        get() = preferences.getStringSet(KEY_NOTIFIED_REMINDER_KEYS, emptySet())
            ?: emptySet()
        set(value) {
            preferences.edit().putStringSet(KEY_NOTIFIED_REMINDER_KEYS, value).apply()
        }

    fun addNotifiedReminderKeys(keys: Set<String>) {
        if (keys.isEmpty()) return
        notifiedReminderKeys = notifiedReminderKeys + keys
    }

    /** Epoch millis of the last successful local backup (0 = never). */
    var lastBackupAtEpochMillis: Long
        get() = preferences.getLong(KEY_LAST_BACKUP_AT, 0L)
        set(value) {
            preferences.edit().putLong(KEY_LAST_BACKUP_AT, value).apply()
        }

    fun completeOnboarding() {
        if (!onboardingComplete) {
            onboardingComplete = true
        }
    }

    private companion object {
        const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_DISPLAY_CURRENCY = "display_currency"
        const val KEY_DATE_FORMAT = "date_format"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val KEY_REMIND_30_DAYS = "remind_30_days"
        const val KEY_REMIND_7_DAYS = "remind_7_days"
        const val KEY_REMIND_1_DAY = "remind_1_day"
        const val KEY_REMIND_ON_EXPIRY = "remind_on_expiry"
        const val KEY_NOTIFIED_REMINDER_KEYS = "notified_reminder_keys"
        const val KEY_LAST_BACKUP_AT = "last_backup_at"
    }
}
