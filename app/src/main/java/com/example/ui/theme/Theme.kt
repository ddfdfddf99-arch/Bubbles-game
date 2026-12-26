package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PlayGreenLightColor = Color(0xFFDCF8C6)

private val SunnyPopColorScheme = lightColorScheme(
    primary = PlayGreenMid,
    onPrimary = Color.White,
    primaryContainer = PlayGreenLightColor,
    onPrimaryContainer = DarkTextOnCream,
    secondary = SkyBlueMid,
    onSecondary = Color.White,
    secondaryContainer = CreamSurfaceAlt,
    onSecondaryContainer = DarkTextOnCream,
    tertiary = StarGold,
    onTertiary = DarkTextOnCream,
    background = CreamSurface,
    onBackground = DarkTextOnCream,
    surface = CreamSurface,
    onSurface = DarkTextOnCream,
    surfaceVariant = CreamSurfaceAlt,
    onSurfaceVariant = SoftTextOnCream,
    outline = CreamBorder,
    error = HeartRed,
    onError = Color.White,
)

val SunnyPopShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SunnyPopColorScheme,
        typography = Typography,
        shapes = SunnyPopShapes,
        content = content
    )
}
