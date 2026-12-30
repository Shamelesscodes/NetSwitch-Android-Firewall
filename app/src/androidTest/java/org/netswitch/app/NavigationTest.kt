package org.netswitch.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun control(label: Int) =
        ui.onNode(hasText(ui.activity.getString(label)) and hasClickAction())

    @Test
    fun switchingTabsAndBackKeepsHomeState() {
        control(R.string.home).assertIsSelected()
        control(R.string.show_details).performClick()
        control(R.string.profiles).performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.profiles_title)).assertIsDisplayed()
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
        control(R.string.dark).assertIsSelected()
        control(R.string.light).performScrollTo().performClick().assertIsSelected()
        control(R.string.system_default).performScrollTo().performClick().assertIsSelected()
        control(R.string.home).performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.status)).assertIsDisplayed()
    }
}
