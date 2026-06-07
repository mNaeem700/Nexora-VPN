package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CosmicDarkColorScheme = darkColorScheme(
    primary = PrimaryTeal,
    secondary = AccentBlue,
    tertiary = PremiumGold,
    background = DeepMidnight,
    surface = SurfaceCarbon,
    onPrimary = DeepMidnight,
    onSecondary = TextPrimary,
    onTertiary = DeepMidnight,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun NexoraVpnTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = Typography,
        content = content
    )
}
