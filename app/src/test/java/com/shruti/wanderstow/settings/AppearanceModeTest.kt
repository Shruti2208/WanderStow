package com.shruti.wanderstow.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceModeTest {
    @Test
    fun systemFollowsTheDeviceAndExplicitModesOverrideIt() {
        assertTrue(AppearanceMode.System.usesDarkTheme(systemDark = true))
        assertFalse(AppearanceMode.System.usesDarkTheme(systemDark = false))
        assertFalse(AppearanceMode.Light.usesDarkTheme(systemDark = true))
        assertTrue(AppearanceMode.Dark.usesDarkTheme(systemDark = false))
    }
}
