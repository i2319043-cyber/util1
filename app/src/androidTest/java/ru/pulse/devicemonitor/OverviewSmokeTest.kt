package ru.pulse.devicemonitor

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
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
    fun overviewAndNavigationRenderInCurrentLocale() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.onNodeWithText(context.getString(R.string.overview_title)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.tab_history)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.tab_sensors)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.tab_settings)).assertIsDisplayed()
    }
}
