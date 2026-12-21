package com.savefinancial.saveio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserEmail
import com.savefinancial.saveio.data.currentUserId
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.AppSheet
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.RealtimeEffect
import com.savefinancial.saveio.ui.components.RtTable
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.SheetTitle
import com.savefinancial.saveio.ui.components.card
import com.savefinancial.saveio.ui.components.fmtDayMonth
import com.savefinancial.saveio.ui.components.gastoStyle
import com.savefinancial.saveio.ui.components.ingresoCat
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.parseDate
import com.savefinancial.saveio.ui.components.signedSoles
import com.savefinancial.saveio.ui.components.softShadow
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.theme.C
import androidx.compose.ui.graphics.graphicsLayer
import com.savefinancial.saveio.ui.components.walletTone
import com.savefinancial.saveio.ui.components.WalletIcon
import kotlinx.coroutines.async
import java.time.YearMonth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.savefinancial.saveio.domain.Analytics
import com.savefinancial.saveio.domain.BudgetLevel
import com.savefinancial.saveio.domain.BudgetStore
import com.savefinancial.saveio.domain.CategoryBudgetStore
import com.savefinancial.saveio.domain.Mov
import com.savefinancial.saveio.ui.components.AnimatedAmount
import com.savefinancial.saveio.ui.components.GlassCircle
import com.savefinancial.saveio.ui.components.GlassTile
import com.savefinancial.saveio.ui.components.InkBackground
import com.savefinancial.saveio.ui.components.Segment
import com.savefinancial.saveio.ui.components.SegmentedBar
import androidx.compose.foundation.layout.offset
import com.savefinancial.saveio.ui.components.BarPair
import com.savefinancial.saveio.ui.components.DonutChart
import com.savefinancial.saveio.ui.components.DonutSlice
import com.savefinancial.saveio.ui.components.GroupedBars
import com.savefinancial.saveio.ui.components.LegendDot
import com.savefinancial.saveio.ui.components.MESES_FULL
import com.savefinancial.saveio.ui.components.ProgressBar
import com.savefinancial.saveio.ui.components.Shimmer
import com.savefinancial.saveio.ui.components.Sparkline
import com.savefinancial.saveio.ui.components.catStyle
import com.savefinancial.saveio.ui.components.gastoFilters
import com.savefinancial.saveio.ui.components.detectGastoCat
import com.savefinancial.saveio.ui.components.localDate
import com.savefinancial.saveio.ui.components.money0
import com.savefinancial.saveio.ui.components.pct1
import com.savefinancial.saveio.ui.components.pressScale
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Movimiento unificado (gasto o ingreso) para listas mixtas. */
data class Movimiento(val id: String, val descripcion: String, val monto: Double, val createdAt: String?, val esIngreso: Boolean, val categoria: String? = null)

