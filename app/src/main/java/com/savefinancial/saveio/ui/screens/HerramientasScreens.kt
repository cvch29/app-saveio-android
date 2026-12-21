package com.savefinancial.saveio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.LiquidacionRow
import com.savefinancial.saveio.data.NuevaLiquidacion
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserId
import com.savefinancial.saveio.domain.Liquidacion
import com.savefinancial.saveio.domain.Pago
import com.savefinancial.saveio.domain.Recurrencia
import com.savefinancial.saveio.domain.Recurrente
import com.savefinancial.saveio.domain.RecurrentesStore
import com.savefinancial.saveio.domain.SaldoMiembro
import com.savefinancial.saveio.domain.Split
import com.savefinancial.saveio.domain.Transferencia
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.RecurrentesRunner
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.AppSheet
import com.savefinancial.saveio.ui.components.CATS_INGRESO
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.MESES
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.RealtimeEffect
import com.savefinancial.saveio.ui.components.RtTable
import com.savefinancial.saveio.ui.components.ScreenHeader
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.SheetTitle
import com.savefinancial.saveio.ui.components.Shimmer
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.card
import com.savefinancial.saveio.ui.components.catStyle
import com.savefinancial.saveio.ui.components.fmtDayMonth
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.components.gastoFilters
import com.savefinancial.saveio.ui.components.ingresoCat
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs

private fun fechaCorta(iso: String) = LocalDate.parse(iso).let { "${it.dayOfMonth} ${MESES[it.monthValue - 1]}" }

