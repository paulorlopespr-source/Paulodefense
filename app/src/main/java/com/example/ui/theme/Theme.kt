package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlueprintColorScheme = darkColorScheme(
    primary = AmberPath,
    onPrimary = Slate950,
    primaryContainer = AmberDark,
    onPrimaryContainer = AmberLight,
    secondary = CyanAccent,
    onSecondary = Slate950,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = CyanAccent,
    tertiary = MintShield,
    onTertiary = Slate950,
    tertiaryContainer = MintDark,
    onTertiaryContainer = MintShield,
    background = Slate900,
    onBackground = Slate100,
    surface = Slate850,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate300,
    outline = Slate600,
    outlineVariant = Slate700,
    error = RedInvalid,
    onError = Slate100,
    errorContainer = RedDark,
    onErrorContainer = RoseEnemy,
)

private val BlueprintShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun RotaDefesaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BlueprintColorScheme,
        typography = Typography,
        shapes = BlueprintShapes,
        content = content,
    )
}
