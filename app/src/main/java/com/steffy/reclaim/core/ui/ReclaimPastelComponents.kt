package com.steffy.reclaim.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steffy.reclaim.R
import com.steffy.reclaim.ui.theme.PastelGlassBorder
import com.steffy.reclaim.ui.theme.PastelGlassStrong
import com.steffy.reclaim.ui.theme.PastelGlassSurface
import com.steffy.reclaim.ui.theme.PastelLavenderBg
import com.steffy.reclaim.ui.theme.PastelMidBg
import com.steffy.reclaim.ui.theme.PastelMutedText
import com.steffy.reclaim.ui.theme.PastelPinkBg
import com.steffy.reclaim.ui.theme.PastelPlumText
import com.steffy.reclaim.ui.theme.PastelPurpleEnd
import com.steffy.reclaim.ui.theme.PastelPurpleMid
import com.steffy.reclaim.ui.theme.PastelPurpleStart
import com.steffy.reclaim.ui.theme.PastelTrackTint
import com.steffy.reclaim.ui.theme.LocalReclaimEveningDark

enum class MascotExpression(@DrawableRes val drawableRes: Int, val contentDesc: String) {
    HAPPY(R.drawable.mascot_happy, "Happy LifeOs companion"),
    FOCUSED(R.drawable.mascot_focused, "Focused LifeOs companion"),
    PROUD(R.drawable.mascot_proud, "Proud LifeOs companion"),
    SLEEPY(R.drawable.mascot_sleepy, "Sleepy LifeOs companion"),
    COACH(R.drawable.mascot_coach, "Mentor coach LifeOs companion"),
}

@Composable
fun ReclaimPastelBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val evening = LocalReclaimEveningDark.current
    val colors = if (evening) {
        listOf(Color(0xFF2B2140), Color(0xFF3A2C56), Color(0xFF4A3568))
    } else {
        listOf(PastelLavenderBg, PastelMidBg, PastelPinkBg)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = colors,
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 2000f),
                ),
            ),
        content = content,
    )
}

@Composable
fun ReclaimGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val evening = LocalReclaimEveningDark.current
    val baseModifier = modifier
        .shadow(
            elevation = 8.dp,
            shape = shape,
            ambientColor = PastelPurpleMid.copy(alpha = 0.14f),
            spotColor = PastelPurpleMid.copy(alpha = 0.12f),
        )
        .clip(shape)
        .background(
            when {
                evening && strong -> Color(0xE3F2EBFF)
                evening -> Color(0xD9EFE7FB)
                strong -> PastelGlassStrong
                else -> PastelGlassSurface
            },
        )
        .border(1.dp, if (evening) Color(0x99B79CE8) else PastelGlassBorder, shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(role = Role.Button, onClick = onClick)
            } else {
                Modifier
            },
        )
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun ReclaimGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(50)
    val brush = if (enabled) {
        Brush.linearGradient(listOf(PastelPurpleStart, PastelPurpleMid, PastelPurpleEnd))
    } else {
        Brush.linearGradient(listOf(Color(0xFFCBBBF0), Color(0xFFBBA8E6)))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = PastelPurpleEnd.copy(alpha = 0.32f),
                spotColor = PastelPurpleEnd.copy(alpha = 0.28f),
            )
            .clip(shape)
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.32f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )
    }
}

@Composable
fun ReclaimPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val bgModifier = if (selected) {
        Modifier.background(Brush.linearGradient(listOf(PastelPurpleStart, PastelPurpleEnd)))
    } else {
        Modifier
            .background(PastelGlassSurface)
            .border(1.dp, PastelGlassBorder, shape)
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .then(bgModifier)
            .clickable(role = Role.Tab, onClick = onClick),
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(0.dp, Color.Transparent),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else PastelMutedText,
        )
    }
}