// ════════════════════════════════════════════════════════════════════════════
// Gastos recurrentes
// ════════════════════════════════════════════════════════════════════════════
@Composable
fun RecurrentesScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cartera = app.activeCartera
    var items by remember { mutableStateOf(RecurrentesStore.all(ctx)) }
    val propios = items.filter { it.carteraId == cartera?.id }.sortedBy { it.proxima }

    var showNew by remember { mutableStateOf(false) }
    var ingreso by remember { mutableStateOf(false) }
    var desc by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf(LocalDate.now().dayOfMonth.toString()) }
    var cat by remember { mutableStateOf<String?>(null) }

    fun guardar() {
        val c = cartera ?: return
        val m = monto.replace(',', '.').toDoubleOrNull()
        val d = dia.toIntOrNull()
        when {
            desc.isBlank() -> { alerts.show("Falta la descripción", "Por ejemplo: Alquiler, Netflix o Sueldo"); return }
            m == null || m <= 0 -> { alerts.show("Monto inválido", "Ingresa un monto mayor a 0"); return }
            d == null || d !in 1..31 -> { alerts.show("Día inválido", "Elige un día entre 1 y 31"); return }
        }
        val categoria = cat ?: if (ingreso) "otro" else "Otro"
        val r = Recurrente(UUID.randomUUID().toString(), c.id, desc.trim(), m!!, categoria, d!!, ingreso, Recurrencia.primera(d, LocalDate.now()).toString())
        RecurrentesStore.upsert(ctx, r)
        showNew = false; desc = ""; monto = ""; cat = null; dia = LocalDate.now().dayOfMonth.toString()
        scope.launch {
            // Si el primer cobro es hoy, se registra de inmediato
            val n = RecurrentesRunner.ejecutar(ctx, app.carteras.map { it.id }.toSet())
            items = RecurrentesStore.all(ctx)
            if (n > 0) app.triggerRefresh()
        }
        items = RecurrentesStore.all(ctx)
    }

    Column(Modifier.fillMaxSize().background(C.bg)) {
        ScreenHeader("Recurrentes", cartera?.nombre, onBack = { app.back() }) {
            SquareIconButton("add", Color.White, C.primary, { showNew = true }, radius = 12.dp)
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 110.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                com.savefinancial.saveio.ui.components.Ico("information-circle-outline", 18.dp, C.textSub)
                Text(
                    "Se registran solos cada mes, el día que elijas, al abrir la app. Se guardan en este dispositivo.",
                    color = C.textSub, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 10.dp),
                )
            }
            if (propios.isEmpty()) {
                EmptyState("repeat-outline", "Aún no tienes movimientos recurrentes.\nAgrega tu alquiler, suscripciones o sueldo.", Modifier.padding(top = 40.dp)) {
                    PrimaryButton("Agregar recurrente", { showNew = true }, icon = "add", radius = 14.dp)
                }
            } else {
                val totalMes = propios.sumOf { if (it.ingreso) it.monto else -it.monto }
                SectionLabel("Impacto mensual: ${if (totalMes < 0) "-" else "+"}S/ ${money(abs(totalMes))}", Modifier.padding(top = 20.dp, bottom = 8.dp))
                Column(Modifier.fillMaxWidth().card(18.dp)) {
                    propios.forEachIndexed { i, r ->
                        val (icon, color, bg) = if (r.ingreso) ingresoCat(r.categoria).let { Triple(it.icon, it.color, it.bg) }
                            else catStyle(r.categoria).let { Triple(it.icon, it.color, it.bg) }
                        Row(
                            Modifier.fillMaxWidth().tap {
                                alerts.confirm("Eliminar recurrente", "¿Dejar de registrar \"${r.descripcion}\" cada mes? Los movimientos ya registrados se mantienen.", "Eliminar") {
                                    RecurrentesStore.remove(ctx, r.id); items = RecurrentesStore.all(ctx)
                                }
                            }.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBox(icon, color, bg, box = 40.dp, radius = 20.dp)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(r.descripcion, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("Cada día ${r.dia} · próximo ${fechaCorta(r.proxima)}", color = C.textSub, fontSize = 12.sp)
                            }
                            Text(
                                "${if (r.ingreso) "+" else "-"}S/ ${money(r.monto)}",
                                color = if (r.ingreso) C.green else C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (i < propios.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(C.border))
                    }
                }
                Text("Toca uno para eliminarlo.", color = C.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                PrimaryButton("Agregar recurrente", { showNew = true }, icon = "add", radius = 14.dp)
            }
        }
    }

    if (showNew) AppSheet(onDismiss = { showNew = false }) {
        SheetTitle("Nuevo recurrente", "Se registrará en \"${cartera?.nombre}\" cada mes")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
            FilterChip("Gasto", !ingreso, { ingreso = false; cat = null })
            FilterChip("Ingreso", ingreso, { ingreso = true; cat = null }, activeColor = C.green, activeBg = C.greenBg)
        }
        AppField(desc, { desc = it }, if (ingreso) "Ej: Sueldo" else "Ej: Alquiler, Netflix", leadingIcon = "create-outline", tag = "recDesc")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppField(monto, { monto = it }, "Monto (S/)", Modifier.weight(1.4f), leadingIcon = "cash-outline", keyboardType = KeyboardType.Decimal, tag = "recMonto")
            AppField(dia, { v -> dia = v.filter { it.isDigit() }.take(2) }, "Día", Modifier.weight(1f), leadingIcon = "calendar-outline", keyboardType = KeyboardType.Number, tag = "recDia")
        }
        SectionLabel("Categoría", Modifier.padding(top = 14.dp, bottom = 8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ingreso) CATS_INGRESO.forEach { c -> FilterChip(c.nombre, cat == c.id, { cat = c.id }, activeColor = C.green, activeBg = C.greenBg, icon = c.icon) }
            else gastoFilters().forEach { n -> FilterChip(n, cat == n, { cat = n }, icon = catStyle(n).icon) }
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Guardar recurrente", ::guardar, radius = 14.dp)
        Spacer(Modifier.height(8.dp))
        GhostButton("Cancelar", { showNew = false })
    }
}

