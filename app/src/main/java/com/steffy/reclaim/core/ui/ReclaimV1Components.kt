package com.steffy.reclaim.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.domain.DailyGpPoint
import com.steffy.reclaim.domain.Pillar
import com.steffy.reclaim.ui.theme.pillarColor

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    centerText: String,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    strokeWidth: Dp = 7.dp,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = clamped * 360f,
                useCenter = false,
                style = stroke,
            )
        }
        Text(
            text = centerText,
            style = if (size >= 64.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun PillarPill(
    pillar: Pillar,
    modifier: Modifier = Modifier,
) {
    val accent = pillarColor(pillar)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Text(
            text = pillar.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@Composable
fun WeeklyGpBarChart(
    points: List<DailyGpPoint>,
    modifier: Modifier = Modifier,
) {
    val maxGp = (points.maxOfOrNull { it.gp } ?: 0).coerceAtLeast(30)
    val todayColor = MaterialTheme.colorScheme.primary
    val normalColor = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        points.forEach { pt ->
            val ratio = (pt.gp.toFloat() / maxGp.toFloat()).coerceIn(0.08f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = "${pt.gp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pt.isToday) todayColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                )
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .width(24.dp)
                        .height((ratio * 76f).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (pt.isToday) todayColor else normalColor),
                )
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (pt.isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
