package com.savefinancial.saveio.ui.components

import android.os.Build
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.designsystem.R
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** "saveio" con "io" en el azul del logo. */
@Composable
fun Wordmark(size: TextUnit = 22.sp, modifier: Modifier = Modifier) = Text(
    buildAnnotatedString {
        withStyle(SpanStyle(color = C.navy)) { append("save") }
        withStyle(SpanStyle(color = C.primary)) { append("io") }
    },
    fontSize = size, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp, modifier = modifier,
)

@Composable
fun LogoMark(size: Dp, modifier: Modifier = Modifier, tint: Color? = null) = Image(
    painterResource(R.drawable.logo_mark), contentDescription = null,
    colorFilter = tint?.let { ColorFilter.tint(it) }, modifier = modifier.size(size * 0.84f, size),
)

// ── Splash: el logo aparece con un rebote suave y luego la marca ───────────
@Composable
fun AuthSplash(onDone: () -> Unit) {
    val logo = remember { Animatable(0f) }
    val halo = remember { Animatable(0f) }
    val brand = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        launch { halo.animateTo(1f, tween(900, delayMillis = 250)) }
        logo.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
        brand.animateTo(1f, tween(400))
        delay(700)
        fade.animateTo(0f, tween(300))
        onDone()
    }
    Box(
        Modifier.fillMaxSize().testTag("splash").graphicsLayer { alpha = fade.value }.background(C.surface)
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.offset(y = (-24).dp)) {
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                // halo que se expande una vez detrás del logo
                Canvas(Modifier.fillMaxSize()) {
                    val h = halo.value
                    drawCircle(C.primaryLt, radius = size.minDimension / 2 * (0.55f + 0.45f * h), alpha = 1f - 0.55f * h)
                    if (h in 0.01f..0.99f) drawCircle(C.primary.copy(alpha = 0.18f * (1 - h)), radius = size.minDimension / 2 * h, style = Stroke(2.dp.toPx()))
                }
                LogoMark(84.dp, Modifier.graphicsLayer {
                    val s = 0.4f + 0.6f * logo.value; scaleX = s; scaleY = s; alpha = logo.value.coerceIn(0f, 1f)
                })
            }
            Column(
                Modifier.padding(top = 12.dp).graphicsLayer { alpha = brand.value; translationY = (1 - brand.value) * 30f },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Wordmark(40.sp)
                Text(
                    "Registra, comparte y controla tus finanzas\nen pocos toques.", color = C.textSub, fontSize = 14.sp,
                    textAlign = TextAlign.Center, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

// ── Ilustración de la cabecera de autenticación ─────────────────────────────
@Composable
fun AuthHero(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "hero")
    val f by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart), label = "f")
    val a = (f * 2 * PI).toFloat()
    Box(modifier.fillMaxWidth().height(300.dp).background(Brush.verticalGradient(listOf(Color(0xFFDCEBFD), Color(0xFFF2F8FF))))) {
        // halos
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(C.sky.copy(alpha = 0.55f), Color.Transparent), center = Offset(size.width * 0.78f, size.height * 0.42f), radius = size.width * 0.5f),
                radius = size.width * 0.5f, center = Offset(size.width * 0.78f, size.height * 0.42f))
            drawCircle(Color.White.copy(alpha = 0.6f), size.width * 0.34f, Offset(size.width * 0.74f, size.height * 0.48f), style = Stroke(1.5.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.35f), size.width * 0.46f, Offset(size.width * 0.74f, size.height * 0.48f), style = Stroke(1.dp.toPx()))
        }
        // cartera trasera (compartida)
        HeroWallet(
            walletTone(2), "Hogar", owner = false,
            Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 10.dp).offset(y = (sin(a) * 4).dp).rotate(-6f),
        )
        // cartera frontal (propia)
        HeroWallet(
            walletTone(0), "Personal", owner = true,
            Modifier.align(Alignment.TopStart).padding(top = 132.dp, start = 24.dp).offset(y = (sin(a + 1.4f) * 6).dp).rotate(4f),
        )
        // burbuja: último gasto registrado
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 48.dp).offset(y = (sin(a + 2.6f) * 4).dp)
                .shadow(14.dp, RoundedCornerShape(16.dp), ambientColor = C.primary, spotColor = C.primary.copy(alpha = 0.3f))
                .clip(RoundedCornerShape(16.dp)).background(Color.White).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Ico("checkmark-circle-outline", 20.dp, C.primary)
            Column(Modifier.padding(start = 8.dp)) {
                Text("Gasto registrado", color = C.textMuted, fontSize = 10.sp)
                Text("S/ 45.90 · Comida", color = C.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Cartera de muestra con el mismo formato que en la pantalla Carteras. */
@Composable
private fun HeroWallet(tone: WalletTone, name: String, owner: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.size(188.dp, 112.dp).shadow(18.dp, shape, ambientColor = C.navy.copy(alpha = 0.18f), spotColor = C.navy.copy(alpha = 0.18f))
            .clip(shape).background(Brush.verticalGradient(0f to tone.bg, 0.6f to C.surface)).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WalletIcon(tone, 22.dp)
            Spacer(Modifier.weight(1f))
            Ico(if (owner) "person-outline" else "people-outline", 11.dp, C.textSub)
            Text(if (owner) "Propia" else "Compartida", color = C.textMid, fontSize = 10.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(name, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(if (owner) "Cartera personal" else "Cartera compartida", color = C.textSub, fontSize = 11.sp)
    }
}

// ── Estructura: cabecera ilustrada + hoja blanca ────────────────────────────
@Composable
fun AuthScaffold(
    title: String,
    loading: Boolean = false,
    loadingText: String = "Iniciando sesión…",
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(C.surface)) {
        val blur = if (loading && Build.VERSION.SDK_INT >= 31) Modifier.blur(14.dp) else Modifier
        Column(Modifier.fillMaxSize().then(blur).imePadding().verticalScroll(rememberScrollState())) {
            Box {
                AuthHero()
                Row(Modifier.statusBarsPadding().padding(start = 20.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        Box(
                            Modifier.padding(end = 10.dp).size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)).clickable(onClick = onBack)
                                .semantics { contentDescription = "Atrás" },
                            contentAlignment = Alignment.Center,
                        ) { Ico("arrow-back", 18.dp, C.text) }
                    }
                    LogoMark(26.dp)
                    Wordmark(20.sp, Modifier.padding(start = 6.dp))
                }
            }
            Column(
                Modifier.fillMaxWidth().offset(y = (-30).dp).clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(C.surface)
                    .navigationBarsPadding().padding(horizontal = 22.dp).padding(top = 26.dp, bottom = 8.dp),
            ) {
                Text(title, color = C.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, modifier = Modifier.padding(bottom = 18.dp).testTag("auth-title"))
                content()
            }
        }
        if (loading) SigningInOverlay(loadingText)
    }
}

