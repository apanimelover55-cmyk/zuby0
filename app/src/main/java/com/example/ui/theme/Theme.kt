package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorElevatedHighest = androidx.compose.ui.graphics.Color(0xFF1A3122)

private val ZubyDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidObsidian,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = IceWhite,
    secondary = IndigoViolet,
    onSecondary = VoidObsidian,
    secondaryContainer = IndigoVioletDim,
    onSecondaryContainer = IceWhite,
    tertiary = EmeraldMint,
    onTertiary = VoidObsidian,
    tertiaryContainer = EmeraldMintDim,
    onTertiaryContainer = IceWhite,
    background = VoidObsidian,
    onBackground = IceWhite,
    surface = MidnightSurface,
    onSurface = IceWhite,
    surfaceVariant = GlassContainer,
    onSurfaceVariant = CoolSlate,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = GlassContainer,
    surfaceContainerHigh = ElevatedContainer,
    surfaceContainerHighest = ColorElevatedHighest,
    outline = HairlineBorder,
    outlineVariant = HairlineBright,
    error = CoralRose,
    onError = VoidObsidian,
    errorContainer = CoralRoseDim,
    onErrorContainer = IceWhite,
)

val ZubyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZubyTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ZubyDarkColorScheme,
        typography = ZubyTypography,
        shapes = ZubyShapes,
        content = content,
    )
}
