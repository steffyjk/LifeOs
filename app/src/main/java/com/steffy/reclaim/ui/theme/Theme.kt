package com.steffy.reclaim.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.steffy.reclaim.domain.ThemeMode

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

@Composable
fun ReclaimTheme(
    themeMode: ThemeMode = ThemeMode.OBSIDIAN,
    content: @Composable () -> Unit,
) {
    val scheme = when (themeMode) {
        ThemeMode.OBSIDIAN -> ObsidianColors
        ThemeMode.SAGE -> SageDarkColors
        ThemeMode.DAYLIGHT -> LightColors
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = ReclaimTypography,
        content = content,
    )
}
