package com.example.moneytracker.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneytracker.ui.theme.*

data class ChartDataPoint(
    val label: String,
    val value: Float
)

@Composable
fun LineChart(
    dataPoints: List<ChartDataPoint>,
    modifier: Modifier = Modifier
) {
    if (dataPoints.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("暂无数据", color = TextHint, fontSize = 14.sp)
        }
        return
    }

    val textMeasurer = rememberTextMeasurer()
    val maxValue = dataPoints.maxOf { it.value }.coerceAtLeast(1f)
    val labelStyle = TextStyle(fontSize = 10.sp, color = TextSecondary, textAlign = TextAlign.Center)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val paddingLeft = 48.dp.toPx()
            val paddingRight = 16.dp.toPx()
            val paddingTop = 16.dp.toPx()
            val paddingBottom = 8.dp.toPx()

            val chartWidth = size.width - paddingLeft - paddingRight
            val chartHeight = size.height - paddingTop - paddingBottom

            // Grid lines (4 horizontal)
            val gridCount = 4
            for (i in 0..gridCount) {
                val y = paddingTop + chartHeight * i / gridCount
                drawLine(
                    color = ChartGrid,
                    start = Offset(paddingLeft, y),
                    end = Offset(size.width - paddingRight, y),
                    strokeWidth = 1f
                )

                val gridValue = maxValue * (gridCount - i) / gridCount
                val label = if (gridValue >= 10000) {
                    "%.1fw".format(gridValue / 10000)
                } else if (gridValue >= 1) {
                    "%.0f".format(gridValue)
                } else {
                    "0"
                }
                val measured = textMeasurer.measure(label, labelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        paddingLeft - measured.size.width - 6.dp.toPx(),
                        y - measured.size.height / 2f
                    )
                )
            }

            if (dataPoints.size == 1) {
                val x = paddingLeft + chartWidth / 2
                val y = paddingTop + chartHeight * (1 - dataPoints[0].value / maxValue)
                drawCircle(color = ChartDot, radius = 5.dp.toPx(), center = Offset(x, y))
                return@Canvas
            }

            val stepX = chartWidth / (dataPoints.size - 1).coerceAtLeast(1)

            val points = dataPoints.mapIndexed { index, dp ->
                val x = paddingLeft + stepX * index
                val y = paddingTop + chartHeight * (1 - dp.value / maxValue)
                Offset(x, y)
            }

            // Fill area
            val fillPath = Path().apply {
                moveTo(points.first().x, paddingTop + chartHeight)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, paddingTop + chartHeight)
                close()
            }
            drawPath(fillPath, color = ChartFill)

            // Line
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                linePath,
                color = ChartLine,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Dots
            points.forEach { point ->
                drawCircle(color = White, radius = 4.dp.toPx(), center = point)
                drawCircle(
                    color = ChartDot,
                    radius = 4.dp.toPx(),
                    center = point,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // X-axis labels
        if (dataPoints.size <= 12) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dataPoints.forEach { dp ->
                    Text(
                        text = dp.label,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val step = (dataPoints.size / 6).coerceAtLeast(1)
                val indices = (dataPoints.indices step step).toList().let {
                    if (it.last() != dataPoints.lastIndex) it + dataPoints.lastIndex else it
                }
                indices.forEach { i ->
                    Text(
                        text = dataPoints[i].label,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
