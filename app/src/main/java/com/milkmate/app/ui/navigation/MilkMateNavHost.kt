package com.milkmate.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.milkmate.app.ui.analytics.AnalyticsScreen
import com.milkmate.app.ui.dashboard.DashboardScreen
import com.milkmate.app.ui.entry.AddEntryScreen
import com.milkmate.app.ui.history.HistoryScreen
import com.milkmate.app.ui.payments.PaymentsScreen
import com.milkmate.app.ui.reminder.ReminderHistoryScreen
import com.milkmate.app.ui.settings.SettingsScreen
import com.milkmate.app.ui.vendors.VendorsScreen
import com.milkmate.app.ui.whatsapp.WhatsAppRecipientsScreen

/** All navigable destinations. */
object Route {
    const val HOME = "home"
    const val ADD_ENTRY = "add_entry"
    const val HISTORY = "history"
    const val PAYMENTS = "payments"
    const val SETTINGS = "settings"
    const val VENDORS = "vendors"
    const val ANALYTICS = "analytics"
    const val WHATSAPP = "whatsapp"
    const val REMINDERS = "reminders"

    const val ADD_ENTRY_PATTERN = "$ADD_ENTRY?entryId={entryId}"

    fun addEntry(entryId: Long? = null): String =
        if (entryId == null) ADD_ENTRY else "$ADD_ENTRY?entryId=$entryId"
}

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomDestinations = listOf(
    BottomDestination(Route.HOME, "Home", Icons.Filled.Home),
    BottomDestination(Route.ADD_ENTRY, "Add", Icons.Filled.AddCircle),
    BottomDestination(Route.HISTORY, "History", Icons.Filled.History),
    BottomDestination(Route.PAYMENTS, "Payments", Icons.Filled.AccountBalanceWallet),
    BottomDestination(Route.SETTINGS, "Settings", Icons.Filled.Settings)
)

private val bottomRouteSet = bottomDestinations.map { it.route }.toSet()

@Composable
fun MilkMateNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == null || currentRoute in bottomRouteSet ||
        currentRoute == Route.ADD_ENTRY_PATTERN

    androidx.compose.material3.Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                MilkMateBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { route -> navController.navigateToTab(route) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Route.HOME) {
                DashboardScreen(
                    onAddEntry = { navController.navigate(Route.ADD_ENTRY) },
                    onViewPayments = { navController.navigateToTab(Route.PAYMENTS) },
                    onOpenAnalytics = { navController.navigate(Route.ANALYTICS) },
                    onOpenReminderHistory = { navController.navigate(Route.REMINDERS) }
                )
            }

            composable(
                route = Route.ADD_ENTRY_PATTERN,
                arguments = listOf(
                    navArgument("entryId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) {
                AddEntryScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable(Route.HISTORY) {
                HistoryScreen(
                    onAddEntry = { navController.navigate(Route.ADD_ENTRY) },
                    onEditEntry = { id -> navController.navigate(Route.addEntry(id)) }
                )
            }

            composable(Route.PAYMENTS) {
                PaymentsScreen(
                    onOpenVendors = { navController.navigate(Route.VENDORS) }
                )
            }

            composable(Route.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenVendors = { navController.navigate(Route.VENDORS) },
                    onOpenWhatsApp = { navController.navigate(Route.WHATSAPP) },
                    onOpenReminderHistory = { navController.navigate(Route.REMINDERS) }
                )
            }

            composable(Route.VENDORS) {
                VendorsScreen(onBack = { navController.popBackStack() })
            }

            composable(Route.ANALYTICS) {
                AnalyticsScreen(onBack = { navController.popBackStack() })
            }

            composable(Route.WHATSAPP) {
                WhatsAppRecipientsScreen(onBack = { navController.popBackStack() })
            }

            composable(Route.REMINDERS) {
                ReminderHistoryScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun MilkMateBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        bottomDestinations.forEach { destination ->
            val selected = currentRoute == destination.route ||
                (destination.route == Route.ADD_ENTRY && currentRoute == Route.ADD_ENTRY_PATTERN)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(destination.route) },
                icon = { Icon(destination.icon, contentDescription = destination.label) },
                label = {
                    Text(
                        destination.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

/** Tab navigation that keeps a single back-stack entry per tab. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
