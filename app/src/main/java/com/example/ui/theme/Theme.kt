package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GridPulseDarkScheme = darkColorScheme(
    primary = PowerOnEmerald,
    onPrimary = Color(0xFF022C22),
    primaryContainer = PowerOnDarkContainer,
    onPrimaryContainer = PowerOnDarkText,
    secondary = OperatorAmber,
    onSecondary = Color(0xFF2E1B02),
    secondaryContainer = OperatorAmberDarkBg,
    onSecondaryContainer = Color(0xFFFBBF24),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF042437),
    tertiaryContainer = ViewerCyanDarkBg,
    onTertiaryContainer = Color(0xFF7DD3FC),
    error = PowerOffCrimson,
    onError = Color(0xFFFFFFFF),
    errorContainer = PowerOffDarkContainer,
    onErrorContainer = PowerOffDarkText,
    background = ObsidianBg,
    onBackground = SlateInkLight,
    surface = ObsidianSurface,
    onSurface = SlateInkLight,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SlateMutedLight,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1E2D47)
)

private val GridPulseLightScheme = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = PowerOnLightContainer,
    onPrimaryContainer = PowerOnLightText,
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    secondaryContainer = OperatorAmberLightBg,
    onSecondaryContainer = OperatorAmberLightText,
    tertiary = ViewerCyan,
    onTertiary = Color.White,
    tertiaryContainer = ViewerCyanLightBg,
    onTertiaryContainer = ViewerCyanLightText,
    error = PowerOffBright,
    onError = Color.White,
    errorContainer = PowerOffLightContainer,
    onErrorContainer = PowerOffLightText,
    background = PorcelainBg,
    onBackground = NavyInkDark,
    surface = PorcelainSurface,
    onSurface = NavyInkDark,
    surfaceVariant = PorcelainSurfaceHigh,
    onSurfaceVariant = SlateMutedDark,
    outline = PorcelainBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

private val GridPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GridPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GridPulseDarkScheme else GridPulseLightScheme
    val gridColors = if (darkTheme) DarkGridPulseColors else LightGridPulseColors

    CompositionLocalProvider(LocalGridPulseColors provides gridColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GridPulseTypography,
            shapes = GridPulseShapes,
            content = content
        )
    }
}
