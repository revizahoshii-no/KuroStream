package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KuroDarkColorScheme = darkColorScheme(
    primary = CrimsonEmber,
    onPrimary = OnCrimson,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = CrispFrost,
    secondary = SolarAmber,
    onSecondary = OnAmber,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = SolarAmber,
    tertiary = JadeCyan,
    onTertiary = ObsidianVoid,
    tertiaryContainer = JadeContainer,
    onTertiaryContainer = JadeCyan,
    background = ObsidianVoid,
    onBackground = CrispFrost,
    surface = MidnightSlate,
    onSurface = CrispFrost,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLow = MidnightSlate,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = SurfaceHighlight,
    outline = SubtleOutline,
    outlineVariant = SubtleOutline,
    error = ErrorRose,
    onError = ObsidianVoid,
)

private val KuroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KuroStreamTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KuroDarkColorScheme,
        typography = KuroTypography,
        shapes = KuroShapes,
        content = content,
    )
}
