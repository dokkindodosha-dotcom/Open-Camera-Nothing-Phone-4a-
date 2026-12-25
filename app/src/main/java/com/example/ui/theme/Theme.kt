package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class AppThemeStyle {
    MATERIAL_YOU_DYNAMIC,
    NOTHING_OBSIDIAN,
}

private val NothingObsidianColorScheme = darkColorScheme(
    primary = IvoryText,
    onPrimary = ObsidianBackground,
    primaryContainer = ObsidianSurfaceHigh,
    onPrimaryContainer = IvoryText,
    secondary = SageAccent,
    onSecondary = ObsidianBackground,
    secondaryContainer = SageContainer,
    onSecondaryContainer = SageAccent,
    tertiary = NothingRed,
    onTertiary = Color.White,
    tertiaryContainer = NothingRedContainer,
    onTertiaryContainer = NothingOnRedContainer,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SilverSecondary,
    surfaceContainerLowest = Color(0xFF070809),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = Color(0xFF17191D),
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF31363E),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF2B2F37),
    error = NothingRed,
    onError = Color.White,
)

private val NothingLightColorScheme = lightColorScheme(
    primary = ObsidianBackground,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightOnSurface,
    secondary = Color(0xFF246A52),
    onSecondary = Color.White,
    tertiary = NothingRed,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF474B55),
    outline = LightOutline,
    error = NothingRed,
)

val OpenCameraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun OpenCameraTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.MATERIAL_YOU_DYNAMIC,
    forceDarkSurface: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDark = if (forceDarkSurface) true else isSystemInDarkTheme()
    val context = LocalContext.current

    val colorScheme = when {
        themeStyle == AppThemeStyle.MATERIAL_YOU_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (isDark) {
                // Keep Material You dynamic accent tokens while ensuring deep viewfinder-friendly OLED surfaces
                dynamic.copy(
                    tertiary = dynamic.tertiary,
                    background = Color(0xFF0A0B0D),
                    surface = Color(0xFF111317),
                )
            } else {
                dynamic
            }
        }
        isDark -> NothingObsidianColorScheme
        else -> NothingLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OpenCameraTypography,
        shapes = OpenCameraShapes,
        content = content,
    )
}
