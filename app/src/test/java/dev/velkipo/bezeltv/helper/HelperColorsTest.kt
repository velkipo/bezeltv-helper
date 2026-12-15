package dev.velkipo.bezeltv.helper

import dev.velkipo.bezeltv.helper.ui.theme.HelperColors
import org.junit.Assert.assertEquals
import org.junit.Test

class HelperColorsTest {

    @Test
    fun helperBrandTokensMatchOfficialPalette() {
        assertEquals(0xFF000000L, HelperColors.BgOled.value.toLong() ushr 32)
        assertEquals(0xFF0E0F12L, HelperColors.SurfaceTheme.value.toLong() ushr 32)
        assertEquals(0xFF222222L, HelperColors.SurfaceMatteCarbon.value.toLong() ushr 32)
        assertEquals(0xFF5AC8FAL, HelperColors.ServiceCyan.value.toLong() ushr 32)
        assertEquals(0xFF0284C7L, HelperColors.LedHalo.value.toLong() ushr 32)
        assertEquals(0xFFE0E0E0L, HelperColors.TextPrimary.value.toLong() ushr 32)
    }

    @Test
    fun helperUiTokensMatchIceSlateOledPalette() {
        assertEquals(0xFF000000L, HelperColors.UiBgOled.value.toLong() ushr 32)
        assertEquals(0xFF0E0F12L, HelperColors.UiBgTheme.value.toLong() ushr 32)
        assertEquals(0xFF161920L, HelperColors.UiSurfaceCard.value.toLong() ushr 32)
        assertEquals(0xFF1E222BL, HelperColors.UiSurfaceElevated.value.toLong() ushr 32)
        assertEquals(0xFF262B36L, HelperColors.UiBorderSubtle.value.toLong() ushr 32)
        assertEquals(0xFFE0E0E0L, HelperColors.UiTextPrimary.value.toLong() ushr 32)
        assertEquals(0xFF8F96A3L, HelperColors.UiTextSecondary.value.toLong() ushr 32)
        assertEquals(0xFF5F6673L, HelperColors.UiTextMuted.value.toLong() ushr 32)
        assertEquals(0xFF82A6CCL, HelperColors.UiAccent.value.toLong() ushr 32)
        assertEquals(0xFF0B121AL, HelperColors.UiOnAccent.value.toLong() ushr 32)
        assertEquals(0xFF9AB9DBL, HelperColors.UiAccentFocusRing.value.toLong() ushr 32)
        assertEquals(0xFF1A2430L, HelperColors.UiAccentContainer.value.toLong() ushr 32)
        assertEquals(0xFFD6E4F2L, HelperColors.UiOnAccentContainer.value.toLong() ushr 32)
        assertEquals(0xFF546E8AL, HelperColors.UiAccentMuted.value.toLong() ushr 32)
        assertEquals(0xFF6EBF9BL, HelperColors.UiStatusOk.value.toLong() ushr 32)
        assertEquals(0xFFD6A656L, HelperColors.UiStatusWarn.value.toLong() ushr 32)
        assertEquals(0xFFD46A6AL, HelperColors.UiStatusError.value.toLong() ushr 32)
    }
}
