package com.blik.generatorto

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity

class MainActivity : FragmentActivity() {
    private var hasNotifPermState by mutableStateOf(false)
    private var targetTabState by mutableStateOf<String?>(null)

    private val requestNotifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermState = NotificationHelper.hasNotificationPermission(this)
        if (granted || hasNotifPermState) {
            NotificationHelper.sendTestOrCurrentNotifications(this)
        } else {
            NotificationHelper.openAppNotificationSettings(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyImmersive()

        NotificationHelper.ensureChannels(this)
        NotificationHelper.schedulePeriodicCheck(this)
        hasNotifPermState = NotificationHelper.hasNotificationPermission(this)
        targetTabState = intent?.getStringExtra(NotificationHelper.EXTRA_TARGET_TAB)
        NotificationHelper.checkAndNotify(this, force = false)

        setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GenColors.Bg)
                    .imePadding()
            ) {
                GeneratorScreen(
                    initialTabOverride = targetTabState,
                    hasNotifPerm = hasNotifPermState,
                    onRequestNotifPerm = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                                requestNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                requestNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            NotificationHelper.openAppNotificationSettings(this)
                        }
                    },
                    onOpenNotifSettings = {
                        NotificationHelper.openAppNotificationSettings(this)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasNotifPermState = NotificationHelper.hasNotificationPermission(this)
        NotificationHelper.checkAndNotify(this, force = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        targetTabState = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_TAB)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersive()
    }

    private fun applyImmersive() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val c = WindowInsetsControllerCompat(window, window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsetsCompat.Type.systemBars())
    }
}