// ════════════════════════════════════════════════════════════════════════════
// Dividir gastos
// ════════════════════════════════════════════════════════════════════════════
@Composable
fun DividirScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val cartera = app.activeCartera
    val yo = currentUserId()

    var disponible by remember { mutableStateOf<Boolean?>(null) }
    var miembros by remember { mutableStateOf<List<String>>(emptyList()) }
    var emails by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var saldos by remember { mutableStateOf<List<SaldoMiembro>>(emptyList()) }
    var transf by remember { mutableStateOf<List<Transferencia>>(emptyList()) }
    var historial by remember { mutableStateOf<List<LiquidacionRow>>(emptyList()) }
    var sinPagador by remember { mutableStateOf(0) }
    var total by remember { mutableStateOf(0.0) }
    var saldando by remember { mutableStateOf<Transferencia?>(null) }

    suspend fun load() {
        val c = cartera ?: return
        if (!Repo.splitDisponible()) { disponible = false; return }
        runCatching {
            val m = scope.async { Repo.miembros(c) }
            val g = scope.async { Repo.gastos(c.id) }
            val l = scope.async { Repo.liquidaciones(c.id) }
            val ms = m.await(); val gs = g.await(); val ls = l.await()
            miembros = ms
            emails = Repo.emails(ms)
            sinPagador = gs.count { it.pagadoPor == null }
            val pagos = gs.mapNotNull { gg -> gg.pagadoPor?.let { Pago(it, gg.monto) } }
            total = pagos.filter { it.pagadoPor in ms }.sumOf { it.monto }
            saldos = Split.saldos(ms, pagos, ls.map { Liquidacion(it.de, it.para, it.monto) })
            transf = Split.transferencias(saldos)
            historial = ls
            disponible = true
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; alerts.show("Error", friendlyError(it)); disponible = true }
    }

    LaunchedEffect(cartera?.id, app.refreshTrigger) { load() }
    RealtimeEffect(cartera?.id, "dividir-${cartera?.id}", listOf(
        RtTable("gastos", "cartera_id", cartera?.id), RtTable("liquidaciones", "cartera_id", cartera?.id),
    )) { scope.launch { load() } }

    fun nombre(u: String) = if (u == yo) "Tú" else emails[u]?.substringBefore("@") ?: "Miembro"

    Column(Modifier.fillMaxSize().background(C.bg)) {
        ScreenHeader("Dividir gastos", cartera?.nombre, onBack = { app.back() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 110.dp)) {
            when {
                disponible == null -> { Shimmer(Modifier.fillMaxWidth().height(140.dp)); Spacer(Modifier.height(12.dp)); Shimmer(Modifier.fillMaxWidth().height(200.dp)) }
                disponible == false -> EmptyState(
                    "construct-outline",
                    "Para dividir gastos falta un paso en la base de datos.\nEjecuta DIVIDIR_GASTOS_MIGRATION.sql en Supabase → SQL Editor y vuelve a abrir esta pantalla.",
                    Modifier.padding(top = 40.dp),
                )
                miembros.size < 2 -> EmptyState("people-outline", "Esta cartera es solo tuya.\nInvita a alguien para dividir los gastos en partes iguales.", Modifier.padding(top = 40.dp)) {
                    PrimaryButton("Invitar a la cartera", { app.navigate(com.savefinancial.saveio.ui.Route.Miembros) }, icon = "person-add-outline", radius = 14.dp)
                }
                else -> {
                    // Resumen
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.navy).padding(18.dp)) {
                        Text("Gasto compartido", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                        Text("S/ ${money(total)}", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text("${miembros.size} personas · S/ ${money(total / miembros.size)} cada una", color = C.sky, fontSize = 13.sp)
                    }

                    // Quién debe a quién
                    SectionLabel("Para quedar a mano", Modifier.padding(top = 20.dp, bottom = 8.dp))
                    if (transf.isEmpty()) {
                        Row(Modifier.fillMaxWidth().card(18.dp).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconBox("checkmark-circle", C.green, C.greenBg, box = 40.dp, radius = 20.dp)
                            Text("Todos están a mano", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
                        }
                    } else Column(Modifier.fillMaxWidth().card(18.dp)) {
                        transf.forEachIndexed { i, t ->
                            val involucrado = yo == t.de || yo == t.para
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (t.de == yo) "Le debes a ${nombre(t.para)}" else if (t.para == yo) "${nombre(t.de)} te debe" else "${nombre(t.de)} le debe a ${nombre(t.para)}",
                                        color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                    )
                                    Text("S/ ${money(t.monto)}", color = if (t.de == yo) C.red else if (t.para == yo) C.green else C.textSub, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                                if (involucrado) Text(
                                    "Saldar", color = C.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clip(CircleShape).background(C.primaryLt).tap { saldando = t }.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                            if (i < transf.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(1.dp).background(C.border))
                        }
                    }

                    // Detalle por persona
                    SectionLabel("Por persona", Modifier.padding(top = 20.dp, bottom = 8.dp))
                    Column(Modifier.fillMaxWidth().card(18.dp)) {
                        saldos.sortedByDescending { it.saldo }.forEachIndexed { i, s ->
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(38.dp).clip(CircleShape).background(C.primaryLt), contentAlignment = Alignment.Center) {
                                    Text(nombre(s.userId).first().uppercase(), color = C.primary, fontWeight = FontWeight.SemiBold)
                                }
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(nombre(s.userId), color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Pagó S/ ${money(s.pagado)}", color = C.textSub, fontSize = 12.sp)
                                }
                                Text(
                                    when { s.saldo > 0.009 -> "+S/ ${money(s.saldo)}"; s.saldo < -0.009 -> "-S/ ${money(-s.saldo)}"; else -> "A mano" },
                                    color = when { s.saldo > 0.009 -> C.green; s.saldo < -0.009 -> C.red; else -> C.textSub }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (i < saldos.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 64.dp).height(1.dp).background(C.border))
                        }
                    }
                    Text(
                        "Cada gasto cuenta para quien lo registró. Se divide en partes iguales entre los miembros actuales." +
                            if (sinPagador > 0) " $sinPagador gasto(s) anteriores a esta función no se incluyen." else "",
                        color = C.textMuted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp),
                    )

                    if (historial.isNotEmpty()) {
                        SectionLabel("Pagos registrados", Modifier.padding(top = 20.dp, bottom = 8.dp))
                        Column(Modifier.fillMaxWidth().card(18.dp)) {
                            historial.take(10).forEachIndexed { i, l ->
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconBox("swap-horizontal", C.primary, C.primaryLt, box = 36.dp, radius = 18.dp)
                                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                        Text("${nombre(l.de)} → ${nombre(l.para)}", color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        Text(fmtDayMonth(l.createdAt), color = C.textSub, fontSize = 12.sp)
                                    }
                                    Text("S/ ${money(l.monto)}", color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (i < minOf(historial.size, 10) - 1) Box(Modifier.fillMaxWidth().padding(start = 62.dp).height(1.dp).background(C.border))
                            }
                        }
                    }
                }
            }
        }
    }

    saldando?.let { t ->
        AppSheet(onDismiss = { saldando = null }) {
            SheetTitle(
                "Registrar pago",
                if (t.de == yo) "Confirma que le pagaste S/ ${money(t.monto)} a ${nombre(t.para)}."
                else "Confirma que ${nombre(t.de)} te pagó S/ ${money(t.monto)}.",
            )
            PrimaryButton("Marcar como pagado", {
                val c = cartera ?: return@PrimaryButton
                scope.launch {
                    try {
                        Repo.insertLiquidacion(NuevaLiquidacion(c.id, t.de, t.para, t.monto))
                        saldando = null; load()
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e; alerts.show("Error", friendlyError(e))
                    }
                }
            }, radius = 14.dp, icon = "checkmark")
            Spacer(Modifier.height(8.dp))
            GhostButton("Cancelar", { saldando = null })
        }
    }
}