// ── "Iniciando sesión…" ─────────────────────────────────────────────────────
@Composable
fun SigningInOverlay(text: String) {
    Box(
        Modifier.fillMaxSize().background(Color.White.copy(alpha = if (Build.VERSION.SDK_INT >= 31) 0.55f else 0.9f))
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LogoMark(44.dp)
            androidx.compose.material3.CircularProgressIndicator(
                Modifier.padding(top = 22.dp).size(24.dp), color = C.primary, strokeWidth = 2.5.dp, trackColor = C.primaryLt,
            )
            Text(text, color = C.textMid, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

/** Casilla redonda estilo marca. */
@Composable
fun BrandCheck(checked: Boolean, label: String, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggle).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(if (checked) C.primary else Color.Transparent)
                .border(1.5.dp, if (checked) C.primary else C.border, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) { if (checked) Ico("checkmark", 14.dp, Color.White) }
        Text(label, color = C.textSub, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Botón principal tipo píldora con degradado del logo. */
@Composable
fun BrandButton(text: String, onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(54.dp).shadow(if (enabled) 12.dp else 0.dp, CircleShape, spotColor = C.primary.copy(alpha = 0.5f))
            .clip(CircleShape).background(Brush.horizontalGradient(if (enabled) listOf(C.primary, Color(0xFF3B8EF5)) else listOf(C.textMuted, C.textMuted)))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun OrDivider(text: String, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
    Box(Modifier.weight(1f).height(1.dp).background(C.divider))
    Text(text, color = C.textMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp))
    Box(Modifier.weight(1f).height(1.dp).background(C.divider))
}
