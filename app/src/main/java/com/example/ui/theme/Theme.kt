package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FogDarkColorScheme = darkColorScheme(
    primary = EntityCrimson,
    onPrimary = BoneWhite,
    primaryContainer = BloodDark,
    onPrimaryContainer = CrimsonGlow,
    secondary = GeneratorAmber,
    onSecondary = VoidBlack,
    secondaryContainer = AmberDark,
    onSecondaryContainer = GeneratorAmber,
    tertiary = AuraTeal,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = BoneWhite,
    surface = FogCharcoal,
    onSurface = BoneWhite,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = AshGray,
    outline = BorderMist,
    error = CrimsonGlow,
    onError = VoidBlack
)

val FogShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp)
)

@Composable
fun FogByDawnTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FogDarkColorScheme,
        typography = FogTypography,
        shapes = FogShapes,
        content = content
    )
}
