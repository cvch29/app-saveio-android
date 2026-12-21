package com.savefinancial.saveio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/** Ítem de la barra. [action] = true para el botón central de acción (nuevo gasto). */
data class LiquidTab(val key: Any, val title: String, val icon: String, val iconSelected: String, val action: Boolean = false)

/**
 * Barra inferior flotante tipo "liquid glass":
 * - superficie translúcida con reflejo y borde de luz,
 * - burbuja que sigue al dedo y se estira al moverse,
 * - los íconos cercanos al dedo crecen (efecto lupa); al soltar se abre ese ítem,
 * - al tocar, el ítem rebota.
 */
@Composable
fun LiquidTabBar(tabs: List<LiquidTab>, selectedKey: Any?, onSelect: (Any) -> Unit, modifier: Modifier = Modifier) {
    // (la barra no aplica márgenes propios: el contenedor decide su ubicación)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var fingerX by remember { mutableStateOf<Float?>(null) }
    var lastHover by remember { mutableStateOf(-1) }
    val bounces = remember(tabs.size) { List(tabs.size) { Animatable(1f) } }
    val selectedIndex = tabs.indexOfFirst { it.key == selectedKey }

    Box(modifier) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(68.dp)
                .shadow(24.dp, RoundedCornerShape(34.dp), ambientColor = Color(0xFF101828).copy(alpha = 0.18f), spotColor = Color(0xFF101828).copy(alpha = 0.22f))
                .clip(RoundedCornerShape(34.dp))
                // Vidrio: base translúcida + reflejo superior + borde de luz
                .background(Color.White.copy(alpha = 0.78f))
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.05f), C.primary.copy(alpha = 0.04f))))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.2f), C.border)), RoundedCornerShape(34.dp)),
        ) {
            val wPx = with(density) { maxWidth.toPx() }
            val slot = wPx / tabs.size
            fun indexAt(x: Float) = (x / slot).toInt().coerceIn(0, tabs.lastIndex)

            // Burbuja: sigue al dedo o al ítem seleccionado
            val targetX = fingerX ?: if (selectedIndex >= 0) slot * selectedIndex + slot / 2 else -slot
            val bubbleX by animateFloatAsState(
                targetX,
                spring(dampingRatio = if (fingerX != null) 0.85f else 0.62f, stiffness = if (fingerX != null) Spring.StiffnessHigh else 380f),
                label = "bubbleX",
            )
            // Efecto líquido: se estira según la distancia que le falta recorrer
            val stretch = 1f + (abs(targetX - bubbleX) / slot).coerceAtMost(0.6f) * 0.55f
            val pressed by animateFloatAsState(if (fingerX != null) 1.08f else 1f, spring(dampingRatio = 0.55f), label = "press")
            val bubbleW = (slot - with(density) { 10.dp.toPx() }) * stretch * pressed
            val bubbleH = with(density) { 54.dp.toPx() } * (2f - stretch).coerceIn(0.85f, 1f) * pressed

            if (selectedIndex >= 0 || fingerX != null) {
                Box(
                    Modifier
                        .offset { androidx.compose.ui.unit.IntOffset((bubbleX - bubbleW / 2).toInt(), ((with(density) { 68.dp.toPx() } - bubbleH) / 2).toInt()) }
                        .size(with(density) { bubbleW.toDp() }, with(density) { bubbleH.toDp() })
                        .clip(RoundedCornerShape(27.dp))
                        .background(Brush.verticalGradient(listOf(C.primary.copy(alpha = 0.16f), C.primary.copy(alpha = 0.10f))))
                        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), C.primary.copy(alpha = 0.15f))), RoundedCornerShape(27.dp)),
                )
            }

            Row(
                Modifier.fillMaxSize().pointerInput(tabs) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fingerX = down.position.x
                        var moved = false
                        lastHover = indexAt(down.position.x)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull() ?: break
                            if (!ch.pressed) break
                            if (abs(ch.positionChange().x) > 0.5f) moved = true
                            fingerX = ch.position.x.coerceIn(0f, wPx)
                            val h = indexAt(fingerX!!)
                            if (h != lastHover) { lastHover = h; haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
                            ch.consume()
                        }
                        val idx = indexAt(fingerX ?: down.position.x)
                        fingerX = null
                        scope.launch {
                            bounces[idx].snapTo(0.82f)
                            bounces[idx].animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
                        }
                        haptics.performHapticFeedback(if (moved) HapticFeedbackType.GestureEnd else HapticFeedbackType.ContextClick)
                        onSelect(tabs[idx].key)
                    }
                },
            ) {
                tabs.forEachIndexed { i, t ->
                    val center = slot * i + slot / 2
                    // Lupa: crece según la cercanía del dedo
                    val near = fingerX?.let { max(0f, 1f - abs(center - it) / (slot * 1.15f)) } ?: 0f
                    val magnify by animateFloatAsState(1f + 0.32f * near, spring(dampingRatio = 0.6f, stiffness = 600f), label = "mag$i")
                    val focused = t.key == selectedKey
                    val color = if (focused || near > 0.6f) C.primary else C.textSub
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .graphicsLayer { scaleX = magnify * bounces[i].value; scaleY = magnify * bounces[i].value; translationY = -6.dp.toPx() * near }
                            .semantics {
                                contentDescription = t.title; role = Role.Tab; selected = focused
                                onClick { onSelect(t.key); true }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        if (t.action) {
                            Box(
                                Modifier.size(44.dp).shadow(8.dp, CircleShape, ambientColor = C.primary, spotColor = C.primary).clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF2E5BFF), C.primary, Color(0xFF12307F)))),
                                contentAlignment = Alignment.Center,
                            ) { Ico(t.icon, 24.dp, Color.White) }
                        } else {
                            Ico(if (focused) t.iconSelected else t.icon, 22.dp, color)
                            Spacer(Modifier.height(3.dp))
                            Text(t.title, color = color, fontSize = 10.5.sp, fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}


/** Botón circular de vidrio separado de la barra (acción principal). */
@Composable
fun LiquidActionButton(icon: String, desc: String, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "act")
    Box(
        Modifier.size(68.dp).graphicsLayer { scaleX = s; scaleY = s }
            .shadow(24.dp, CircleShape, ambientColor = C.primary.copy(alpha = 0.35f), spotColor = C.primary.copy(alpha = 0.45f))
            .clip(CircleShape).background(Color.White.copy(alpha = 0.78f))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White, C.border)), CircleShape)
            .androidx_clickable(src) { haptics.performHapticFeedback(HapticFeedbackType.ContextClick); onClick() }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(50.dp).clip(CircleShape).background(Brush.linearGradient(listOf(C.sky, C.primary, C.primaryDk))), contentAlignment = Alignment.Center) {
            Ico(icon, 26.dp, Color.White)
        }
    }
}

private fun Modifier.androidx_clickable(src: androidx.compose.foundation.interaction.MutableInteractionSource, onClick: () -> Unit) =
    this.then(Modifier.clickable(interactionSource = src, indication = null, onClick = onClick))
