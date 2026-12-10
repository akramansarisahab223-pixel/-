package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SkyRescueColorScheme = darkColorScheme(
    primary = CyanLaser,
    onPrimary = SpaceVoid,
    primaryContainer = HangarPanelElevated,
    onPrimaryContainer = CyanGlow,
    secondary = PlasmaOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3E180E),
    onSecondaryContainer = ExplosionAmber,
    tertiary = NovaGold,
    onTertiary = SpaceVoid,
    background = SpaceVoid,
    onBackground = TextPrimary,
    surface = DeepOrbit,
    onSurface = TextPrimary,
    surfaceVariant = HangarPanel,
    onSurfaceVariant = TextSecondary,
    outline = BorderCyan,
    outlineVariant = BorderSubtle,
    error = CrimsonThreat,
    onError = Color.White
)

@Composable
fun SkyRescueTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkyRescueColorScheme,
        typography = SkyRescueTypography,
        content = content
    )
}
