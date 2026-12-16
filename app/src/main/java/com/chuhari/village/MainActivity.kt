package com.chuhari.village

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import com.chuhari.village.notifications.VillageNotificationHelper
import com.chuhari.village.ui.ChuhariVillageApp
import com.chuhari.village.ui.theme.ChuhariVillageTheme

class MainActivity : ComponentActivity() {

    private val requestedTabState = mutableStateOf<String?>(null)

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* Result handled automatically by OS */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        askNotificationPermissionIfNeeded()

        requestedTabState.value = intent?.getStringExtra(VillageNotificationHelper.EXTRA_OPEN_TAB)

        setContent {
            ChuhariVillageTheme {
                ChuhariVillageApp(
                    initialTab = requestedTabState.value,
                    onInitialTabConsumed = { requestedTabState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tab = intent.getStringExtra(VillageNotificationHelper.EXTRA_OPEN_TAB)
        if (!tab.isNullOrBlank()) {
            requestedTabState.value = tab
        }
    }

    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
