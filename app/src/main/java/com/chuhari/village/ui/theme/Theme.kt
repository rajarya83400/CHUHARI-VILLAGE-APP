package com.chuhari.village.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = VillageGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = VillageGreenContainer,
    onPrimaryContainer = VillageGreenDark,
    secondary = MarigoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = MarigoldContainer,
    onSecondaryContainer = Color(0xFF6B3200),
    tertiary = SkyAccent,
    onTertiary = Color.White,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = Color(0xFF0A376E),
    error = EmergencyCrimson,
    onError = Color.White,
    errorContainer = EmergencyContainer,
    onErrorContainer = Color(0xFF7F0000),
    background = WarmCreamBg,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantCream,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFFE2E8F0)
)

private val DarkColors = darkColorScheme(
    primary = DarkGreenPrimary,
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF0E4F32),
    onPrimaryContainer = VillageGreenLight,
    secondary = DarkMarigold,
    onSecondary = Color(0xFF472000),
    secondaryContainer = Color(0xFF633100),
    onSecondaryContainer = MarigoldLight,
    tertiary = Color(0xFF90CAF9),
    onTertiary = Color(0xFF003258),
    tertiaryContainer = Color(0xFF0D47A1),
    onTertiaryContainer = SkyContainer,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = EmergencyContainer,
    background = DarkBg,
    onBackground = Color(0xFFE8EFEA),
    surface = DarkSurface,
    onSurface = Color(0xFFE8EFEA),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C2B8),
    outline = Color(0xFF3E4E45),
    outlineVariant = Color(0xFF2B3830)
)

@Composable
fun ChuhariVillageTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChuhariTypography,
        content = content
    )
}
