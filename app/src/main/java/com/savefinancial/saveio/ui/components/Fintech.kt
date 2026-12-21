package com.savefinancial.saveio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Fondo oscuro con brillos azules del logo (encabezados estilo fintech). */
@Composable
fun InkBackground(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "ink")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(10000, easing = LinearEasing), RepeatMode.Reverse), label = "p")
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(C.ink, C.ink2)))
        val g1 = Offset(size.width * (0.75f - 0.25f * p), size.height * 0.15f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF2F86F2).copy(alpha = 0.45f), Color.Transparent), g1, size.width * 0.7f), size.width * 0.7f, g1)
        val g2 = Offset(size.width * (0.1f + 0.2f * p), size.height * 0.9f)
        drawCircle(Brush.radialGradient(listOf(C.sky.copy(alpha = 0.18f), Color.Transparent), g2, size.width * 0.5f), size.width * 0.5f, g2)
    }
}

/** Botón de ícono sobre la cabecera: solo el ícono, sin círculo ni vidrio (zona táctil de [size]). */
@Composable
fun GlassCircle(icon: String, desc: String, size: Dp = 44.dp, dark: Boolean = true, badge: Int = 0, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Ico(icon, 22.dp, if (dark) Color.White else C.text)
        if (badge > 0) Box(
            Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(8.dp).clip(CircleShape).background(Color(0xFFFF5A5F)),
        )
    }
}

/** Acción rápida: ícono de línea y etiqueta, sin recuadro. */
@Composable
fun GlassTile(icon: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Column(
        modifier.pressScale(src).clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Ico(icon, 24.dp, Color.White)
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
    }
}

data class Segment(val label: String, val value: Double, val color: Color)

/** Barra horizontal segmentada (distribución del gasto) con leyenda en dos columnas. */
@Composable
fun SegmentedBar(segments: List<Segment>, modifier: Modifier = Modifier) {
    val total = segments.sumOf { it.value }.takeIf { it > 0 } ?: return
    val grow = remember(segments) { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(segments) { grow.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            segments.forEach { s ->
                Box(Modifier.weight((s.value / total).toFloat().coerceAtLeast(0.01f)).height(10.dp).clip(RoundedCornerShape(5.dp))
                    .background(s.color.copy(alpha = 0.25f + 0.75f * grow.value)))
            }
        }
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            segments.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth()) {
                    pair.forEach { s ->
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(s.color))
                            Text(s.label, color = C.textSub, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                            Text(" S/ ${money(s.value)}", color = C.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Control segmentado oscuro con píldora blanca para la opción activa. */
@Composable
fun DarkSegmented(options: List<Pair<String, String>>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape).padding(4.dp),
    ) {
        val w = maxWidth / options.size
        val x by androidx.compose.animation.core.animateDpAsState(w * selected, spring(dampingRatio = 0.75f, stiffness = 500f), label = "seg")
        Box(Modifier.offset(x = x).width(w).height(38.dp).clip(CircleShape).background(Color.White))
        Row(Modifier.fillMaxWidth().height(38.dp)) {
            options.forEachIndexed { i, (icon, label) ->
                Row(
                    Modifier.weight(1f).height(38.dp).clip(CircleShape).clickable { onSelect(i) }.semantics { contentDescription = label },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    val c = if (i == selected) C.ink else Color.White.copy(alpha = 0.7f)
                    // Sin ícono ("") solo se muestra el texto (p. ej. las vistas de Informe)
                    if (icon.isNotEmpty()) Ico(icon, 16.dp, c)
                    Text(label, color = c, fontSize = if (options.size > 3) 13.sp else 14.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, modifier = Modifier.padding(start = if (icon.isNotEmpty()) 6.dp else 0.dp))
                }
            }
        }
    }
}

/**
 * Deslizar para confirmar: el usuario arrastra el círculo hasta el final para guardar.
 * Accesible: TalkBack / pruebas pueden activarlo con la acción de clic.
 */
@Composable
fun SlideToConfirm(label: String, enabled: Boolean, loading: Boolean, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val knob = 52.dp
    BoxWithConstraints(
        modifier.fillMaxWidth().height(60.dp).clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 0.10f else 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .semantics { contentDescription = label; if (enabled) onClick { onConfirm(); true } },
    ) {
        val maxX = with(density) { (maxWidth - knob - 8.dp).toPx() }
        val x = remember { Animatable(0f) }
        val progress = if (maxX > 0) x.value / maxX else 0f
        Text(
            if (loading) "Guardando…" else label, color = Color.White.copy(alpha = (0.55f * (1 - progress)).coerceAtLeast(0f) + if (loading) 0.4f else 0f),
            fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.Center),
        )
        // Estela que acompaña al círculo
        Box(Modifier.padding(4.dp).width(with(density) { (x.value).toDp() } + knob).height(knob).clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(C.primary.copy(alpha = 0.0f), C.primary.copy(alpha = 0.45f)))))
        Box(
            Modifier.padding(4.dp).offset { IntOffset(x.value.roundToInt(), 0) }.size(knob).clip(CircleShape)
                .background(if (enabled) Brush.linearGradient(listOf(C.sky, C.primary)) else Brush.linearGradient(listOf(Color(0xFF3A4152), Color(0xFF2A303D))))
                .pointerInput(enabled, maxX) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (x.value > maxX * 0.85f) {
                                    x.animateTo(maxX, tween(120)); haptics.performHapticFeedback(HapticFeedbackType.Confirm); onConfirm()
                                    x.animateTo(0f, spring(dampingRatio = 0.7f))
                                } else x.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 400f))
                            }
                        },
                    ) { change, drag -> change.consume(); scope.launch { x.snapTo((x.value + drag).coerceIn(0f, maxX)) } }
                },
            contentAlignment = Alignment.Center,
        ) { Ico(if (progress > 0.85f) "checkmark" else "arrow-forward", 22.dp, Color.White) }
    }
}

/** Teclado numérico propio (montos). Teclas con testTag "key_X". */
@Composable
fun AmountKeypad(onKey: (String) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "0", "⌫")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        keys.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { k ->
                    Box(
                        Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(14.dp))
                            .clickable { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onKey(k) }
                            .semantics { contentDescription = if (k == "⌫") "Borrar" else "key_$k" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (k == "⌫") Ico("backspace-outline", 24.dp, Color.White)
                        else Text(k, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}

/** Aplica una tecla al texto del monto (máx. 2 decimales y 8 enteros). */
fun applyKey(current: String, key: String): String = when (key) {
    "⌫" -> current.dropLast(1)
    "." -> if (current.contains('.')) current else (if (current.isEmpty()) "0." else "$current.")
    else -> {
        val parts = current.split('.')
        when {
            parts.size == 2 && parts[1].length >= 2 -> current
            parts.size == 1 && parts[0].length >= 8 -> current
            current == "0" -> key
            else -> current + key
        }
    }
}

/** Formatea el monto en curso con separador de miles: "5954" → "5,954". */
fun formatTyping(s: String): String {
    if (s.isEmpty()) return "0"
    val parts = s.split('.')
    val ent = parts[0].ifEmpty { "0" }.reversed().chunked(3).joinToString(",").reversed()
    return if (parts.size == 2) "$ent.${parts[1]}" else ent
}
