package com.steffy.reclaim.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.ui.theme.PastelMutedText

const val WELLNESS_DISCLAIMER_TEXT =
    "General wellness and habit planning only — not medical, dietary, or exercise advice. " +
        "Talk to a doctor before changing your food, movement, or weight plan."

/** Calm non-medical disclaimer required on calculation and guidance surfaces (PDR-001). */
@Composable
fun WellnessDisclaimerBanner(
    modifier: Modifier = Modifier,
    text: String = WELLNESS_DISCLAIMER_TEXT,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.55f))
            .border(1.dp, Color(0xFFE3D3F5), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics { stateDescription = "Wellness disclaimer" },
    ) {
        Text(
            text = "ℹ️ $text",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = PastelMutedText,
        )
    }
}
