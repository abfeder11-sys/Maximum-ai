package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.preferences.TextScaleOption
import com.example.data.preferences.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = MaxPrimaryLight,
    onPrimary = MaxOnPrimaryLight,
    primaryContainer = MaxPrimaryContainerLight,
    onPrimaryContainer = MaxOnPrimaryContainerLight,
    secondary = MaxSecondaryLight,
    onSecondary = MaxOnSecondaryLight,
    secondaryContainer = MaxSecondaryContainerLight,
    onSecondaryContainer = MaxOnSecondaryContainerLight,
    tertiary = MaxTertiaryLight,
    background = MaxBackgroundLight,
    onBackground = MaxOnBackgroundLight,
    surface = MaxSurfaceLight,
    onSurface = MaxOnSurfaceLight,
    surfaceVariant = MaxSurfaceVariantLight,
    onSurfaceVariant = MaxOnSurfaceVariantLight,
    outline = MaxOutlineLight,
    error = MaxError,
    errorContainer = MaxErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MaxLime,
    onPrimary = MaxOnLime,
    primaryContainer = MaxLimeContainerDark,
    onPrimaryContainer = MaxLime,
    secondary = MaxPeriwinkle,
    onSecondary = MaxOnBackgroundDark,
    secondaryContainer = MaxPeriwinkleContainerDark,
    onSecondaryContainer = MaxPeriwinkle,
    tertiary = MaxSkyBlue,
    background = MaxBackgroundDark,
    onBackground = MaxOnBackgroundDark,
    surface = MaxSurfaceDark,
    onSurface = MaxOnSurfaceDark,
    surfaceVariant = MaxSurfaceVariantDark,
    onSurfaceVariant = MaxOnSurfaceVariantDark,
    outline = MaxOutlineDark,
    error = MaxError,
    errorContainer = MaxErrorContainerDark
)

val MaximumShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MaximumTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    textScale: TextScaleOption = TextScaleOption.NORMAL,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val typography = buildMaximumTypography(textScale.scaleFactor)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = MaximumShapes,
            content = content
        )
    }
}
