package com.shruti.wanderstow.ui.settings

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.settings.AppearanceMode
import com.shruti.wanderstow.settings.data.AppearancePreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppearanceNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun settingsSavesEachChoiceAndRestoresItOnRelaunch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = AppearancePreferences(context)
        val original = runBlocking { preferences.appearance.first() }
        val settings = context.getString(R.string.nav_settings)
        val system = context.getString(R.string.settings_appearance_system)
        val light = context.getString(R.string.settings_appearance_light)
        val dark = context.getString(R.string.settings_appearance_dark)

        try {
            runBlocking { preferences.setAppearance(AppearanceMode.System) }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.onNode(hasText(settings) and hasClickAction()).performClick()
                compose.onNodeWithText(context.getString(R.string.settings_appearance)).assertIsDisplayed()
                waitUntilSelected(system)

                compose.onNodeWithText(dark).performClick()
                waitUntilSelected(dark)
                assertEquals(AppearanceMode.Dark, runBlocking { preferences.appearance.first() })

                compose.onNodeWithText(light).performClick()
                waitUntilSelected(light)
                assertEquals(AppearanceMode.Light, runBlocking { preferences.appearance.first() })
            }

            ActivityScenario.launch(MainActivity::class.java).use {
                compose.onNode(hasText(settings) and hasClickAction()).performClick()
                waitUntilSelected(light)

                compose.onNodeWithText(system).performClick()
                waitUntilSelected(system)
                assertEquals(AppearanceMode.System, runBlocking { preferences.appearance.first() })
            }
        } finally {
            runBlocking { preferences.setAppearance(original) }
        }
    }

    private fun waitUntilSelected(label: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(label) and hasClickAction()).fetchSemanticsNodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Selected) == true
            }
        }
    }
}
