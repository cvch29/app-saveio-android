package com.savefinancial.saveio.ui.screens

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.components.AnimatedAmount
import com.savefinancial.saveio.ui.components.GlassCircle
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.fmtDayMonthYear
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.parseDate
import com.savefinancial.saveio.ui.components.signedSoles
import com.savefinancial.saveio.ui.theme.C
import com.savefinancial.saveio.ui.components.walletTone
import com.savefinancial.saveio.ui.components.WalletTone
import com.savefinancial.saveio.ui.components.WalletIcon
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.absoluteValue

/** Carteras ilustradas en un carrusel con inclinación 3D; abajo su balance e información. */
@Composable
fun CarterasScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val carteras = app.carteras
    val inicial = carteras.indexOfFirst { it.id == app.activeCartera?.id }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = inicial) { carteras.size + 1 }
    val actual: Cartera? = carteras.getOrNull(pager.currentPage)
    var net by remember { mutableStateOf(0.0) }
    var miembros by remember { mutableStateOf(1L) }

    // La tarjeta visible pasa a ser la cartera activa
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { p -> carteras.getOrNull(p)?.let { app.activeCartera = it } } }
    LaunchedEffect(actual?.id) {
        val c = actual ?: return@LaunchedEffect
        runCatching {
            val mes = YearMonth.now()
            fun delMes(iso: String?) = parseDate(iso)?.let { YearMonth.from(it) } == mes
            net = Repo.ingresos(c.id).filter { delMes(it.createdAt) }.sumOf { it.monto } - Repo.gastos(c.id).filter { delMes(it.createdAt) }.sumOf { it.monto }
            miembros = supabase.from("cartera_miembros").select(Columns.list("id")) { count(Count.EXACT); filter { eq("cartera_id", c.id) } }.countOrNull()?.coerceAtLeast(1) ?: 1 // el dueño siempre cuenta
        }
    }

    Column(Modifier.fillMaxSize().background(C.bg).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        // Fondo superior con onda azul del logo
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.matchParentSizeSafe().background(Brush.verticalGradient(listOf(C.primary.copy(alpha = 0.18f), C.bg))))
            Column {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassCircle("arrow-back", "Atrás", dark = false) { app.back() }
                    Text("Mis carteras", color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 14.dp))
                    Box(Modifier.size(44.dp).clip(CircleShape).clickable { app.navigate(Route.Home) }.semantics { contentDescription = "Inicio" }, contentAlignment = Alignment.Center) {
                        Ico("home-outline", 23.dp, C.text)
                    }
                }

                // Carrusel
                HorizontalPager(
                    pager, contentPadding = PaddingValues(horizontal = 36.dp), pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp).height(196.dp),
                ) { page ->
                    val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction)
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            rotationY = offset * 8f
                            val s = 1f - 0.08f * offset.absoluteValue.coerceAtMost(1f)
                            scaleX = s; scaleY = s
                            cameraDistance = 14 * density
                            alpha = 1f - 0.35f * offset.absoluteValue.coerceAtMost(1f)
                        },
                    ) {
                        val c = carteras.getOrNull(page)
                        if (c != null) CarteraCard(c, walletTone(page)) else AddWalletCard { app.navigate(Route.Home) ; app.requestNewWallet = true }
                    }
                }
                // Indicador
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center) {
                    repeat(carteras.size + 1) { i ->
                        val on = pager.currentPage == i
                        Box(Modifier.padding(horizontal = 3.dp).size(if (on) 18.dp else 6.dp, 6.dp).clip(CircleShape).background(if (on) C.text else C.border))
                    }
                }
            }
        }

        if (actual != null) {
            AnimatedAmount(net, ::signedSoles, C.text, 36.sp, FontWeight.Bold, Modifier.align(Alignment.CenterHorizontally).padding(top = 18.dp))
            Text("Balance del mes", color = C.textSub, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))

            Text("Información de la cartera", color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp).padding(top = 24.dp, bottom = 10.dp))
            Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.surface)) {
                InfoRow("Nombre", actual.nombre)
                InfoRow("Tu rol", if (actual.isOwner) "Propietario" else "Miembro")
                InfoRow("Miembros", "$miembros")
                InfoRow("Creada", fmtDayMonthYear(actual.createdAt))
                InfoRow("ID", actual.id.take(8) + " ···· " + actual.id.takeLast(4), copy = {
                    scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("ID", actual.id))) }
                    alerts.show("ID copiado")
                }, last = true)
            }
            Row(Modifier.padding(horizontal = 20.dp).padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill("people-outline", "Compartir", Modifier.weight(1f)) { app.navigate(Route.Miembros) }
                if (actual.isOwner) ActionPill("pencil-outline", "Renombrar", Modifier.weight(1f)) { app.navigate(Route.Home); app.requestRename = true }
                if (actual.isOwner) ActionPill("trash-outline", "Eliminar", Modifier.weight(1f), danger = true) { app.navigate(Route.Home); app.requestDelete = true }
            }
        }
    }
}

/** Box auxiliar que ocupa el alto del contenido hermano (evita depender de matchParentSize fuera de BoxScope). */
@Composable
private fun Modifier.matchParentSizeSafe(): Modifier = this.fillMaxWidth().height(260.dp)

@Composable
private fun CarteraCard(c: Cartera, tone: WalletTone) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxSize().clip(shape)
            .background(Brush.verticalGradient(0f to tone.bg, 0.6f to C.surface))
            .semantics { contentDescription = "Cartera ${c.nombre}" }.padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WalletIcon(tone, 30.dp)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(CircleShape).background(C.surface).border(1.dp, C.border, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(if (c.isOwner) "person-outline" else "people-outline", 13.dp, C.textSub)
                Text(if (c.isOwner) "Propia" else "Compartida", color = C.textMid, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 5.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        Text(c.nombre, color = C.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(if (c.isOwner) "Cartera personal" else "Cartera compartida", color = C.textSub, fontSize = 13.sp)
    }
}

@Composable
private fun AddWalletCard(onClick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(C.surface)
            .border(1.dp, C.border, RoundedCornerShape(24.dp)).clickable(onClick = onClick).semantics { contentDescription = "Agregar cartera" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Ico("add", 30.dp, C.primary)
        Text("Agregar cartera", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
        Text("Personal o compartida", color = C.textSub, fontSize = 13.sp)
    }
}

@Composable
private fun InfoRow(label: String, value: String, copy: (() -> Unit)? = null, last: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.textSub, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (copy != null) Box(Modifier.padding(start = 8.dp).size(28.dp).clip(CircleShape).clickable(onClick = copy).semantics { contentDescription = "Copiar ID" }, contentAlignment = Alignment.Center) {
            Ico("copy-outline", 16.dp, C.textSub)
        }
    }
    if (!last) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = C.divider)
}

@Composable
private fun ActionPill(icon: String, label: String, modifier: Modifier, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier.height(48.dp).clip(CircleShape).background(if (danger) C.redBg else C.surface).border(1.dp, if (danger) Color(0xFFFECDCA) else C.border, CircleShape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Ico(icon, 16.dp, if (danger) C.red else C.text)
        Spacer(Modifier.width(6.dp))
        Text(label, color = if (danger) C.red else C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
