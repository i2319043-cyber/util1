package ru.pulse.devicemonitor

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OverviewSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun overviewTilesOpenBatteryStorageAndRamDetails() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.overview_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.tab_history)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.tab_sensors)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.tab_settings)).assertIsDisplayed()
        waitForOverviewMetrics()

        composeRule.onNodeWithText(context.getString(R.string.power_status)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.battery_detail_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.battery_cycle_count)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_back)).performClick()

        composeRule.onNodeWithText(context.getString(R.string.storage)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.storage_detail_title)).assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(context.getString(R.string.media_category_photos))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(context.getString(R.string.media_category_photos)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_back)).performClick()

        composeRule.onNodeWithText(context.getString(R.string.ram)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.ram_detail_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.ram_open_app_settings)).assertIsDisplayed()
    }

    @Test
    fun networkAndDeviceRowsOpenTheirScreens() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        waitForOverviewMetrics()

        composeRule.onNodeWithText(context.getString(R.string.network)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.network_open_settings)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_back)).performClick()

        composeRule.onNodeWithText(context.getString(R.string.device_model)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.device_detail_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_back)).performClick()
    }

    private fun waitForOverviewMetrics() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(context.getString(R.string.storage))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
