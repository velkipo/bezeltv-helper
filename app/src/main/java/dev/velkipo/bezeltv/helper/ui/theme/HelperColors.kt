package dev.velkipo.bezeltv.helper.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Official BezelTV Helper brand palette tokens (`bzh_*`) and Pure-Dark OLED 10-foot UI
 * palette tokens (`bzh_ui_*` — Ice Slate).
 * Service Cyan (`#5AC8FA`) is reserved strictly for the brand icon and banner.
 */
object HelperColors {
    // Brand tokens (`bzh_*`)
    val BgOled = Color(0xFF000000)
    val SurfaceTheme = Color(0xFF0E0F12)
    val SurfaceMatteCarbon = Color(0xFF222222)
    val ChassisGraphite = Color(0xFF3A3A3A)
    val ChassisOutline = Color(0xFF525252)
    val StandNeck = Color(0xFF3E3E3E)
    val StandBase = Color(0xFF484848)

    val TextPrimary = Color(0xFFE0E0E0)
    val TextSecondary = Color(0xFF9E9E9E)

    val LightSurface = Color(0xFFFFFFFF)
    val LightInk = Color(0xFF181818)
    val LightAccent = Color(0xFF0074AD)

    val ServiceCyan = Color(0xFF5AC8FA)
    val LedCore = Color(0xFF5AC8FA)
    val LedHalo = Color(0xFF0284C7)

    // App UI tokens (`bzh_ui_*` — Ice Slate)
    val UiBgOled = Color(0xFF000000)
    val UiBgTheme = Color(0xFF0E0F12)
    val UiSurfaceCard = Color(0xFF161920)
    val UiSurfaceElevated = Color(0xFF1E222B)
    val UiBorderSubtle = Color(0xFF262B36)
    val UiTextPrimary = Color(0xFFE0E0E0)
    val UiTextSecondary = Color(0xFF8F96A3)
    val UiTextMuted = Color(0xFF5F6673)
    val UiAccent = Color(0xFF82A6CC)
    val UiOnAccent = Color(0xFF0B121A)
    val UiAccentFocusRing = Color(0xFF9AB9DB)
    val UiAccentContainer = Color(0xFF1A2430)
    val UiOnAccentContainer = Color(0xFFD6E4F2)
    val UiAccentMuted = Color(0xFF546E8A)
    val UiStatusOk = Color(0xFF6EBF9B)
    val UiStatusWarn = Color(0xFFD6A656)
    val UiStatusError = Color(0xFFD46A6A)

    // Semantic surface aliases mapped to the unified Pure-Dark OLED hierarchy
    val SurfaceContainerLow = Color(0xFF13161C)
    val SurfaceContainer = UiSurfaceCard
    val SurfaceContainerHigh = UiSurfaceElevated
    val SurfaceContainerHighest = UiBorderSubtle
    val HeroActiveContainer = UiAccentContainer
    val HeroActiveOutline = UiAccentMuted
}
