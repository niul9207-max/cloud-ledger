package com.example.yunzhangben.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.yunzhangben.ui.theme.ChartGray
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.min

data class DonutSlice(val value: Long, val color: Color)

@Composable
fun MiniLineChart(values: List<Float>, modifier: Modifier = Modifier, color: Color = Primary) {
    Canvas(modifier = modifier.fillMaxWidth().height(72.dp)) {
        val w = size.width
        val h = size.height
        if (values.isEmpty()) {
            drawLine(color = ChartGray, start = Offset(0f, h - 6f), end = Offset(w, h - 6f),
                strokeWidth = 3f, cap = StrokeCap.Round)
            return@Canvas
        }
        val maxV = values.maxOrNull() ?: 0f
        val minV = values.minOrNull() ?: 0f
        val span = max(1f, maxV - minV)
        val step = if (values.size <= 1) 0f else w / (values.size - 1)
        val points = values.mapIndexed { i, v ->
            val x = if (values.size == 1) w / 2 else i * step
            val y = h - 8f - ((v - minV) / span) * (h - 20f)
            Offset(x, y)
        }
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(path, color = color, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
        points.forEach { drawCircle(color = Color.White, radius = 5.2f, center = it) }
        points.forEach { drawCircle(color = color, radius = 3.2f, center = it) }
    }
}

@Composable
fun LineChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    color: Color = Primary
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            val w = size.width
            val h = size.height - 18f
            // 网格
            repeat(3) { i ->
                val y = h * i / 2f
                drawLine(ChartGray.copy(alpha = 0.5f), Offset(0f, y), Offset(w, y), 1.5f)
            }
            if (values.isEmpty()) {
                drawLine(ChartGray, Offset(0f, h), Offset(w, h), 4f, cap = StrokeCap.Round)
                return@Canvas
            }
            val maxV = values.maxOrNull() ?: 0f
            val minV = values.minOrNull() ?: 0f
            val span = max(1f, maxV - minV)
            val step = if (values.size <= 1) 0f else w / (values.size - 1)
            val points = values.mapIndexed { i, v ->
                Offset(if (values.size == 1) w / 2 else i * step,
                    h - ((v - minV) / span) * (h - 24f) - 8f)
            }
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            val fill = Path().apply {
                addPath(path)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.20f), Color.Transparent)))
            drawPath(path, color = color, style = Stroke(3.5f, cap = StrokeCap.Round))
            points.forEach { drawCircle(color, 3.5f, it) }
            // 极值标注：点 + 数值文字
            val maxIndex = values.indexOf(maxV)
            val minIndex = values.indexOf(minV)
            drawCircle(Color(0xFFF59E0B), 5.5f, points[maxIndex])
            drawCircle(Color(0xFF9CA3AF), 5.5f, points[minIndex])
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 10.sp.toPx()
            }
            paint.color = android.graphics.Color.parseColor("#6B7280")
            val maxLabel = "¥" + String.format(java.util.Locale.CHINA, "%,.0f", maxV / 100f)
            val minLabel = "¥" + String.format(java.util.Locale.CHINA, "%,.0f", minV / 100f)
            val maxX = (points[maxIndex].x - 18f).coerceIn(0f, w - 60f)
            val maxY = (points[maxIndex].y - 10f).coerceAtLeast(12f)
            drawContext.canvas.nativeCanvas.drawText(maxLabel, maxX, maxY, paint)
            val minX = (points[minIndex].x - 18f).coerceIn(0f, w - 60f)
            val minY = (points[minIndex].y + 20f).coerceAtMost(h + 12f)
            drawContext.canvas.nativeCanvas.drawText(minLabel, minX, minY, paint)
        }
        if (labels.isNotEmpty()) {
            Text(
                labels.joinToString("  "),
                fontSize = 9.sp,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    centerTitle: String,
    centerAmount: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 24.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            if (slices.isEmpty()) {
                drawArc(
                    color = ChartGray.copy(alpha = 0.55f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                return@Canvas
            }
            if (slices.size == 1) {
                drawCircle(
                    color = slices.first().color,
                    radius = (size.minDimension - stroke) / 2f,
                    style = Stroke(stroke)
                )
                return@Canvas
            }
            val total = slices.sumOf { it.value }.toFloat().coerceAtLeast(1f)
            var start = -90f
            slices.forEach { slice ->
                val sweep = slice.value / total * 360f
                if (sweep > 0f) {
                    drawArc(
                        color = slice.color,
                        startAngle = start,
                        sweepAngle = min(sweep, 359.9f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTitle, fontSize = 11.sp, color = TextSecondary)
            Text(centerAmount, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
    }
}

@Composable
fun DonutLegend(name: String, color: Color, percent: String) {
    Column {
        Text(name, fontSize = 12.sp, color = TextSecondary)
        Text(percent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
    }
}
