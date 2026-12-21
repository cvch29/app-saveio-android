package com.savefinancial.saveio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.ui.theme.C
import kotlin.math.max
import kotlin.math.min

/** Monto que "cuenta" hasta su valor al aparecer o cambiar. */
@Composable
fun AnimatedAmount(value: Double, format: (Double) -> String, color: Color, size: TextUnit, weight: FontWeight = FontWeight.SemiBold, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(value.toFloat(), tween(900, easing = FastOutSlowInEasing), label = "amount")
    Text(format(anim.toDouble()), color = color, fontSize = size, fontWeight = weight, letterSpacing = (-0.5).sp, modifier = modifier)
}

/** Escala sutil al presionar (respuesta táctil en tarjetas). */
fun Modifier.pressScale(source: MutableInteractionSource): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "press")
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Bloque de carga con brillo animado. */
@Composable
fun Shimmer(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "x")
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).background(
            Brush.linearGradient(
                listOf(C.surface2, Color(0xFFE9ECF1), C.surface2),
                start = Offset(x * 600f, 0f), end = Offset(x * 600f + 400f, 0f),
            ),
        ),
    )
}

/** Mini gráfico de área: evolución del saldo. */
@Composable
fun Sparkline(points: List<Double>, color: Color, modifier: Modifier = Modifier) {
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) { progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val lo = min(points.min(), 0.0); val hi = max(points.max(), 0.0)
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val n = points.size
        val visible = max(2, (n * progress.value).toInt().coerceAtMost(n))
        fun pt(i: Int) = Offset(size.width * i / (n - 1), (size.height * (1 - (points[i] - lo) / range)).toFloat())
        val line = Path().apply { moveTo(pt(0).x, pt(0).y); for (i in 1 until visible) lineTo(pt(i).x, pt(i).y) }
        val area = Path().apply { addPath(line); lineTo(pt(visible - 1).x, size.height); lineTo(0f, size.height); close() }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0f))))
        drawPath(line, color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(color, 3.5.dp.toPx(), pt(visible - 1))
    }
}

data class DonutSlice(val label: String, val value: Double, val color: Color)

/** Dona animada con total al centro. */
@Composable
fun DonutChart(slices: List<DonutSlice>, centerTop: String, centerBottom: String, size: Dp = 148.dp, thickness: Dp = 18.dp) {
    val sweep = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) { sweep.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
    val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = thickness.toPx()
            val arc = Size(this.size.width - stroke, this.size.height - stroke)
            val tl = Offset(stroke / 2, stroke / 2)
            drawArc(C.surface2, 0f, 360f, false, tl, arc, style = Stroke(stroke))
            var start = -90f
            val gap = if (slices.size > 1) 2f else 0f
            slices.forEach { s ->
                val ang = (s.value / total * 360f).toFloat() * sweep.value
                if (ang > gap) drawArc(s.color, start + gap / 2, ang - gap, false, tl, arc, style = Stroke(stroke, cap = StrokeCap.Butt))
                start += ang
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerTop, color = C.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(centerBottom, color = C.textSub, fontSize = 11.sp)
        }
    }
}

data class BarPair(val label: String, val a: Double, val b: Double)

/** Barras agrupadas (ingresos/gastos) con líneas guía y animación de crecimiento. */
@Composable
fun GroupedBars(data: List<BarPair>, colorA: Color, colorB: Color, height: Dp = 150.dp, highlightLast: Boolean = false) {
    val grow = remember(data) { Animatable(0f) }
    LaunchedEffect(data) { grow.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val maxV = max(data.maxOfOrNull { max(it.a, it.b) } ?: 0.0, 1.0)
    Column {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val lines = 3
            for (i in 0..lines) {
                val y = size.height * i / lines
                drawLine(C.divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            val slot = size.width / data.size
            val barW = min(slot * 0.28f, 14.dp.toPx())
            data.forEachIndexed { i, d ->
                val cx = slot * i + slot / 2
                val dim = highlightLast && i != data.lastIndex
                listOf(d.a to colorA, d.b to colorB).forEachIndexed { j, (v, c) ->
                    val h = (v / maxV * size.height * grow.value).toFloat()
                    if (h <= 0f) return@forEachIndexed
                    val x = if (j == 0) cx - barW - 1.5.dp.toPx() else cx + 1.5.dp.toPx()
                    drawRoundRect(
                        if (dim) c.copy(alpha = 0.45f) else c,
                        Offset(x, size.height - h), Size(barW, h), CornerRadius(4.dp.toPx()),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            data.forEach { Text(it.label, color = C.textSub, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
    }
}

/** Barra de progreso redondeada y animada. */
@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp, track: Color = C.surface2) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing), label = "progress")
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        if (f > 0f) drawRoundRect(color, size = Size(size.width * f, size.height), cornerRadius = r)
    }
}

@Composable
fun LegendDot(color: Color, label: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
    Text(label, color = C.textSub, fontSize = 12.sp)
}
