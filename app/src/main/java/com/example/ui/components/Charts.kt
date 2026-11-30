package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.CategoryBreakdownItem
import com.example.domain.analytics.DailySpendPoint
import com.example.domain.analytics.WeeklySpendPoint
import com.example.domain.model.CurrencyCode
import com.example.domain.model.DateUtils
import com.example.ui.theme.CatSubscriptionsColor
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalHighlight
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun SpendingTrendChart(
    points: List<DailySpendPoint>,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val clampedIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val activePoint = points[clampedIndex]
    val maxVal = remember(points) { max(points.maxOf { it.amount }, 1.0) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "14-Day Spending Trend",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Tap or drag across chart to inspect day",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CharcoalHighlight)
                    .border(1.dp, CrimsonBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = activePoint.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoseSoft
                    )
                    Text(
                        text = currency.format(activePoint.amount),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size > 1 && size.width > 0) {
                            val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            selectedIndex = (fraction * (points.size - 1)).roundToInt()
                        }
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (points.size > 1 && size.width > 0) {
                            val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            selectedIndex = (fraction * (points.size - 1)).roundToInt()
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 14.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val horizontalPad = 8.dp.toPx()
                val plotWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Subtle dashed reference lines
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0.25f, 0.55f, 0.85f).forEach { ratio ->
                    val y = topPad + plotHeight * ratio
                    drawLine(
                        color = SubtleBorder.copy(alpha = 0.7f),
                        start = Offset(horizontalPad, y),
                        end = Offset(size.width - horizontalPad, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                val coords = points.mapIndexed { idx, point ->
                    val x = if (points.size == 1) {
                        horizontalPad + plotWidth / 2f
                    } else {
                        horizontalPad + (idx.toFloat() / (points.size - 1)) * plotWidth
                    }
                    val normalized = (point.amount / maxVal).toFloat().coerceIn(0f, 1f)
                    val y = topPad + plotHeight * (1f - normalized)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.lastIndex) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, topPad + plotHeight)
                        lineTo(coords.first().x, topPad + plotHeight)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                RoseVivid.copy(alpha = 0.34f),
                                CrimsonPrimary.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            startY = topPad,
                            endY = topPad + plotHeight
                        )
                    )

                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(CrimsonPrimary, RoseVivid, RoseSoft)
                        ),
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Active point crosshair & crimson glow dot
                val activeCoord = coords[clampedIndex]
                drawLine(
                    color = RoseSoft.copy(alpha = 0.45f),
                    start = Offset(activeCoord.x, topPad),
                    end = Offset(activeCoord.x, topPad + plotHeight),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
                drawCircle(
                    color = RoseVivid.copy(alpha = 0.28f),
                    radius = 11.dp.toPx(),
                    center = activeCoord
                )
                drawCircle(
                    color = RoseVivid,
                    radius = 5.dp.toPx(),
                    center = activeCoord
                )
                drawCircle(
                    color = CharcoalCard,
                    radius = 2.2.dp.toPx(),
                    center = activeCoord
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val firstLabel = DateUtils.formatAxisDay(points.first().epochDay)
            val midLabel = DateUtils.formatAxisDay(points[points.size / 2].epochDay)
            val lastLabel = "Today"
            Text(text = firstLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(text = midLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(text = lastLabel, style = MaterialTheme.typography.labelSmall, color = RoseSoft)
        }
    }
}

@Composable
fun CategoryBreakdownChart(
    items: List<CategoryBreakdownItem>,
    totalSpent: Double,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Category Breakdown",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Text(
            text = "Where your money flows across categories",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 16.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    // Base track
                    drawArc(
                        color = SubtleBorder.copy(alpha = 0.5f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    val gapAngle = if (items.size > 1) 4f else 0f
                    val availableAngle = 360f - (gapAngle * items.size)
                    var currentAngle = -90f

                    items.forEach { item ->
                        val sweep = ((item.sharePercent / 100.0).toFloat() * availableAngle)
                            .coerceAtLeast(3f)
                        drawArc(
                            color = item.accentColor,
                            startAngle = currentAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        currentAngle += sweep + gapAngle
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TOTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = currency.formatCompact(totalSpent),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { item ->
                    val animatedProgress by animateFloatAsState(
                        targetValue = (item.sharePercent / 100.0).toFloat().coerceIn(0f, 1f),
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "cat_progress_${item.label}"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(item.accentColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${currency.format(item.amount)} · ${item.sharePercent.roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = item.accentColor,
                            trackColor = CharcoalHighlight
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklySpendingChart(
    points: List<WeeklySpendPoint>,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxAmount = remember(points) { max(points.maxOf { it.amount }, 1.0) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Weekly Spending Comparison",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Last 4 rolling 7-day windows",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            Text(
                text = currency.formatCompact(points.last().amount) + " this wk",
                style = MaterialTheme.typography.labelMedium,
                color = RoseSoft,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, point ->
                val isCurrentWeek = idx == points.lastIndex
                val targetFraction = (point.amount / maxAmount).toFloat().coerceIn(0f, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "weekly_bar_$idx"
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = currency.formatCompact(point.amount),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrentWeek) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CharcoalHighlight),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val barFraction = if (point.amount > 0.0) animatedFraction.coerceAtLeast(0.08f) else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((82f * barFraction).dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (isCurrentWeek) {
                                            listOf(RoseVivid, CrimsonPrimary)
                                        } else {
                                            listOf(CatSubscriptionsColor.copy(alpha = 0.85f), CrimsonPrimary.copy(alpha = 0.55f))
                                        }
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrentWeek) RoseSoft else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