@Composable
fun ReclaimMascotSprite(
    expression: MascotExpression,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    tiltDegrees: Float = 0f,
    peekTopCrop: Boolean = false,
) {
    val imageModifier = if (peekTopCrop) {
        Modifier
            .size(width = size, height = size * 0.72f)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
    } else {
        Modifier.size(size)
    }
    Image(
        painter = painterResource(id = expression.drawableRes),
        contentDescription = expression.contentDesc,
        modifier = modifier
            .rotate(tiltDegrees)
            .then(imageModifier),
        contentScale = if (peekTopCrop) ContentScale.Crop else ContentScale.Fit,
        alignment = Alignment.TopCenter,
    )
}

@Composable
fun ReclaimPastelProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 9.dp,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "pastel_bar",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(PastelTrackTint),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(PastelPurpleStart, PastelPurpleEnd))),
        )
    }
}

@Composable
fun ReclaimWeightTrendChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    targetValue: Float? = null,
    showMovingAverage: Boolean = false,
) {
    if (values.isEmpty()) return
    val series = if (values.size == 1) listOf(values.first(), values.first()) else values
    val cachedSeries = series
    val cachedTarget = targetValue
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .semantics {
                contentDescription = if (showMovingAverage) {
                    "7-day moving average weight chart"
                } else {
                    "Weight progress chart"
                }
            },
    ) {
        val series = cachedSeries
        val targetValue = cachedTarget
        val pad = 12.dp.toPx()
        val maxVal = (series.maxOrNull() ?: 100f) + 0.5f
        val minVal = (series.minOrNull() ?: 50f) - 0.5f
        val span = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = (size.width - pad * 2) / (series.size - 1).coerceAtLeast(1)

        val points = series.mapIndexed { idx, v ->
            val x = pad + idx * stepX
            val y = size.height - pad - ((v - minVal) / span) * (size.height - pad * 2)
            Offset(x, y)
        }

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, pt ->
            if (idx == 0) {
                linePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, size.height - pad)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                val prev = points[idx - 1]
                val midX = (prev.x + pt.x) / 2f
                linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
            }
        }
        fillPath.lineTo(points.last().x, size.height - pad)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    PastelPurpleStart.copy(alpha = 0.28f),
                    PastelPinkBg.copy(alpha = 0.04f),
                ),
            ),
        )
        drawPath(
            path = linePath,
            color = PastelPurpleEnd,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        if (targetValue != null) {
            val y = size.height - pad - ((targetValue - minVal) / span) * (size.height - pad * 2)
            drawLine(
                color = PastelPurpleEnd.copy(alpha = 0.4f),
                start = Offset(pad, y),
                end = Offset(size.width - pad, y),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
        drawLine(
            color = PastelMutedText.copy(alpha = 0.3f),
            start = Offset(pad, size.height - pad),
            end = Offset(size.width - pad, size.height - pad),
            strokeWidth = 1.dp.toPx(),
        )
        points.forEachIndexed { idx, pt ->
            val isLast = idx == points.lastIndex
            drawCircle(
                color = if (isLast) PastelPurpleEnd else Color.White,
                radius = if (isLast) 5.dp.toPx() else 4.dp.toPx(),
                center = pt,
            )
            if (!isLast) {
                drawCircle(
                    color = PastelPurpleEnd,
                    radius = 4.dp.toPx(),
                    center = pt,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun PastelCheckCircle(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val bgModifier = if (checked) {
        Modifier.background(Brush.linearGradient(listOf(PastelPurpleStart, PastelPurpleEnd)))
    } else {
        Modifier
            .background(Color.White.copy(alpha = 0.68f))
            .border(2.dp, Color(0xFFD9C8F0), CircleShape)
    }
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(bgModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Text(
                text = "✓",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black,
                color = Color.White,
            )
        }
    }
}

@Composable
fun PastelSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val evening = LocalReclaimEveningDark.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (evening) MaterialTheme.colorScheme.onSurface else PastelPlumText,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (evening) MaterialTheme.colorScheme.onSurfaceVariant else PastelMutedText,
            )
        }
    }
}
