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

// Daylight palette
internal val DaylightBackground = Color(0xFFF2F4F8)
internal val DaylightSurface = Color(0xFFFFFFFF)
internal val DaylightSurfaceVariant = Color(0xFFE9EDF5)
internal val DaylightPrimary = Color(0xFF5C4AE4)
internal val DaylightSecondary = Color(0xFF0F7E59)
internal val DaylightTertiary = Color(0xFFA86B00)
internal val DaylightOnSurface = Color(0xFF121724)
internal val DaylightOnSurfaceVariant = Color(0xFF56617A)
internal val DaylightOutline = Color(0xFFD4DAE6)
internal val DaylightHeroContainer = Color(0xFFECE8FF)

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
