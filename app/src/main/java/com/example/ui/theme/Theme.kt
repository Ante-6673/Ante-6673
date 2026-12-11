package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EthipayDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = DeepOceanBlue,
    onPrimaryContainer = TextPrimaryDark,
    secondary = SkyCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = SkyCyan,
    tertiary = AmberDemo,
    onTertiary = MidnightNavy,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberDemo,
    background = MidnightNavy,
    onBackground = TextPrimaryDark,
    surface = DeepSlate,
    onSurface = TextPrimaryDark,
    surfaceVariant = CardSlate,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderSlate,
    error = CoralError,
    onError = MidnightNavy,
    errorContainer = CoralContainer,
    onErrorContainer = CoralError
)

private val EthipayLightColorScheme = lightColorScheme(
    primary = DaylightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = DaylightVariant,
    onSecondaryContainer = DaylightOnSurface,
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = DaylightBg,
    onBackground = DaylightOnSurface,
    surface = DaylightSurface,
    onSurface = DaylightOnSurface,
    surfaceVariant = DaylightVariant,
    onSurfaceVariant = DaylightSecondaryText,
    outline = DaylightBorder,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val EthipayShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EthipayTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EthipayDarkColorScheme else EthipayLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EthipayTypography,
        shapes = EthipayShapes,
        content = content
    )
}
