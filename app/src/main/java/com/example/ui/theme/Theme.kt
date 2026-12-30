package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

@Immutable
data class DokanStatusColors(
    val wellStocked: Color,
    val wellStockedContainer: Color,
    val lowStock: Color,
    val lowStockContainer: Color,
    val outOfStock: Color,
    val outOfStockContainer: Color,
)

val LocalDokanStatusColors = staticCompositionLocalOf {
    DokanStatusColors(
        wellStocked = StatusWellStockedLight,
        wellStockedContainer = StatusWellStockedContainerLight,
        lowStock = StatusLowStockLight,
        lowStockContainer = StatusLowStockContainerLight,
        outOfStock = StatusOutOfStockLight,
        outOfStockContainer = StatusOutOfStockContainerLight,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = DokanRedPrimary,
    onPrimary = Color.White,
    primaryContainer = DokanRedSoft,
    onPrimaryContainer = DokanOnRedSoft,
    secondary = DokanRubySecondary,
    onSecondary = Color.White,
    secondaryContainer = DokanRoseContainer,
    onSecondaryContainer = DokanOnRoseContainer,
    tertiary = DokanCharcoalTertiary,
    onTertiary = Color.White,
    tertiaryContainer = DokanCharcoalContainer,
    onTertiaryContainer = DokanOnCharcoalContainer,
    error = DokanRedDeep,
    onError = Color.White,
    errorContainer = StatusOutOfStockContainerLight,
    onErrorContainer = Color(0xFF4C0505),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = StatusOutOfStockDark,
    onError = Color(0xFF4C0505),
    errorContainer = StatusOutOfStockContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

private val AmarDokanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AmarDokanTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) {
        DokanStatusColors(
            wellStocked = StatusWellStockedDark,
            wellStockedContainer = StatusWellStockedContainerDark,
            lowStock = StatusLowStockDark,
            lowStockContainer = StatusLowStockContainerDark,
            outOfStock = StatusOutOfStockDark,
            outOfStockContainer = StatusOutOfStockContainerDark,
        )
    } else {
        DokanStatusColors(
            wellStocked = StatusWellStockedLight,
            wellStockedContainer = StatusWellStockedContainerLight,
            lowStock = StatusLowStockLight,
            lowStockContainer = StatusLowStockContainerLight,
            outOfStock = StatusOutOfStockLight,
            outOfStockContainer = StatusOutOfStockContainerLight,
        )
    }

    CompositionLocalProvider(LocalDokanStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AmarDokanTypography,
            shapes = AmarDokanShapes,
            content = content,
        )
    }
}
