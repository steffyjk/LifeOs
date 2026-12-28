package com.steffy.reclaim.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.steffy.reclaim.domain.ThemeMode

/** True while the Evening Dark Lavender palette is active (PDR-003). */
val LocalReclaimEveningDark = staticCompositionLocalOf { false }

private val LightColors = lightColorScheme(
    primary = DaylightPrimary,
    onPrimary = DaylightSurface,
    secondary = DaylightSecondary,
    onSecondary = DaylightSurface,
    tertiary = DaylightTertiary,
    onTertiary = DaylightSurface,
    secondaryContainer = DaylightHeroContainer,
    onSecondaryContainer = DaylightOnSurface,
    background = DaylightBackground,
    surface = DaylightSurface,
    onSurface = DaylightOnSurface,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = DaylightOnSurfaceVariant,
    outlineVariant = DaylightOutline,
)

private val SageDarkColors = darkColorScheme(
    primary = ReclaimLightGreen,
    onPrimary = ReclaimDarkBackground,
    secondary = ReclaimLightSage,
    onSecondary = ReclaimDarkBackground,
    tertiary = ReclaimDarkCompletion,
    onTertiary = ReclaimDarkOnCompletion,
    secondaryContainer = ReclaimDarkPlanSurface,
    onSecondaryContainer = ReclaimDarkPlanContent,
    background = ReclaimDarkBackground,
    surface = ReclaimDarkSurface,
    surfaceVariant = ReclaimDarkSurfaceVariant,
    onSurfaceVariant = ReclaimDarkOnSurfaceVariant,
    outlineVariant = ReclaimDarkOutline,
)

private val ObsidianColors = darkColorScheme(
    primary = ObsidianPrimary,
    onPrimary = ObsidianOnPrimary,
    secondary = ObsidianSecondary,
    onSecondary = ObsidianBackground,
    tertiary = ObsidianTertiary,
    onTertiary = ObsidianBackground,
    secondaryContainer = ObsidianHeroContainer,
    onSecondaryContainer = ObsidianOnSurface,
    background = ObsidianBackground,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    outlineVariant = ObsidianOutline,
)

private val EveningLavenderColors = darkColorScheme(
    primary = Color(0xFFB9A0FF),
    onPrimary = Color(0xFF1B1329),
    secondary = Color(0xFF7FD0A6),
    onSecondary = Color(0xFF10241A),
    tertiary = Color(0xFFE6B07A),
    onTertiary = Color(0xFF2A1A0A),
    secondaryContainer = Color(0xFF3A2E52),
    onSecondaryContainer = Color(0xFFF0E7FF),
    background = Color(0xFF1A1426),
    surface = Color(0xFF241B36),
    onSurface = Color(0xFFF1EAFB),
    surfaceVariant = Color(0xFF32274A),
    onSurfaceVariant = Color(0xFFC7B8DE),
    outlineVariant = Color(0xFF4B3D6B),
)

@Composable
fun ReclaimTheme(
    themeMode: ThemeMode = ThemeMode.DAYLIGHT,
    content: @Composable () -> Unit,
) {
    val scheme = when (themeMode) {
        ThemeMode.OBSIDIAN -> ObsidianColors
        ThemeMode.SAGE -> SageDarkColors
        ThemeMode.DAYLIGHT -> LightColors
        ThemeMode.EVENING_LAVENDER -> EveningLavenderColors
    }
    val isEveningDark = themeMode == ThemeMode.EVENING_LAVENDER
    CompositionLocalProvider(LocalReclaimEveningDark provides isEveningDark) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ReclaimTypography,
            content = content,
        )
    }
}
