package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkPurplePinkScheme = darkColorScheme(
    primary = NeonPink,
    onPrimary = Color.White,
    primaryContainer = RoyalPurpleSurface,
    onPrimaryContainer = SoftRosePink,
    secondary = SoftLavender,
    onSecondary = DeepPlum,
    secondaryContainer = ElevatedPlum,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanSpark,
    onTertiary = DeepPlum,
    background = DeepPlum,
    onBackground = TextPrimary,
    surface = DarkVelvet,
    onSurface = TextPrimary,
    surfaceVariant = RoyalPurpleSurface,
    onSurfaceVariant = TextSecondary,
    outline = BorderGlow,
    error = EndCallRed,
    onError = Color.White
)

private val MidnightVioletScheme = darkColorScheme(
    primary = MidnightAccent,
    onPrimary = Color.White,
    primaryContainer = MidnightSurface,
    onPrimaryContainer = SoftLavender,
    secondary = NeonPink,
    onSecondary = Color.White,
    secondaryContainer = ElevatedPlum,
    onSecondaryContainer = TextPrimary,
    tertiary = CyanSpark,
    onTertiary = MidnightBg,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = RoyalPurpleSurface,
    onSurfaceVariant = TextSecondary,
    outline = MidnightAccent,
    error = EndCallRed,
    onError = Color.White
)

private val RoseVelvetScheme = darkColorScheme(
    primary = RoseVelvetAccent,
    onPrimary = Color.White,
    primaryContainer = RoseVelvetSurface,
    onPrimaryContainer = SoftRosePink,
    secondary = SoftRosePink,
    onSecondary = RoseVelvetBg,
    secondaryContainer = Color(0xFF451434),
    onSecondaryContainer = TextPrimary,
    tertiary = GoldCrown,
    onTertiary = RoseVelvetBg,
    background = RoseVelvetBg,
    onBackground = TextPrimary,
    surface = RoseVelvetSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF3A102E),
    onSurfaceVariant = TextSecondary,
    outline = RoseVelvetAccent,
    error = EndCallRed,
    onError = Color.White
)

val MyLoveShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MyLoveTheme(
    themeMode: String = "dark_purple_pink",
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        "midnight_violet" -> MidnightVioletScheme
        "rose_velvet" -> RoseVelvetScheme
        else -> DarkPurplePinkScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MyLoveTypography,
        shapes = MyLoveShapes,
        content = content
    )
}
