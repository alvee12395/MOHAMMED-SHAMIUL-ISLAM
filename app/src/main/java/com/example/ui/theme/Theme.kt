package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = EmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = IvoryBackground,
    onBackground = Color(0xFF201A19),
    surface = WarmSurface,
    onSurface = Color(0xFF201A19),
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = Color(0xFF534341),
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkCrimsonPrimary,
    onPrimary = DarkOnCrimsonPrimary,
    primaryContainer = DarkCrimsonContainer,
    onPrimaryContainer = CrimsonContainer,
    secondary = DarkEmeraldSecondary,
    onSecondary = Color(0xFF003828),
    secondaryContainer = DarkEmeraldContainer,
    onSecondaryContainer = EmeraldContainer,
    tertiary = DarkAmberTertiary,
    onTertiary = Color(0xFF422006),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = AmberContainer,
    background = DarkBackground,
    onBackground = Color(0xFFEDE0DE),
    surface = DarkSurface,
    onSurface = Color(0xFFEDE0DE),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD8C2BF),
    outline = Color(0xFFA08C8A),
    outlineVariant = Color(0xFF534341),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val RoktoShebaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoktoShebaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RoktoShebaTypography,
        shapes = RoktoShebaShapes,
        content = content
    )
}
