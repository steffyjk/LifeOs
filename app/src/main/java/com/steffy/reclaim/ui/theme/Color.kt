package com.steffy.reclaim.ui.theme

import androidx.compose.ui.graphics.Color
import com.steffy.reclaim.domain.Pillar

// Existing Botanical Sage palette (preserved!)
internal val ReclaimGreen = Color(0xFF3F6656)
internal val ReclaimSage = Color(0xFF547967)
internal val ReclaimLightGreen = Color(0xFFA9D2BA)
internal val ReclaimLightSage = Color(0xFF9AB9A5)
internal val ReclaimLightBackground = Color(0xFFF5F8F5)
internal val ReclaimLightSurface = Color(0xFFFFFFFF)
internal val ReclaimLightSurfaceVariant = Color(0xFFE9F0EA)
internal val ReclaimLightOnSurfaceVariant = Color(0xFF52635A)
internal val ReclaimLightPlanSurface = Color(0xFFE2EEE6)
internal val ReclaimLightPlanContent = Color(0xFF264436)
internal val ReclaimDarkBackground = Color(0xFF101512)
internal val ReclaimDarkSurface = Color(0xFF171F1A)
internal val ReclaimDarkSurfaceVariant = Color(0xFF29332C)
internal val ReclaimDarkOnSurfaceVariant = Color(0xFFB6C3B9)
internal val ReclaimDarkPlanSurface = Color(0xFF293A30)
internal val ReclaimDarkPlanContent = Color(0xFFDDECE2)
internal val ReclaimLightCompletion = Color(0xFFE4CA8A)
internal val ReclaimLightOnCompletion = Color(0xFF403416)
internal val ReclaimDarkCompletion = Color(0xFF80672E)
internal val ReclaimDarkOnCompletion = Color(0xFFF8EFD4)
internal val ReclaimLightOutline = Color(0xFFCAD5CE)
internal val ReclaimDarkOutline = Color(0xFF415047)

// Blueprint Obsidian + Violet palette
internal val ObsidianBackground = Color(0xFF080B12)
internal val ObsidianSurface = Color(0xFF111624)
internal val ObsidianSurfaceVariant = Color(0xFF192136)
internal val ObsidianPrimary = Color(0xFF8B7CFF)
internal val ObsidianOnPrimary = Color(0xFFFFFFFF)
internal val ObsidianSecondary = Color(0xFF3DD598)
internal val ObsidianTertiary = Color(0xFFF5B544)
internal val ObsidianOnSurface = Color(0xFFF4F6FB)
internal val ObsidianOnSurfaceVariant = Color(0xFF98A5C2)
internal val ObsidianOutline = Color(0xFF25304A)
internal val ObsidianHeroContainer = Color(0xFF1A1636)

// Daylight Pastel Lavender-Pink Companion palette (signature default)
internal val DaylightBackground = Color(0xFFF3E4F8)
internal val DaylightSurface = Color(0xCCFFFFFF)
internal val DaylightSurfaceVariant = Color(0xFFEBE0FA)
internal val DaylightPrimary = Color(0xFF7B48E8)
internal val DaylightSecondary = Color(0xFF35925E)
internal val DaylightTertiary = Color(0xFF9A5B09)
internal val DaylightOnSurface = Color(0xFF261D3A)
internal val DaylightOnSurfaceVariant = Color(0xFF6E5F86)
internal val DaylightOutline = Color(0xFFE7D8F6)
internal val DaylightHeroContainer = Color(0xFFEDE0FC)

// Pastel Backdrop & Glass System Tokens
val PastelLavenderBg = Color(0xFFE8D5FA)
val PastelMidBg = Color(0xFFF5E6F6)
val PastelPinkBg = Color(0xFFFCE3EE)
val PastelPlumText = Color(0xFF261D3A)
val PastelMutedText = Color(0xFF6E5F86)
val PastelPurpleStart = Color(0xFF9C7CF8)
val PastelPurpleMid = Color(0xFF865CF0)
val PastelPurpleEnd = Color(0xFF7648E5)
val PastelGlassSurface = Color(0xB8FFFFFF)
val PastelGlassStrong = Color(0xD6FFFFFF)
val PastelGlassBorder = Color(0xEBFFFFFF)
val PastelTrackTint = Color(0xCCE2D0F5)
val PastelSuccessGreen = Color(0xFF35925E)
val PastelWarningBg = Color(0xFFFFF4E3)
val PastelWarningBgEnd = Color(0xFFFCE9D5)
val PastelWarningInk = Color(0xFF7A4909)
val PastelTileStepsBg = Color(0xFFFCEADF)
val PastelTileSleepBg = Color(0xFFEAE2FC)
val PastelTileWaterBg = Color(0xFFE1F0FC)
val PastelTileMealBg = Color(0xFFFCE1E9)
val PastelBotNavBg = Color(0xC7FFFFFF)

// Canonical 4-Pillar Accents
val PillarLifeColor = Color(0xFF8B7CFF)
val PillarHealthColor = Color(0xFF3DD598)
val PillarRelationshipsColor = Color(0xFFFF9A62)
val PillarMoneyColor = Color(0xFFF5B544)

fun pillarColor(pillar: Pillar): Color = when (pillar) {
    Pillar.LIFE -> PillarLifeColor
    Pillar.HEALTH -> PillarHealthColor
    Pillar.RELATIONSHIPS -> PillarRelationshipsColor
    Pillar.MONEY -> PillarMoneyColor
}
