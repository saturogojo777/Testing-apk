package com.assetguard.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.assetguard.app.notifications.ReminderNotifications
import com.assetguard.app.notifications.ReminderScheduler

class MainActivity : ComponentActivity() {
    private var pendingAssetId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Idempotent: keeps the daily non-exact reminder check enqueued.
        // This never requests notification permission on cold start.
        ReminderScheduler.scheduleDaily(this)
        pendingAssetId = intent.assetIdExtra()
        setContent {
            AssetGuardApp(
                onFinish = { finish() },
                pendingAssetId = pendingAssetId,
                onPendingAssetConsumed = { pendingAssetId = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingAssetId = intent.assetIdExtra()
    }

    private fun Intent.assetIdExtra(): Long? {
        val value = getLongExtra(ReminderNotifications.EXTRA_ASSET_ID, 0L)
        return value.takeIf { it > 0L }
    }
}

@Composable
fun AssetGuardSystemBars(darkTheme: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return

    SideEffect {
        val activity = view.context as? Activity ?: return@SideEffect
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, view)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
}
