package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FoodLoopLightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = TerracottaSecondary,
    onSecondary = OnTerracottaSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = OchreTertiary,
    onTertiary = OnOchreTertiary,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OnOchreContainer,
    background = IvoryBackground,
    onBackground = OnIvory,
    surface = WarmWhiteSurface,
    onSurface = OnIvory,
    surfaceVariant = SoftOatSurfaceVariant,
    onSurfaceVariant = OnSurfaceVariantMuted,
    outline = OutlineSubtle,
    outlineVariant = OutlineVariantSoft,
    error = ErrorRed,
    errorContainer = ErrorContainerLight
)

private val FoodLoopDarkColors = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = OnDarkEmeraldPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = OnDarkEmeraldContainer,
    secondary = DarkTerracottaSecondary,
    onSecondary = OnDarkTerracottaSecondary,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = OnDarkTerracottaContainer,
    tertiary = DarkOchreTertiary,
    onTertiary = OnDarkOchreTertiary,
    tertiaryContainer = DarkOchreContainer,
    onTertiaryContainer = OnDarkOchreContainer,
    background = ForestBackgroundDark,
    onBackground = OnForestDark,
    surface = ForestSurfaceDark,
    onSurface = OnForestDark,
    surfaceVariant = ForestSurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = ForestSurfaceVariantDark
)

val FoodLoopShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FoodLoopTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FoodLoopDarkColors else FoodLoopLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = FoodLoopTypography,
        shapes = FoodLoopShapes,
        content = content
    )
}
