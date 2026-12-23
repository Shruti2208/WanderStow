package com.shruti.wanderstow.settings

internal enum class AppearanceMode {
    System,
    Light,
    Dark;

    fun usesDarkTheme(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}
