package com.assetguard.app.data.local

import android.content.Context
import com.assetguard.app.ui.theme.ThemeMode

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

    fun completeOnboarding() {
        if (!onboardingComplete) {
            onboardingComplete = true
        }
    }

    private companion object {
        const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
