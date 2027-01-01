package org.netswitch.app.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.netswitch.app.R
import org.netswitch.app.data.PreferenceRules
import org.netswitch.app.data.AutomationStore
import org.netswitch.app.discovery.AndroidAppCatalog
import org.netswitch.app.discovery.AppIcons
import org.netswitch.app.ui.home.HomeScreen
import org.netswitch.app.ui.home.HomeViewModel
import org.netswitch.app.ui.profiles.ProfilesScreen
import org.netswitch.app.ui.profiles.AutomationViewModel
import org.netswitch.app.ui.settings.SettingsScreen
import org.netswitch.app.data.ThemeMode
import org.netswitch.app.data.UserSettings
import org.netswitch.app.scheduling.policies
import org.netswitch.app.vpn.FirewallRuntime

private enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    Home(R.string.home, R.drawable.ic_home),
    Profiles(R.string.profiles, R.drawable.ic_profiles),
    Settings(R.string.settings, R.drawable.ic_settings),
}

@Composable
internal fun NetSwitchNavigation(
    settings: UserSettings,
    selectMode: (ThemeMode) -> Unit,
    setRestoreOnBoot: (Boolean) -> Unit,
    settingsError: Boolean,
) {
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val context = LocalContext.current.applicationContext
    val automation = viewModel { AutomationViewModel(AndroidAppCatalog(context), AutomationStore(context)) }
    val tileStart by FirewallRuntime.tileStartRequested.collectAsStateWithLifecycle()
    LaunchedEffect(tileStart, entry) {
        if (tileStart && entry != null && entry?.destination?.route != Tab.Home.name) {
            controller.popBackStack(Tab.Home.name, inclusive = false)
        }
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    val selected = entry?.destination?.route == tab.name
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                controller.navigate(tab.name) {
                                    popUpTo(Tab.Home.name) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(controller, startDestination = Tab.Home.name, modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Tab.Home.name) {
                val model = viewModel<HomeViewModel> {
                    val rules = PreferenceRules(context)
                    HomeViewModel(AndroidAppCatalog(context), rules, context.policies(rules))
                }
                val icons = remember(context) { AppIcons(context) }
                HomeScreen(model, icons, settings.sessionRequested, automation)
            }
            composable(Tab.Profiles.name) { ProfilesScreen(automation) }
            composable(Tab.Settings.name) {
                SettingsScreen(settings, selectMode, setRestoreOnBoot, settingsError)
            }
        }
    }
}
