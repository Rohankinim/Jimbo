package com.jimbo.fit

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jimbo.fit.app.MainActivity
import org.junit.Rule
import org.junit.Test

class NavigationSmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun canSwitchBetweenAllTabs() {
        rule.onNodeWithText("Workouts").performClick()
        rule.onNodeWithText("Progress").performClick()
        rule.onNodeWithText("Body").performClick()
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Home").performClick()
    }
}
