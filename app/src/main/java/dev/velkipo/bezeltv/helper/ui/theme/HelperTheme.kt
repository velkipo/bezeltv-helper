package dev.velkipo.bezeltv.helper.ui.theme

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HelperDarkColorScheme = darkColorScheme(
    primary = HelperColors.UiAccent,
    onPrimary = HelperColors.UiOnAccent,
    primaryContainer = HelperColors.UiAccentContainer,
    onPrimaryContainer = HelperColors.UiOnAccentContainer,
    secondary = HelperColors.UiAccentMuted,
    onSecondary = HelperColors.UiTextPrimary,
    secondaryContainer = HelperColors.UiSurfaceCard,
    onSecondaryContainer = HelperColors.UiTextPrimary,
    tertiary = HelperColors.UiAccentFocusRing,
    onTertiary = HelperColors.UiOnAccent,
    background = HelperColors.UiBgTheme,
    onBackground = HelperColors.UiTextPrimary,
    surface = HelperColors.UiSurfaceCard,
    onSurface = HelperColors.UiTextPrimary,
    surfaceVariant = HelperColors.UiSurfaceElevated,
    onSurfaceVariant = HelperColors.UiTextSecondary,
    outline = HelperColors.UiBorderSubtle,
    outlineVariant = HelperColors.UiBorderSubtle,
    error = HelperColors.UiStatusError,
    onError = HelperColors.UiOnAccent
)

private val HelperExpressiveShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val HelperExpressiveTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp
    )
)

/**
 * Root Material 3 Expressive theme for BezelTV Helper using `bzh_*` OLED tokens.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HelperTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = HelperDarkColorScheme,
        shapes = HelperExpressiveShapes,
        typography = HelperExpressiveTypography,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}

/**
 * Blocks D-pad focus entry into the background subtree while a modal dialog is open.
 */
fun Modifier.focusBlockedWhen(blocked: Boolean): Modifier =
    this
        .focusProperties {
            onEnter = {
                if (blocked) {
                    cancelFocusChange()
                }
            }
        }
        .focusGroup()

/**
 * Traps directional D-pad focus inside an active overlay or modal dialog.
 */
fun Modifier.focusTrap(): Modifier =
    this
        .focusProperties {
            onExit = {
                cancelFocusChange()
            }
        }
        .focusGroup()

/**
 * Dismisses a modal dialog when tapping its dimmed backdrop without adding D-pad focus stops.
 */
fun Modifier.touchBackdropDismiss(onDismiss: () -> Unit): Modifier =
    pointerInput(onDismiss) {
        detectTapGestures(onTap = { onDismiss() })
    }

/**
 * Consumes pointer taps on a modal card so tapping inside it does not close the dialog.
 */
fun Modifier.consumeTouchTap(): Modifier =
    pointerInput(Unit) {
        detectTapGestures(onTap = {})
    }
