package com.steffy.reclaim.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.domain.DailyGpPoint
import com.steffy.reclaim.domain.GoalPaceStatus
import com.steffy.reclaim.domain.Pillar
import com.steffy.reclaim.ui.theme.ReclaimRadius
import com.steffy.reclaim.ui.theme.ReclaimSpace
import com.steffy.reclaim.ui.theme.pillarColor

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    centerText: String,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    strokeWidth: Dp = 7.dp,
    accessibilityLabel: String = centerText,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360),
        label = "ring_progress",
    )
    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = accessibilityLabel },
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
                sweepAngle = animated * 360f,
                useCenter = false,
                style = stroke,
            )
        }
        Text(
            text = centerText,
            style = if (size >= 68.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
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
            .clip(RoundedCornerShape(ReclaimRadius.pill))
            .background(accent.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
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
fun StatusBadge(
    status: GoalPaceStatus,
    modifier: Modifier = Modifier,
) {
    val color = when (status) {
        GoalPaceStatus.AHEAD, GoalPaceStatus.COMPLETED -> MaterialTheme.colorScheme.secondary
        GoalPaceStatus.ON_TRACK -> MaterialTheme.colorScheme.primary
        GoalPaceStatus.BEHIND -> MaterialTheme.colorScheme.tertiary
        GoalPaceStatus.STARTING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(ReclaimRadius.pill))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
fun GoalSparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (values.isEmpty()) return
    val series = if (values.size == 1) listOf(values.first(), values.first()) else values
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .semantics { contentDescription = "7-day goal points trend" },
    ) {
        val pad = 8.dp.toPx()
        val maxVal = (series.maxOrNull() ?: 10f).coerceAtLeast(10f)
        val minVal = (series.minOrNull() ?: 0f).coerceAtMost(0f)
        val span = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = (size.width - pad * 2) / (series.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        var lastOffset = Offset.Zero

        series.forEachIndexed { i, v ->
            val x = pad + i * stepX
            val y = size.height - pad - ((v - minVal) / span) * (size.height - pad * 2)
            val pt = Offset(x, y)
            if (i == 0) {
                linePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, size.height - pad)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                linePath.lineTo(pt.x, pt.y)
                fillPath.lineTo(pt.x, pt.y)
            }
            lastOffset = pt
        }
        fillPath.lineTo(lastOffset.x, size.height - pad)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent)),
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(color = color, radius = 4.dp.toPx(), center = lastOffset)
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
            .height(132.dp)
            .semantics { contentDescription = "7-day earned points bar chart" },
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
                        .padding(vertical = ReclaimSpace.xs)
                        .width(24.dp)
                        .height((ratio * 78f).dp)
                        .clip(RoundedCornerShape(7.dp))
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

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ReclaimRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(ReclaimSpace.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ReclaimSpace.sm),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction, shape = RoundedCornerShape(ReclaimRadius.button)) {
                    Text(actionLabel)
                }
            }
        }
    }
}
