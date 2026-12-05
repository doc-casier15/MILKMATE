package com.milkmate.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.LaunchedEffect
import com.milkmate.app.data.prefs.SettingsDataStore
import com.milkmate.app.ui.navigation.MilkMateNavHost
import com.milkmate.app.ui.navigation.Route
import com.milkmate.app.ui.theme.MilkMateTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsDataStore: SettingsDataStore

    /** Set by a notification tap; consumed once by the nav host. */
    private val pendingTarget = MutableStateFlow<String?>(null)
    private val pendingTargetFlow: StateFlow<String?> = pendingTarget.asStateFlow()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        consumeNavIntent(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            val settings by settingsDataStore.settings.collectAsState(initial = null)
            val target by pendingTargetFlow.collectAsState()

            MilkMateTheme(themeMode = settings?.themeMode ?: com.milkmate.app.ui.theme.ThemeMode.SYSTEM) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    LaunchedEffect(target) {
                        val t = target ?: return@LaunchedEffect
                        when (t) {
                            EXTRA_NAV_ADD_ENTRY -> navController.navigate(Route.ADD_ENTRY)
                            EXTRA_NAV_HOME -> navController.navigate(Route.HOME)
                        }
                        pendingTarget.value = null
                    }

                    MilkMateNavHost(navController = navController)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNavIntent(intent)
    }

    private fun consumeNavIntent(intent: Intent?) {
        val target = intent?.getStringExtra(EXTRA_NAV_TARGET) ?: return
        pendingTarget.value = target
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        /** Intent extra key used by notifications to deep-link into a screen. */
        const val EXTRA_NAV_TARGET = "com.milkmate.app.extra.NAV_TARGET"

        /** Navigate to the Add Entry screen. */
        const val EXTRA_NAV_ADD_ENTRY = "add_entry"

        /** Navigate to the Home dashboard. */
        const val EXTRA_NAV_HOME = "home"
    }
}
