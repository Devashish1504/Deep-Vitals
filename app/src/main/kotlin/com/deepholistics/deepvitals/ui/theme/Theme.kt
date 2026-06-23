package com.deepholistics.deepvitals.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DeepVitalsDarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = DeepBlack,
    primaryContainer = ElevatedDark,
    onPrimaryContainer = PureWhite,
    secondary = VitalGreen,
    onSecondary = DeepBlack,
    secondaryContainer = VitalGreenSoft,
    onSecondaryContainer = VitalGreen,
    tertiary = VitalBlue,
    onTertiary = DeepBlack,
    tertiaryContainer = VitalBlueSoft,
    onTertiaryContainer = VitalBlue,
    background = DeepBlack,
    onBackground = PureWhite,
    surface = DarkSurface,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = DividerColor,
    outlineVariant = MediumGray,
    error = VitalRed,
    onError = PureWhite,
    errorContainer = VitalRedSoft,
    onErrorContainer = VitalRed,
    inverseSurface = PureWhite,
    inverseOnSurface = DeepBlack,
    inversePrimary = DeepBlack,
    surfaceTint = Color.Transparent,
    scrim = GlassDark
)

private val DeepVitalsLightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = DeepBlack,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFF5F5F5),
    onPrimaryContainer = DeepBlack,
    secondary = VitalGreen,
    onSecondary = PureWhite,
    secondaryContainer = VitalGreenSoft,
    onSecondaryContainer = VitalGreen,
    tertiary = VitalBlue,
    onTertiary = PureWhite,
    tertiaryContainer = VitalBlueSoft,
    onTertiaryContainer = VitalBlue,
    background = PureWhite,
    onBackground = Color(0xFF121212),
    surface = Color(0xFFF5F5F5),
    onSurface = Color(0xFF121212),
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color(0xFF555555),
    outline = MediumGray,
    outlineVariant = DividerColor,
    error = VitalRed,
    onError = PureWhite,
    errorContainer = VitalRedSoft,
    onErrorContainer = VitalRed,
    inverseSurface = DeepBlack,
    inverseOnSurface = PureWhite,
    inversePrimary = PureWhite,
    surfaceTint = Color.Transparent,
    scrim = Color.Black.copy(alpha = 0.4f)
)

@Composable
fun DeepVitalsTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DeepVitalsDarkColorScheme else DeepVitalsLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DeepVitalsTypography,
        shapes = DeepVitalsShapes,
        content = content
    )
}
