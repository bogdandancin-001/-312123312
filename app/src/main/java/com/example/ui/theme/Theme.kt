package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EchosphereDarkScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = AbyssVoid,
    primaryContainer = ColorTokens.GoldContainer,
    onPrimaryContainer = ChampagneGold,
    secondary = BiolumCyan,
    onSecondary = AbyssVoid,
    secondaryContainer = ColorTokens.CyanContainer,
    onSecondaryContainer = BiolumCyan,
    tertiary = PrismCoral,
    onTertiary = AbyssVoid,
    tertiaryContainer = ColorTokens.CoralContainer,
    onTertiaryContainer = PrismCoral,
    background = AbyssVoid,
    onBackground = StarlightIvory,
    surface = DeepObsidian,
    onSurface = StarlightIvory,
    surfaceVariant = MidnightSlate,
    onSurfaceVariant = MutedSilver,
    outline = HairlineGlow,
    outlineVariant = FaintStar
)

private object ColorTokens {
    val GoldContainer = androidx.compose.ui.graphics.Color(0xFF332612)
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF0E2B3A)
    val CoralContainer = androidx.compose.ui.graphics.Color(0xFF381920)
}

private val EchosphereShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun EchosphereTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EchosphereDarkScheme,
        typography = EchosphereTypography,
        shapes = EchosphereShapes,
        content = content
    )
}