@Composable
fun MovimientoRow(m: Movimiento, showBorder: Boolean, box: Int = 40, iconSize: Int = 17, padding: Int = 14) {
    val (icon, color, bg) = if (m.esIngreso) ingresoCat(m.categoria).let { Triple(it.icon, it.color, it.bg) }
    else gastoStyle(m.descripcion).let { Triple(it.icon, it.color, it.bg) }
    Column {
        Row(Modifier.fillMaxWidth().padding(padding.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBox(icon, color, bg, box.dp, 12.dp, iconSize.dp)
            Column(Modifier.weight(1f)) {
                Text(m.descripcion, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(fmtDayMonth(m.createdAt), color = C.textMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Text(
                "${if (m.esIngreso) "+" else "-"}S/ ${money(m.monto)}",
                color = if (m.esIngreso) C.green else C.red, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            )
        }
        if (showBorder) HorizontalDivider(color = C.border)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val cartera = app.activeCartera

    var showNew by remember { mutableStateOf(false) }
    var showSelect by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteText by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var totalGastos by remember { mutableStateOf(0.0) }
    var totalIngresos by remember { mutableStateOf(0.0) }
    var recent by remember { mutableStateOf<List<Movimiento>>(emptyList()) }
    var movs by remember { mutableStateOf<List<Mov>>(emptyList()) }
    var netPorCartera by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var loaded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var budget by remember(cartera?.id) { mutableStateOf(cartera?.id?.let { BudgetStore.get(context, it) } ?: 0.0) }
    var showBudget by remember { mutableStateOf(false) }
    var catLimits by remember(cartera?.id) { mutableStateOf(cartera?.id?.let { CategoryBudgetStore.all(context, it) } ?: emptyMap()) }
    var showCatBudget by remember { mutableStateOf(false) }
    val catInputs = remember { androidx.compose.runtime.mutableStateMapOf<String, String>() }
    var budgetText by remember { mutableStateOf("") }
    var hideBalance by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }

    val email = currentUserEmail()
    val firstName = email.substringBefore("@").ifBlank { "Usuario" }
    val initial = firstName.first().uppercase()

    suspend fun load() {
        val id = cartera?.id
        if (id == null) { totalGastos = 0.0; totalIngresos = 0.0; recent = emptyList(); movs = emptyList(); loaded = true; return }
        runCatching {
            val g = scope.async { Repo.gastos(id) }
            val i = scope.async { Repo.ingresos(id) }
            val gastos = g.await(); val ingresos = i.await()
            // "Balance neto del mes": solo movimientos del mes en curso (antes sumaba todo el historial)
            val mes = YearMonth.now()
            fun delMes(iso: String?) = parseDate(iso)?.let { YearMonth.from(it) } == mes
            totalGastos = gastos.filter { delMes(it.createdAt) }.sumOf { it.monto }
            totalIngresos = ingresos.filter { delMes(it.createdAt) }.sumOf { it.monto }
            val todos = (gastos.map { Movimiento(it.id, it.descripcion, it.monto, it.createdAt, false) } +
                ingresos.map { Movimiento(it.id, it.descripcion, it.monto, it.createdAt, true, it.categoria) })
                .sortedByDescending { parseDate(it.createdAt)?.toInstant() }
            recent = todos.take(12)
            movs = todos.toMovs()
            // Balance del mes de cada cartera (pestañas superiores)
            val ids = app.carteras.map { it.id }
            if (ids.isNotEmpty()) runCatching {
                val mesActual = YearMonth.now()
                fun delMes(iso: String?) = parseDate(iso)?.let { YearMonth.from(it) } == mesActual
                val gs = Repo.gastosMontos(ids).filter { delMes(it.createdAt) }.groupBy { it.carteraId }.mapValues { e -> e.value.sumOf { it.monto } }
                val ins = Repo.ingresosDe(ids).filter { delMes(it.createdAt) }.groupBy { it.carteraId }.mapValues { e -> e.value.sumOf { it.monto } }
                netPorCartera = ids.associateWith { (ins[it] ?: 0.0) - (gs[it] ?: 0.0) }
            }
        }
        loaded = true
    }

    LaunchedEffect(cartera?.id, app.refreshTrigger) { load() }
    RealtimeEffect(cartera?.id, "home-rt-${cartera?.id}", listOf(
        RtTable("gastos", "cartera_id", cartera?.id), RtTable("ingresos", "cartera_id", cartera?.id),
    )) { scope.launch { load() } }

    fun createCartera() {
        val name = newName.trim()
        if (name.isEmpty()) { alerts.show("Escribe un nombre"); return }
        creating = true
        app.createCartera(name) { error ->
            creating = false
            if (error != null) alerts.show("Error", friendlyError(error))
            else { showNew = false; newName = "" }
        }
    }

    fun doRename() {
        val name = renameText.trim()
        val c = cartera ?: return
        if (name.isEmpty()) { alerts.show("Escribe un nombre"); return }
        scope.launch {
            try {
                Repo.renameCartera(c.id, name)
                showRename = false
                app.fetchCarteras()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e; alerts.show("Error", friendlyError(e)) }
        }
    }

    fun doDelete() {
        if (deleteText.trim().lowercase() != "eliminar") { alerts.show("Escribe 'eliminar' para confirmar"); return }
        val id = cartera?.id ?: return
        scope.launch {
            runCatching { Repo.deleteById("carteras", id) }
                .onFailure { if (it !is kotlinx.coroutines.CancellationException) alerts.show("Error", friendlyError(it)) }
            app.activeCartera = null
            showDeleteConfirm = false; deleteText = ""
            app.triggerRefresh()
        }
    }

    val net = totalIngresos - totalGastos
    // Hojas pedidas desde la pantalla Carteras
    LaunchedEffect(app.requestNewWallet, app.requestRename, app.requestDelete) {
        if (app.requestNewWallet) { app.requestNewWallet = false; showNew = true }
        if (app.requestRename) { app.requestRename = false; cartera?.let { renameText = it.nombre; showRename = true } }
        if (app.requestDelete) { app.requestDelete = false; if (cartera != null) showDelete = true }
    }
    val today = LocalDate.now()
    val mesNombre = MESES_FULL[today.monthValue - 1]
    val insights = remember(movs) { Analytics.insights(movs, today) }
    val cats = remember(movs) { Analytics.byCategory(Analytics.inMonth(movs, YearMonth.from(today))) }
    val spark = remember(movs) { Analytics.cumulativeNet(movs, YearMonth.from(today), today) }
    val week = remember(movs) { Analytics.lastDays(movs, 7, today) }
    val budgetStatus = Analytics.budget(totalGastos, budget)
    val catStatus = remember(movs, catLimits) { Analytics.categoryBudgets(Analytics.inMonth(movs, YearMonth.from(today)), catLimits) }
    fun openCatBudget() {
        catInputs.clear()
        gastoFilters().forEach { n -> catLimits[n.lowercase()]?.let { catInputs[n] = money(it) } }
        showCatBudget = true
    }

    fun saveBudget(value: Double) {
        val id = cartera?.id ?: return
        BudgetStore.set(context, id, value); budget = value; showBudget = false
    }

    val semana = remember(movs) {
        val desde = today.minusDays(6)
        movs.filter { !it.ingreso && !it.fecha.isBefore(desde) && !it.fecha.isAfter(today) }
    }
    val gastoSemana = semana.sumOf { it.monto }
    val segmentosSemana = remember(semana) {
        Analytics.byCategory(semana).let { cs ->
            val top = cs.take(4).map { Segment(it.categoria, it.total, catStyle(it.categoria).color) }
            val resto = cs.drop(4).sumOf { it.total }
            if (resto > 0) top + Segment("Otros", resto, C.textMuted) else top
        }
    }
    val changeNet = remember(movs) { Analytics.netChangeVsPrev(movs, YearMonth.from(today)) }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { scope.launch { refreshing = true; app.fetchCarteras(); load(); refreshing = false } },
        modifier = Modifier.fillMaxSize().background(C.bg),
    ) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ════════ ZONA OSCURA ════════
        Box(Modifier.fillMaxWidth()) {
            InkBackground(Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp, bottom = 44.dp)) {
                // Buscador + notificaciones + perfil
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.weight(1f).height(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape).clickable { app.navigate(Route.Gastos) }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico("search-outline", 18.dp, Color.White.copy(alpha = 0.6f))
                        Text("Buscar movimientos", color = Color.White.copy(alpha = 0.55f), fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
                    }
                    GlassCircle("notifications-outline", if (app.pendingInvites > 0) "${app.pendingInvites} invitaciones pendientes" else "Notificaciones", badge = app.pendingInvites) { app.navigate(Route.Miembros) }
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(C.sky, C.primary)))
                            .clickable { app.navigate(Route.Perfil) }.semantics { contentDescription = "Perfil" },
                        contentAlignment = Alignment.Center,
                    ) { Text(initial, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
                }

                // Carteras como pestañas (con su balance del mes)
                if (app.carteras.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        app.carteras.forEachIndexed { i, c ->
                            val active = c.id == cartera?.id
                            Column(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { app.activeCartera = c }
                                .semantics { contentDescription = "Cartera ${c.nombre}" }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    WalletIcon(walletTone(i), 18.dp, color = if (active) C.sky else Color.White.copy(alpha = 0.45f))
                                    Column(Modifier.padding(start = 8.dp)) {
                                        Text(c.nombre, color = Color.White.copy(alpha = if (active) 1f else 0.55f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text(if (hideBalance) "S/ ••" else "S/ ${money(netPorCartera[c.id] ?: 0.0)}", color = Color.White.copy(alpha = if (active) 0.95f else 0.5f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Box(Modifier.padding(top = 8.dp).height(2.dp).width(if (active) 64.dp else 0.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Color.White.copy(alpha = 0.10f)))
                }

                if (cartera == null && app.carterasLoaded) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Crea tu primera cartera", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                        Text("Organiza tus gastos por cartera o compártela con alguien.", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
                        PrimaryButton("Crear cartera", { showNew = true }, icon = "add")
                    }
                } else {
                    // Saldo grande
                    Row(Modifier.padding(horizontal = 20.dp).padding(top = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (hideBalance || !loaded) Text("S/ ••••••", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.SemiBold)
                        else AnimatedAmount(net, ::signedSoles, Color.White, 40.sp)
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.size(32.dp).clip(CircleShape).clickable { hideBalance = !hideBalance }
                            .semantics { contentDescription = if (hideBalance) "Mostrar saldo" else "Ocultar saldo" }, contentAlignment = Alignment.Center) {
                            Ico(if (hideBalance) "eye-off-outline" else "eye-outline", 18.dp, Color.White.copy(alpha = 0.6f))
                        }
                    }
                    Row(Modifier.padding(horizontal = 20.dp).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Balance de $mesNombre", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
                        changeNet?.let { ch ->
                            Text("  ${if (ch >= 0) "▲" else "▼"} ${pct1(kotlin.math.abs(ch))} %", color = if (ch >= 0) Color(0xFF6CE9A6) else Color(0xFFFDA29B), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Nueva cartera (las carteras ya están en las pestañas de arriba)
                    Row(
                        Modifier.padding(horizontal = 20.dp).padding(top = 14.dp).clip(RoundedCornerShape(8.dp))
                            .clickable { showNew = true }.semantics { contentDescription = "Nueva cartera" }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico("add", 16.dp, C.sky)
                        Text("Nueva cartera", color = C.sky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
                    }

                    // Acciones en vidrio
                    Row(Modifier.padding(horizontal = 20.dp).padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassTile("remove", "Gasto", Modifier.weight(1f)) { app.navigate(Route.NuevoGasto) }
                        GlassTile("add", "Ingreso", Modifier.weight(1f)) { app.navigate(Route.NuevoIngreso) }
                        GlassTile("people-outline", "Invitar", Modifier.weight(1f)) { app.navigate(Route.Miembros) }
                        GlassTile("ellipsis-horizontal", "Más", Modifier.weight(1f)) { app.navigate(Route.Carteras) }
                    }
                }
            }
        }

        // ════════ HOJA CLARA ════════
        Column(
            Modifier.fillMaxWidth().offset(y = (-28).dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(C.bg)
                .padding(horizontal = 20.dp).padding(top = 22.dp, bottom = 24.dp),
        ) {
            if (!loaded || !app.carterasLoaded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Shimmer(Modifier.fillMaxWidth().height(160.dp)); Shimmer(Modifier.fillMaxWidth().height(220.dp)) }
            } else if (cartera != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Movimientos", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("Ver todo", color = C.textSub, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.tap { app.navigate(Route.Gastos) })
                }

                // Gastado esta semana
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.surface).padding(18.dp)) {
                    Text("Gastado esta semana", color = C.textSub, fontSize = 13.sp)
                    AnimatedAmount(gastoSemana, { "S/ ${money(it)}" }, C.text, 30.sp, FontWeight.Bold)
                    if (segmentosSemana.isEmpty()) Text("Sin gastos en los últimos 7 días", color = C.textMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                    else SegmentedBar(segmentosSemana, Modifier.padding(top = 14.dp))
                }

                // Presupuesto
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.surface)
                    .clickable { budgetText = if (budget > 0) money(budget) else ""; showBudget = true }.padding(18.dp)) {
                    if (budgetStatus == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Ico("pie-chart-outline", 24.dp, C.primary)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text("Define un presupuesto mensual", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("Te avisaremos al llegar al 80 %", color = C.textSub, fontSize = 13.sp)
                            }
                            Ico("chevron-forward", 16.dp, C.textMuted)
                        }
                    } else {
                        val col = when (budgetStatus.level) { BudgetLevel.OK -> C.primary; BudgetLevel.WARNING -> C.yellow; BudgetLevel.EXCEEDED -> C.red }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Presupuesto de $mesNombre", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("${Math.round(budgetStatus.fraction * 100)} %", color = col, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("S/ ${money(budgetStatus.spent)} de S/ ${money(budgetStatus.budget)}", color = C.textSub, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
                        ProgressBar(budgetStatus.fraction.toFloat(), col)
                        Text(
                            when (budgetStatus.level) {
                                BudgetLevel.EXCEEDED -> "Excediste el presupuesto por S/ ${money(-budgetStatus.remaining)}"
                                BudgetLevel.WARNING -> "Cuidado: te quedan S/ ${money(budgetStatus.remaining)}"
                                BudgetLevel.OK -> "Te quedan S/ ${money(budgetStatus.remaining)} este mes"
                            },
                            color = if (budgetStatus.level == BudgetLevel.OK) C.textSub else col, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }

                // Límites por categoría
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.surface)
                    .clickable { openCatBudget() }.semantics { contentDescription = "Límites por categoría" }.padding(18.dp)) {
                    if (catStatus.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Ico("pricetags-outline", 24.dp, C.cian)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text("Límites por categoría", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("Ej: Comida S/ 600, Ocio S/ 200", color = C.textSub, fontSize = 13.sp)
                            }
                            Ico("chevron-forward", 16.dp, C.textMuted)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Límites por categoría", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("Editar", color = C.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        catStatus.forEach { (key, st) ->
                            val nombre = gastoFilters().firstOrNull { it.lowercase() == key } ?: key.replaceFirstChar { it.uppercase() }
                            val style = catStyle(nombre)
                            val col = when (st.level) { BudgetLevel.OK -> style.color; BudgetLevel.WARNING -> C.yellow; BudgetLevel.EXCEEDED -> C.red }
                            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconBox(style.icon, style.color, style.bg, box = 34.dp, radius = 17.dp, iconSize = 16.dp)
                                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                    Row {
                                        Text(nombre, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                        Text("S/ ${money0(st.spent)} / ${money0(st.budget)}", color = if (st.level == BudgetLevel.OK) C.textSub else col, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                    ProgressBar(st.fraction.toFloat(), col, Modifier.padding(top = 6.dp), height = 6.dp)
                                }
                            }
                        }
                    }
                }

                // Movimientos agrupados por día
                ActividadPorDia(recent, Modifier.padding(top = 18.dp))
            }
        }
    }
    }

    // ── MODAL: Presupuesto ──
    if (showBudget) AppSheet(onDismiss = { showBudget = false }) {
        SheetTitle("Presupuesto mensual", "Límite de gastos de \"${cartera?.nombre}\" para cada mes. Se guarda en este dispositivo.")
        AppField(budgetText, { budgetText = it }, "Ej: 1500.00", leadingIcon = "cash-outline", keyboardType = KeyboardType.Decimal, autoFocus = true, tag = "presupuestoInput")
        Spacer(Modifier.height(14.dp))
        PrimaryButton("Guardar presupuesto", {
            val v = budgetText.replace(',', '.').toDoubleOrNull()
            if (v == null || v <= 0) alerts.show("Monto inválido", "Ingresa un monto mayor a 0") else saveBudget(v)
        })
        if (budget > 0) { Spacer(Modifier.height(8.dp)); GhostButton("Quitar presupuesto", { saveBudget(0.0) }, color = C.red) }
        else { Spacer(Modifier.height(8.dp)); GhostButton("Cancelar", { showBudget = false }) }
    }

    // ── MODAL: Límites por categoría ──
    if (showCatBudget) AppSheet(onDismiss = { showCatBudget = false }) {
        SheetTitle("Límites por categoría", "Gasto máximo al mes en \"${cartera?.nombre}\". Deja vacío para no limitar. Se guarda en este dispositivo.")
        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gastoFilters().forEach { n ->
                val st = catStyle(n)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBox(st.icon, st.color, st.bg, box = 38.dp, radius = 19.dp, iconSize = 17.dp)
                    Text(n, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 10.dp))
                    AppField(catInputs[n].orEmpty(), { catInputs[n] = it }, "S/ —", Modifier.width(120.dp), keyboardType = KeyboardType.Decimal, tag = "limite_$n")
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton("Guardar límites", {
            val id = cartera?.id ?: return@PrimaryButton
            gastoFilters().forEach { n -> CategoryBudgetStore.set(context, id, n, catInputs[n]?.replace(',', '.')?.toDoubleOrNull() ?: 0.0) }
            catLimits = CategoryBudgetStore.all(context, id); showCatBudget = false
        })
        Spacer(Modifier.height(8.dp)); GhostButton("Cancelar", { showCatBudget = false })
    }

    // ── MODAL: Renombrar ──
    if (showRename) AppSheet(onDismiss = { showRename = false }) {
        SheetTitle("Renombrar cartera")
        AppField(renameText, { renameText = it }, "Nombre de la cartera", radius = 13.dp, fontSize = 15.sp, autoFocus = true, onDone = ::doRename)
        Spacer(Modifier.height(14.dp))
        PrimaryButton("Guardar", ::doRename, radius = 14.dp)
        Spacer(Modifier.height(8.dp))
        GhostButton("Cancelar", { showRename = false })
    }

    // ── MODAL: Nueva cartera ──
    if (showNew) AppSheet(onDismiss = { showNew = false; newName = "" }) {
        SheetTitle("Nueva cartera", "Dale un nombre para identificarla")
        AppField(newName, { newName = it }, "Ej: Gastos del mes...", radius = 13.dp, fontSize = 15.sp, autoFocus = true, onDone = ::createCartera, tag = "nombreCartera")
        Spacer(Modifier.height(14.dp))
        PrimaryButton(if (creating) "Creando..." else "Crear cartera", ::createCartera, enabled = !creating, radius = 14.dp)
        Spacer(Modifier.height(8.dp))
        GhostButton("Cancelar", { showNew = false; newName = "" })
    }

    // ── MODAL: Seleccionar cartera ──
    if (showSelect) AppSheet(onDismiss = { showSelect = false }) {
        SheetTitle("Mis carteras")
        if (app.carteras.isEmpty()) {
            Text("Aún no tienes carteras", color = C.textMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
        } else {
            LazyColumn(Modifier.heightIn(max = 250.dp).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(app.carteras, key = { it.id }) { item ->
                    val active = cartera?.id == item.id
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(if (active) C.primaryLt else C.bg)
                            .then(if (active) Modifier.border(1.dp, C.primary, RoundedCornerShape(13.dp)) else Modifier)
                            .clickable { app.activeCartera = item; showSelect = false }.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconBox("wallet-outline", if (active) C.primary else C.textMuted, if (active) C.primaryLt else C.bg, 36.dp, 10.dp, 16.dp)
                        Column(Modifier.weight(1f)) {
                            Text(item.nombre, color = if (active) C.primary else C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (item.isOwner) "Propietario" else "Miembro", color = C.textMuted, fontSize = 11.sp)
                        }
                        if (active) Ico("checkmark-circle", 18.dp, C.primary)
                    }
                }
            }
        }
        PrimaryButton("+ Nueva cartera", { showSelect = false; showNew = true }, color = C.surface, textColor = C.primary, border = C.border, radius = 14.dp)
        Spacer(Modifier.height(8.dp))
        GhostButton("Cerrar", { showSelect = false })
    }

    // ── MODAL: Eliminar (paso 1) ──
    if (showDelete) AppSheet(onDismiss = { showDelete = false }) {
        Box(Modifier.fillMaxWidth().padding(bottom = 14.dp), contentAlignment = Alignment.Center) { IconBox("trash-outline", C.red, C.redBg, 60.dp, 18.dp, 28.dp) }
        SheetTitle("¿Eliminar \"${cartera?.nombre}\"?", "Esta acción eliminará todos los gastos. No se puede deshacer.")
        PrimaryButton("Continuar", { showDelete = false; showDeleteConfirm = true }, color = C.redBg, textColor = C.red, radius = 14.dp)
        Spacer(Modifier.height(8.dp))
        GhostButton("Cancelar", { showDelete = false })
    }

    // ── MODAL: Eliminar (paso 2 – doble confirmación) ──
    if (showDeleteConfirm) AppSheet(onDismiss = { showDeleteConfirm = false; deleteText = "" }) {
        val ok = deleteText.lowercase() == "eliminar"
        Text("Confirma la eliminación", color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
        Text(
            buildAnnotatedString {
                append("Escribe "); withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.red)) { append("eliminar") }; append(" para confirmar")
            },
            color = C.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        )
        AppField(deleteText, { deleteText = it }, "eliminar", borderColor = if (ok) C.green else C.border, radius = 13.dp, fontSize = 15.sp, autoFocus = true, capitalize = false, tag = "confirmarEliminar")
        Spacer(Modifier.height(14.dp))
        PrimaryButton("Eliminar definitivamente", ::doDelete, color = if (ok) C.red else C.border, textColor = if (ok) Color.White else C.textMuted, radius = 14.dp)
        Spacer(Modifier.height(8.dp))
        GhostButton("Cancelar", { showDeleteConfirm = false; deleteText = "" })
    }
}

private data class QuickAction(val icon: String, val color: Color, val bg: Color, val label: String, val route: Route)

/** Lista de movimientos agrupada por día ("Hoy", "Ayer", fecha) con el total del día. */
@Composable
fun ActividadPorDia(items: List<Movimiento>, modifier: Modifier = Modifier, onItemClick: ((Movimiento) -> Unit)? = null) {
    val hoy = LocalDate.now()
    val grupos = items.groupBy { localDate(it.createdAt) }.toList().sortedByDescending { it.first }
    Column(modifier) {
        grupos.forEach { (dia, lista) ->
            val neto = lista.sumOf { if (it.esIngreso) it.monto else -it.monto }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (dia) { hoy -> "Hoy"; hoy.minusDays(1) -> "Ayer"; null -> "Sin fecha"; else -> dia.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMM", com.savefinancial.saveio.ui.components.LocaleES)).replaceFirstChar { it.uppercase() } },
                    color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                )
                Text("${if (neto >= 0) "+" else "-"}S/ ${money(kotlin.math.abs(neto))}", color = C.textSub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Column(Modifier.fillMaxWidth()) {
                lista.forEachIndexed { i, m ->
                    val (icon, color, bg) = if (m.esIngreso) ingresoCat(m.categoria).let { Triple(it.icon, it.color, it.bg) } else gastoStyle(m.descripcion).let { Triple(it.icon, it.color, it.bg) }
                    Row(
                        Modifier.fillMaxWidth().then(if (onItemClick != null) Modifier.clickable { onItemClick(m) } else Modifier).padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(28.dp), contentAlignment = Alignment.CenterStart) { Ico(icon, 22.dp, color) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(m.descripcion, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                (if (m.esIngreso) "Ingreso" else "Gasto") + " · " + (parseDate(m.createdAt)?.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", com.savefinancial.saveio.ui.components.LocaleES)) ?: ""),
                                color = C.textSub, fontSize = 12.sp,
                            )
                        }
                        Text("${if (m.esIngreso) "+" else "-"}S/ ${money(m.monto)}", color = if (m.esIngreso) C.green else C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (i < lista.lastIndex) HorizontalDivider(Modifier.padding(start = 40.dp), color = C.border)
                }
            }
        }
    }
}

@Composable
private fun InsightCard(icon: String, color: Color, title: String, value: String, sub: String) {
    Column(Modifier.width(170.dp).card().padding(14.dp)) {
        Ico(icon, 22.dp, color)
        Text(title, color = C.textSub, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        Text(value, color = C.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, color = C.textSub, fontSize = 12.sp, maxLines = 2, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

private fun saludo(): String = when (java.time.LocalTime.now().hour) {
    in 5..11 -> "Buenos días"
    in 12..18 -> "Buenas tardes"
    else -> "Buenas noches"
}

private fun fechaLarga(): String =
    LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", com.savefinancial.saveio.ui.components.LocaleES))
        .replaceFirstChar { it.uppercase() }

private val DIAS_CORTOS = listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")

/** Convierte movimientos de pantalla al modelo de Analytics. */
fun List<Movimiento>.toMovs(): List<Mov> = mapNotNull { m ->
    val f = localDate(m.createdAt) ?: return@mapNotNull null
    Mov(m.monto, f, m.esIngreso, if (m.esIngreso) ingresoCat(m.categoria).nombre else detectGastoCat(m.descripcion))
}

@Composable
fun Pill(icon: String?, text: String, color: Color, bg: Color, iconSize: Int = 11) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Ico(icon, iconSize.dp, color)
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
