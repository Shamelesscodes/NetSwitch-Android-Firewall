package org.netswitch.app

import android.content.Intent
import android.net.VpnService
import org.junit.Assume.assumeTrue
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase
import org.netswitch.app.vpn.FirewallRuntime
import org.netswitch.app.vpn.FirewallService
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.onNodeWithContentDescription
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.netswitch.app.data.PreferenceRules
import org.netswitch.app.data.ThemeMode
import org.netswitch.app.data.UserPreferences
import org.netswitch.app.discovery.AndroidAppCatalog
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Before
    fun enterHome() {
        val welcome = ui.activity.getString(R.string.welcome_action)
        val home = ui.activity.getString(R.string.home)
        ui.waitUntil(30000) {
            ui.onAllNodes(hasText(welcome) or hasText(home)).fetchSemanticsNodes().isNotEmpty()
        }
        if (ui.onAllNodes(hasText(welcome)).fetchSemanticsNodes().isNotEmpty()) {
            ui.onNodeWithText(ui.activity.getString(R.string.vpn_explanation)).assertExists()
            ui.onNodeWithText(welcome).performScrollTo().performClick()
        }
        ui.waitUntil(30000) { ui.onAllNodes(hasText(home)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun unapprovedServiceStartClearsStaleRestartIntent() {
        val app = ui.activity.applicationContext
        assumeTrue(FirewallRuntime.state.value.phase == Phase.Disabled && VpnService.prepare(app) != null)
        val preferences = UserPreferences(app)
        val previous = runBlocking { preferences.settings.first().sessionRequested }
        try {
            runBlocking { preferences.setSessionRequested(true) }
            // Simulate losing permission between a start request and service creation.
            ui.runOnIdle {
                app.startService(Intent(app, FirewallService::class.java).setAction(FirewallService.START))
            }
            ui.waitUntil(30000) { FirewallRuntime.state.value.phase == Phase.PermissionRequired }
            check(FirewallRuntime.state.value.routed.isEmpty())
            check(!runBlocking { preferences.settings.first().sessionRequested })
        } finally {
            runBlocking { preferences.setSessionRequested(previous) }
            ui.runOnIdle { FirewallRuntime.publish(FirewallState()) }
        }
    }

    @Test
    fun privacyIsAvailableAfterOnboarding() {
        ui.onNodeWithText(ui.activity.getString(R.string.blocked_now, 0)).assertIsDisplayed()
        control(R.string.settings).performClick()
        control(R.string.about).performScrollTo().performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.privacy_body)).performScrollTo().assertIsDisplayed()
        control(R.string.done).performScrollTo().performClick()
        control(R.string.system_default).assertIsSelected()
    }

    @Test
    fun scheduleEditorAndProfileDeletionCanBeCancelled() {
        control(R.string.profiles).performClick()
        val starter = ui.activity.getString(R.string.starter_focus)
        ui.waitUntil(20000) { ui.onAllNodes(hasText(starter)).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription(ui.activity.getString(R.string.profile_actions, starter)).performScrollTo().performClick()
        control(R.string.delete_item).performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.delete_profile_note)).assertExists()
        control(R.string.cancel).performClick()
        ui.onNodeWithText(starter).assertIsDisplayed()
        control(R.string.schedules).performClick()
        control(R.string.create_schedule).performScrollTo().performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.schedule_start)).assertExists()
        control(R.string.cancel).performClick()
        control(R.string.create_schedule).assertIsDisplayed()
    }

    private fun control(label: Int) =
        ui.onNode(hasText(ui.activity.getString(label)) and hasClickAction())

    @Test
    fun visiblePackageCanBeEditedAndRestored() {
        val context = ui.activity.applicationContext
        val store = PreferenceRules(context)
        val initial = runBlocking { store.rules.first() }
        val app = runBlocking {
            AndroidAppCatalog(context).apps.first().maxBy { it.packageName.length }
        }
        val id = app.packageName
        val wifi = context.getString(R.string.network_permission, context.getString(R.string.wifi), app.label)
        val search = context.getString(R.string.search)
        try {
            ui.waitUntil(30000) {
                ui.onAllNodes(hasText(context.getString(R.string.select_all))).fetchSemanticsNodes().isNotEmpty()
            }
            ui.onNodeWithText(search).performTextInput(id)
            ui.onNodeWithText(search).performImeAction()
            ui.waitUntil(15000) { ui.onAllNodes(hasContentDescription(wifi)).fetchSemanticsNodes().isNotEmpty() }
            ui.onNodeWithContentDescription(wifi).performScrollTo().performClick()
            check(runBlocking {
                withTimeoutOrNull(30000) { store.rules.first { it[id].wifi != initial[id].wifi } }
            } != null) { "Wi-Fi toggle did not persist for $id" }
            control(R.string.select_all).performScrollTo().performClick()
            control(R.string.edit).performClick()
            control(R.string.deny_all).performClick()
            check(runBlocking {
                withTimeoutOrNull(30000) {
                    PreferenceRules(context).rules.first { !it[id].wifi && !it[id].mobile }
                }
            } != null) { "Bulk denial did not persist for $id" }
        } finally {
            runBlocking { store.update { initial } }
        }
    }

    @Test
    fun switchingTabsAndBackKeepsHomeState() {
        control(R.string.home).assertIsSelected()
        control(R.string.show_details).performClick()
        control(R.string.profiles).performClick()
        val starter = ui.activity.getString(R.string.starter_focus)
        ui.waitUntil(15000) { ui.onAllNodes(hasText(starter)).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(starter).assertIsDisplayed()
        control(R.string.settings).performClick()
        control(R.string.settings).performClick()
        control(R.string.system_default).assertIsSelected()
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        control(R.string.home).assertIsSelected()
        control(R.string.hide_details).assertIsDisplayed()
    }

    @Test
    fun themeAndDestinationSurviveRecreation() {
        control(R.string.settings).performClick()
        control(R.string.dark).performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        control(R.string.settings).assertIsSelected()
        waitForTheme(R.string.dark)
        control(R.string.light).performScrollTo().performClick()
        waitForTheme(R.string.light)
        control(R.string.system_default).performScrollTo().performClick()
        waitForTheme(R.string.system_default)
        val settings = UserPreferences(ui.activity.applicationContext)
        check(runBlocking { settings.settings.first().theme } == ThemeMode.System)
        control(R.string.home).performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.status)).assertIsDisplayed()
    }

    @Test
    fun savedSessionRequestDoesNotShowActiveWithoutService() {
        val preferences = UserPreferences(ui.activity.applicationContext)
        val previous = runBlocking { preferences.settings.first().sessionRequested }
        try {
            runBlocking { preferences.setSessionRequested(true) }
            ui.activityRule.scenario.recreate()
            val label = ui.activity.getString(R.string.vpn_interrupted)
            ui.waitUntil(15000) { ui.onAllNodes(hasText(label)).fetchSemanticsNodes().isNotEmpty() }
            ui.onNodeWithText(label).assertIsDisplayed()
        } finally {
            runBlocking { preferences.setSessionRequested(previous) }
        }
    }

    private fun waitForTheme(label: Int) {
        val text = ui.activity.getString(label)
        ui.waitUntil(15000) { ui.onAllNodes(hasText(text) and isSelected()).fetchSemanticsNodes().isNotEmpty() }
        control(label).assertIsSelected()
    }
}
