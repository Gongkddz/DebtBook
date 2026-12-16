package io.github.gongkddz.debtbook.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gongkddz.debtbook.core.Money
import kotlinx.coroutines.delay
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- 格式化 ----------

fun money(v: BigDecimal): String = String.format(Locale.CHINA, "%,.2f", v.setScale(2, java.math.RoundingMode.HALF_UP))
fun moneyPrecise(v: BigDecimal, dp: Int = 6): String =
    String.format(Locale.CHINA, "%,.${dp}f", v.setScale(dp, java.math.RoundingMode.HALF_UP))
fun moneySigned(v: BigDecimal): String = (if (v.signum() < 0) "-" else "+") + "¥" + money(v.abs())

fun dateStr(sec: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(sec * 1000))
fun dateShort(sec: Long): String = SimpleDateFormat("MM-dd", Locale.CHINA).format(Date(sec * 1000))
fun monthStr(sec: Long): String = SimpleDateFormat("yyyy年M月", Locale.CHINA).format(Date(sec * 1000))
fun rateStr(r: BigDecimal): String {
    val p = r.multiply(BigDecimal(100)).stripTrailingZeros().toPlainString()
    return "$p%/月"
}
fun todayStartSec(): Long {
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis / 1000
}

@Composable
fun rememberNowSec(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis() / 1000
        }
    }
    return now
}

// ---------- 通用块 ----------

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f))
        trailing?.invoke()
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
    ) { Box(Modifier.padding(18.dp)) { content() } }
}

@Composable
fun Metric(label: String, value: String, tone: Color = MaterialTheme.colorScheme.onSurface, sub: String? = null) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = tone, fontFamily = FontFamily.Monospace)
        if (sub != null) {
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
        }
    }
}

@Composable
fun BigNumber(text: String, unit: String = "¥", size: Int = 40, color: Color = MaterialTheme.colorScheme.onBackground) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(unit, fontSize = (size * 0.45f).sp, color = color.copy(alpha = 0.6f), modifier = Modifier.padding(bottom = 6.dp, end = 2.dp))
        Text(text, fontSize = size.sp, fontWeight = FontWeight.Bold, color = color, fontFamily = FontFamily.Monospace)
    }
}

// ---------- 自绘图表 ----------

@Composable
fun SparkLine(values: List<BigDecimal>, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    if (values.size < 2) return
    val maxV = values.maxOf { it }.toFloat().coerceAtLeast(1f)
    val minV = values.minOf { it }.toFloat()
    val span = (maxV - minV).coerceAtLeast(1f)
    Canvas(modifier.fillMaxWidth().height(96.dp)) {
        val w = size.width
        val h = size.height
        val stepX = w / (values.size - 1).toFloat()
        val pts = values.mapIndexed { i, v ->
            Offset(i * stepX, h - ((v.toFloat() - minV) / span) * (h * 0.82f) - h * 0.09f)
        }
        val fill = Path().apply {
            moveTo(pts.first().x, h)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(pts.last().x, h)
            close()
        }
        drawPath(fill, color.copy(alpha = 0.14f))
        val line = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(line, color, style = Stroke(width = 2.5f.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(color, radius = 3.5f.dp.toPx(), center = pts.last())
    }
}

@Composable
fun BarChart(values: List<BigDecimal>, labels: List<String>, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.secondary) {
    if (values.isEmpty()) return
    val maxV = values.maxOf { it }.toFloat().coerceAtLeast(1f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val n = values.size
            val gap = size.width * 0.02f
            val bw = (size.width - gap * (n + 1)) / n
            values.forEachIndexed { i, v ->
                val bh = (v.toFloat() / maxV) * (size.height * 0.88f)
                val x = gap + i * (bw + gap)
                drawRoundRect(
                    color = color.copy(alpha = 0.85f),
                    topLeft = Offset(x, size.height - bh),
                    size = Size(bw, bh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw / 3f),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) }
        }
    }
}

@Composable
fun Donut(
    parts: List<Pair<String, BigDecimal>>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val total = parts.fold(BigDecimal.ZERO) { a, b -> a + b.second }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(120.dp)) {
            val stroke = 18.dp.toPx()
            var start = -90f
            if (total.signum() <= 0) {
                drawArc(Color.Gray.copy(alpha = 0.2f), 0f, 360f, false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), style = Stroke(stroke, cap = StrokeCap.Round))
            } else {
                parts.forEachIndexed { i, (_, v) ->
                    val sweep = (v.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        colors[i % colors.size], start, (sweep - 2f).coerceAtLeast(1f), false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    start += sweep
                }
            }
        }
        Spacer(Modifier.size(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            parts.forEachIndexed { i, (name, v) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(colors[i % colors.size], RoundedCornerShape(2.dp)))
                    Spacer(Modifier.size(6.dp))
                    Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Spacer(Modifier.size(6.dp))
                    Text("¥" + money(v), style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

val ChartColors = listOf(
    Color(0xFFC08457), Color(0xFF6B8FD6), Color(0xFF7FB58C), Color(0xFFB57FD0), Color(0xFFD0A37F),
)

fun BigDecimal.f(): Float = toFloat()
val Money2 = Money
