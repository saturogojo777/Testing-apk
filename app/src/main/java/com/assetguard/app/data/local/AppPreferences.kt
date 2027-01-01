package com.assetguard.app.data.local

import android.content.Context
import com.assetguard.app.ui.theme.ThemeMode
import com.assetguard.app.util.DateFormat
import com.assetguard.app.util.DisplayCurrency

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
    }
}
