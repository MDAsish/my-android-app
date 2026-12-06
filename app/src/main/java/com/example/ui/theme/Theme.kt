package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SupermarketLightColorScheme = lightColorScheme(
    primary = CrimsonRed,
    onPrimary = SurfaceWhite,
    primaryContainer = SoftRedContainer,
    onPrimaryContainer = OnSoftRed,
    secondary = BrandEmerald,
    onSecondary = SurfaceWhite,
    secondaryContainer = SoftEmeraldContainer,
    onSecondaryContainer = BrandEmerald,
    tertiary = WarningAmber,
    onTertiary = SurfaceWhite,
    tertiaryContainer = SoftAmberContainer,
    background = LightGrayCanvas,
    onBackground = InkBlack,
    surface = SurfaceWhite,
    onSurface = InkBlack,
    surfaceVariant = LightGrayCanvas,
    onSurfaceVariant = MutedTextGray,
    outline = SubtleBorderGray,
    error = DeepCrimson,
    onError = SurfaceWhite
)

private val SupermarketShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun AsisOmorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SupermarketLightColorScheme,
        typography = Typography,
        shapes = SupermarketShapes,
        content = content
    )
}
