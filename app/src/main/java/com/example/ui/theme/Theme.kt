package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ViewerDarkColorScheme = darkColorScheme(
    primary = VfdCyan,
    onPrimary = ChassisBlack,
    primaryContainer = VfdCyanContainer,
    onPrimaryContainer = VfdCyanBright,
    secondary = CrispSilver,
    onSecondary = ChassisBlack,
    secondaryContainer = ButtonSurfaceGrey,
    onSecondaryContainer = CrispWhite,
    tertiary = EngravedSilver,
    onTertiary = ChassisBlack,
    tertiaryContainer = DeckSurfaceGrey,
    onTertiaryContainer = CrispSilver,
    background = ChassisBlack,
    onBackground = CrispWhite,
    surface = DeckPanelDark,
    onSurface = CrispWhite,
    surfaceVariant = DeckSurfaceGrey,
    onSurfaceVariant = EngravedSilver,
    surfaceContainerLowest = VfdGlassBlack,
    surfaceContainerLow = DeckPanelDark,
    surfaceContainer = DeckSurfaceGrey,
    surfaceContainerHigh = ButtonSurfaceGrey,
    surfaceContainerHighest = BezelGrey,
    outline = BezelGrey,
    outlineVariant = DeckSurfaceGrey,
    error = CrispWhite,
    onError = ChassisBlack
)

val ViewerShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun ViewerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ViewerDarkColorScheme,
        typography = ViewerTypography,
        shapes = ViewerShapes,
        content = content
    )
}
