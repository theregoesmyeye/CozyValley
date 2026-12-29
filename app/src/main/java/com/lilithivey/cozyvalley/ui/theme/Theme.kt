package com.lilithivey.cozyvalley.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CozyLightColorScheme = lightColorScheme(
    primary = ForestSage,
    onPrimary = Color.White,
    primaryContainer = MossMist,
    onPrimaryContainer = DeepPine,
    secondary = HoneyLantern,
    onSecondary = DeepPine,
    secondaryContainer = HoneyGlow,
    onSecondaryContainer = DeepPine,
    tertiary = HearthTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaSoft,
    onTertiaryContainer = DeepPine,
    background = ParchmentCream,
    onBackground = DeepPine,
    surface = ParchmentCream,
    onSurface = DeepPine,
    surfaceVariant = SoftSand,
    onSurfaceVariant = SlateBark,
    outline = DayBorder,
    error = SoftErrorRed,
    onError = Color.White
)

private val CozyDarkColorScheme = darkColorScheme(
    primary = Color(0xFF81B28E),
    onPrimary = Color(0xFF122316),
    primaryContainer = ForestSageDark,
    onPrimaryContainer = Color(0xFFD6E4D8),
    secondary = HoneyLantern,
    onSecondary = Color(0xFF231807),
    secondaryContainer = Color(0xFF5A3F13),
    onSecondaryContainer = HoneyGlow,
    tertiary = HearthTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF5E3120),
    onTertiaryContainer = TerracottaSoft,
    background = DuskIndigo,
    onBackground = MoonMist,
    surface = NightSurface,
    onSurface = MoonMist,
    surfaceVariant = NightSurfaceContainer,
    onSurfaceVariant = Color(0xFFBAC3D1),
    outline = NightBorder,
    error = Color(0xFFE58A82),
    onError = Color(0xFF3E100C)
)

val CozyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CozyValleyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) CozyDarkColorScheme else CozyLightColorScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = CozyTypography,
        shapes = CozyShapes,
        content = content
    )
}
