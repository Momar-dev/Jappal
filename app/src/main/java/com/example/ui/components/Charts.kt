package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.FcfaFormatter
import com.example.domain.model.MonthlyRevenuePoint
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun MonthlyFinanceChart(
    points: List<MonthlyRevenuePoint>,
    modifier: Modifier = Modifier,
    showExpenses: Boolean = false
) {
    val maxValue = points.maxOfOrNull {
        if (showExpenses) maxOf(it.revenueXof, it.expenseXof) else it.revenueXof
    }?.coerceAtLeast(1L) ?: 1L
    val hasData = points.any { it.revenueXof > 0L || (showExpenses && it.expenseXof > 0L) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (hasData) "Max : ${FcfaFormatter.formatCompact(maxValue)} FCFA" else "En attente de paiements",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(color = PrimaryBlue, label = "Recettes")
                if (showExpenses) {
                    LegendDot(color = ErrorRed, label = "Dépenses")
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val gridColor = BorderSubtle
            val barCount = points.size.coerceAtLeast(1)
            val slotWidth = size.width / barCount

            repeat(3) { idx ->
                val y = size.height * (idx / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            points.forEachIndexed { idx, point ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val maxBarHeight = size.height - 8.dp.toPx()
                if (showExpenses) {
                    val bw = (slotWidth * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
                    val gap = 3.dp.toPx()
                    val revH = if (point.revenueXof > 0L) {
                        ((point.revenueXof.toFloat() / maxValue) * maxBarHeight).coerceAtLeast(6.dp.toPx())
                    } else 3.dp.toPx()
                    val expH = if (point.expenseXof > 0L) {
                        ((point.expenseXof.toFloat() / maxValue) * maxBarHeight).coerceAtLeast(6.dp.toPx())
                    } else 3.dp.toPx()

                    drawRoundRect(
                        color = if (point.revenueXof > 0L) PrimaryBlue else gridColor,
                        topLeft = Offset(centerX - bw - gap / 2f, size.height - revH),
                        size = Size(bw, revH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        color = if (point.expenseXof > 0L) ErrorRed else gridColor.copy(alpha = 0.7f),
                        topLeft = Offset(centerX + gap / 2f, size.height - expH),
                        size = Size(bw, expH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                } else {
                    val bw = (slotWidth * 0.44f).coerceIn(14.dp.toPx(), 28.dp.toPx())
                    val h = if (point.revenueXof > 0L) {
                        ((point.revenueXof.toFloat() / maxValue) * maxBarHeight).coerceAtLeast(8.dp.toPx())
                    } else 4.dp.toPx()
                    val barColor = when {
                        point.revenueXof == 0L -> gridColor
                        idx == points.lastIndex -> AccentGold
                        else -> PrimaryBlue
                    }
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(centerX - bw / 2f, size.height - h),
                        size = Size(bw, h),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
fun CategoryBreakdownBar(
    items: List<Triple<String, Long, Color>>,
    modifier: Modifier = Modifier
) {
    val total = items.sumOf { it.second }.coerceAtLeast(1L)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(BorderSubtle)
        ) {
            items.filter { it.second > 0L }.forEach { (_, amount, color) ->
                Box(
                    modifier = Modifier
                        .weight(amount.toFloat() / total.toFloat())
                        .height(10.dp)
                        .background(color)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        items.forEach { (name, amount, color) ->
            val pct = ((amount.toFloat() / total.toFloat()) * 100f).toInt()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = name, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Text(
                    text = "${FcfaFormatter.format(amount)} ($pct%)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (amount > 0L) SuccessGreen else TextMuted
                )
            }
        }
    }
}
