package com.deviceplus.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class DevicePlusUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunches_displaysDevicePlusBrand() {
        composeRule.onNodeWithText("Device Plus").assertIsDisplayed()
    }
}
