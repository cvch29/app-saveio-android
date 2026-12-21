package com.savefinancial.saveio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.components.AppSheet
import com.savefinancial.saveio.ui.components.CatStyle
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.MESES
import com.savefinancial.saveio.ui.components.MESES_FULL
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.card
import com.savefinancial.saveio.ui.components.catStyle
import com.savefinancial.saveio.ui.components.detectGastoCat
import com.savefinancial.saveio.ui.components.fmtDayMonth
import com.savefinancial.saveio.ui.components.ingresoCat
import com.savefinancial.saveio.ui.components.localDate
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.money0
import com.savefinancial.saveio.ui.components.parseDate
import com.savefinancial.saveio.ui.components.pct1
import com.savefinancial.saveio.ui.components.signedSoles
import com.savefinancial.saveio.ui.components.softShadow
import com.savefinancial.saveio.ui.theme.C
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import com.savefinancial.saveio.ui.components.DarkSegmented
import com.savefinancial.saveio.ui.components.InkBackground
import kotlinx.coroutines.async
import androidx.compose.ui.graphics.Brush
import com.savefinancial.saveio.ui.components.AnimatedAmount
import com.savefinancial.saveio.ui.components.BarPair
import com.savefinancial.saveio.ui.components.DonutChart
import com.savefinancial.saveio.ui.components.DonutSlice
import com.savefinancial.saveio.ui.components.GroupedBars
import com.savefinancial.saveio.ui.components.LegendDot
import com.savefinancial.saveio.ui.components.ProgressBar
import com.savefinancial.saveio.ui.components.Sparkline
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.max

private val DIAS_CORTO = listOf("D", "L", "M", "X", "J", "V", "S")
private val DIAS_SEMANA = listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")

// En el informe "Otro" usa tono neutro (igual que la app original)
private fun infStyle(cat: String): CatStyle = catStyle(cat)

private enum class FilterMode { Semana, Mes, Todo, Rango, MesEspecifico }
private enum class CompMode { Mensual, Trimestral }
private enum class Vista(val label: String) { Resumen("Resumen"), Gastos("Gastos"), Ingresos("Ingresos"), Historico("Histórico") }

private val fmtShortDay = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", com.savefinancial.saveio.ui.components.LocaleES)
private fun shortDay(d: LocalDate): String = d.format(fmtShortDay)

private data class BarData(val label: String, val gastos: Double, val ingresos: Double)
private fun dow(d: ZonedDateTime) = d.dayOfWeek.value % 7 // 0 = domingo

@Composable
fun InformeScreen() {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val cartera = app.activeCartera

    var gastos by remember { mutableStateOf<List<Movimiento>>(emptyList()) }
    var ingresos by remember { mutableStateOf<List<Movimiento>>(emptyList()) }

    var filterMode by remember { mutableStateOf(FilterMode.Mes) }
    var rangeStart by remember { mutableStateOf<LocalDate?>(null) }
    var rangeEnd by remember { mutableStateOf<LocalDate?>(null) }
    var selMonth by remember { mutableStateOf(YearMonth.now()) }
    var showCal by remember { mutableStateOf(false) }
    var calPickMonth by remember { mutableStateOf(false) }
    var compMode by remember { mutableStateOf(CompMode.Mensual) }
    var vista by remember { mutableStateOf(Vista.Resumen) }

    LaunchedEffect(cartera?.id, app.refreshTrigger) {
        val id = cartera?.id
        if (id == null) { gastos = emptyList(); ingresos = emptyList(); return@LaunchedEffect }
        runCatching {
            val g = scope.async { Repo.gastos(id, ascending = true) }
            val i = scope.async { Repo.ingresos(id, ascending = true) }
            gastos = g.await().map { Movimiento(it.id, it.descripcion, it.monto, it.createdAt, false) }
            ingresos = i.await().map { Movimiento(it.id, it.descripcion, it.monto, it.createdAt, true, it.categoria) }
        }
    }

    if (cartera == null) {
        EmptyState("bar-chart-outline", "Selecciona una cartera desde Inicio", Modifier.fillMaxSize().background(C.bg))
        return
    }

    // ── Filtrado ──
    val now = ZonedDateTime.now()
    fun applyFilter(items: List<Movimiento>) = items.filter { m ->
        val d = parseDate(m.createdAt) ?: return@filter false
        when (filterMode) {
            FilterMode.Semana -> !d.isBefore(now.minusDays(7))
            FilterMode.Mes -> d.year == now.year && d.monthValue == now.monthValue
            FilterMode.MesEspecifico -> YearMonth.from(d) == selMonth
            FilterMode.Rango -> {
                val s = rangeStart
                if (s == null) true else { val e = rangeEnd ?: s; val ld = d.toLocalDate(); !ld.isBefore(s) && !ld.isAfter(e) }
            }
            FilterMode.Todo -> true
        }
    }
    val fG = applyFilter(gastos); val fI = applyFilter(ingresos)
    val totalG = fG.sumOf { it.monto }; val totalI = fI.sumOf { it.monto }
    val balance = totalI - totalG
    val savingRate = if (totalI > 0) balance / totalI * 100 else 0.0

    val activeDays = remember(gastos, ingresos) { (gastos + ingresos).mapNotNull { localDate(it.createdAt) }.toSet() }

    val byCatG = fG.groupBy { detectGastoCat(it.descripcion) }.mapValues { e -> e.value.sumOf { it.monto } }.toList().sortedByDescending { it.second }
    val byCatI = fI.groupBy { it.categoria ?: "otro" }.mapValues { e -> e.value.sumOf { it.monto } }.toList().sortedByDescending { it.second }

    // Comparativa histórica
    val compData: List<BarData> = if (compMode == CompMode.Mensual) {
        val ym = YearMonth.now()
        (5 downTo 0).map { i ->
            val k = ym.minusMonths(i.toLong())
            fun sum(l: List<Movimiento>) = l.filter { m -> parseDate(m.createdAt)?.let { YearMonth.from(it) } == k }.sumOf { it.monto }
            BarData(MESES[k.monthValue - 1], sum(gastos), sum(ingresos))
        }
    } else {
        val q0 = (now.monthValue - 1) / 3; val y0 = now.year
        (3 downTo 0).map { i ->
            var q = q0 - i; var y = y0
            while (q < 0) { q += 4; y-- }
            fun sum(l: List<Movimiento>) = l.filter { m -> parseDate(m.createdAt)?.let { it.year == y && (it.monthValue - 1) / 3 == q } == true }.sumOf { it.monto }
            BarData("Q${q + 1}", sum(gastos), sum(ingresos))
        }
    }
    val maxComp = max(compData.maxOfOrNull { it.gastos + it.ingresos } ?: 0.0, 1.0)

    fun handleCalDay(day: LocalDate) {
        val s = rangeStart
        if (s == null || rangeEnd != null) { rangeStart = day; rangeEnd = null }
        else if (day.isBefore(s)) { rangeEnd = s; rangeStart = day } else rangeEnd = day
    }

    val rangeLabel = rangeStart?.let { s -> val e = rangeEnd ?: s; if (s == e) shortDay(s) else "${shortDay(s)} → ${shortDay(e)}" }
    val filterLabel = when (filterMode) {
        FilterMode.Semana -> "Esta semana"
        FilterMode.Mes -> "Este mes"
        FilterMode.Todo -> "Todo el tiempo"
        FilterMode.MesEspecifico -> "${MESES_FULL[selMonth.monthValue - 1]} ${selMonth.year}"
        FilterMode.Rango -> rangeLabel ?: "Selecciona rango"
    }
    val dateActive = filterMode == FilterMode.Rango || filterMode == FilterMode.MesEspecifico

    Column(Modifier.fillMaxSize().background(C.bg)) {
        // ════════ ZONA OSCURA (como Inicio y Movimientos) ════════
        Box(Modifier.fillMaxWidth()) {
            InkBackground(Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp, bottom = 40.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Informe", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        Text(cartera.nombre, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    Row(
                        Modifier.widthIn(max = 180.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable { calPickMonth = false; showCal = true }.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Ico("calendar-outline", 16.dp, C.sky)
                        Text(filterLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Ico("chevron-down", 13.dp, Color.White.copy(alpha = 0.7f))
                    }
                }
                // Filtros rápidos
                Row(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(FilterMode.Semana to "Semana", FilterMode.Mes to "Mes", FilterMode.Todo to "Todo").forEach { (k, l) ->
                        DarkChip(l, filterMode == k) { filterMode = k }
                    }
                    DarkChip("Fecha", dateActive, icon = "calendar-outline") { calPickMonth = false; showCal = true }
                }
                // Vistas
                DarkSegmented(Vista.entries.map { "" to it.label }, vista.ordinal, { vista = Vista.entries[it] }, Modifier.padding(horizontal = 20.dp).padding(top = 16.dp))
            }
        }

        Column(
            Modifier.offset(y = (-26).dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(C.bg)
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 40.dp),
        ) {
            when (vista) {
                Vista.Resumen -> {
                    // Saldo acumulado del período (orden cronológico)
                    val trend = remember(fG, fI) {
                        var acc = 0.0
                        listOf(0.0) + (fG + fI).sortedBy { parseDate(it.createdAt)?.toInstant() }.map { acc += if (it.esIngreso) it.monto else -it.monto; acc }
                    }
                    Column(
                        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(C.navy, C.primaryDk, C.primary))).padding(20.dp),
                    ) {
                        Text("Balance neto · $filterLabel", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 2.dp))
                        AnimatedAmount(balance, ::signedSoles, Color.White, 34.sp)
                        Sparkline(trend, C.sky, Modifier.fillMaxWidth().height(64.dp).padding(vertical = 10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Ingresos", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                Text("+S/ ${money(totalI)}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Gastos", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                Text("-S/ ${money(totalG)}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (totalI > 0) {
                            Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Margen sobre ingresos", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                                Text("${pct1(savingRate)} %", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            ProgressBar((abs(savingRate) / 100).coerceAtMost(1.0).toFloat(), if (savingRate >= 0) C.sky else Color(0xFFFDA29B), height = 6.dp, track = Color.White.copy(alpha = 0.18f))
                        }
                    }
                    Row(Modifier.padding(bottom = 12.dp).card().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Kpi("receipt-outline", C.marino, C.marinoBg, "S/ ${money(totalG)}", if (fG.size == 1) "1 gasto" else "${fG.size} gastos")
                        Box(Modifier.width(1.dp).height(28.dp).background(C.border))
                        Kpi("cash-outline", C.azul, C.azulBg, "S/ ${money(totalI)}", if (fI.size == 1) "1 ingreso" else "${fI.size} ingresos")
                        Box(Modifier.width(1.dp).height(28.dp).background(C.border))
                        Kpi("stats-chart-outline", C.cian, C.cianBg, "S/ ${if (fG.isNotEmpty()) money(totalG / fG.size) else "0.00"}", "gasto prom.")
                    }
                    InfoCard {
                        TitleWithLegend("Actividad por día", "Ingresos", "Gastos")
                        val byDay = DIAS_SEMANA.indices.map { idx ->
                            BarData(DIAS_SEMANA[idx],
                                fG.filter { m -> parseDate(m.createdAt)?.let { dow(it) } == idx }.sumOf { it.monto },
                                fI.filter { m -> parseDate(m.createdAt)?.let { dow(it) } == idx }.sumOf { it.monto })
                        }
                        GroupedBars(byDay.map { BarPair(it.label, it.ingresos, it.gastos) }, C.chartIn, C.chartOut, 130.dp)
                    }
                }

                Vista.Gastos -> InfoCard {
                    Text("Gastos por categoría", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 14.dp))
                    if (byCatG.isNotEmpty()) Box(Modifier.fillMaxWidth().padding(bottom = 18.dp), contentAlignment = Alignment.Center) {
                        DonutChart(byCatG.map { (c, v) -> DonutSlice(c, v, infStyle(c).color) }, "S/ ${money0(totalG)}", "en gastos", 170.dp, 20.dp)
                    }
                    byCatG.forEach { (cat, amt) ->
                        val cfg = infStyle(cat)
                        CatRow(cfg.icon, cfg.color, cfg.bg, cat, "-S/ ${money(amt)}", C.red, if (totalG > 0) amt / totalG * 100 else 0.0)
                    }
                    if (byCatG.isEmpty()) EmptyText("Sin gastos en este período")
                    TxList(fG.reversed().take(6))
                }

                Vista.Ingresos -> InfoCard {
                    SectionLabel("Ingresos por categoría", Modifier.padding(bottom = 14.dp))
                    byCatI.forEach { (cat, amt) ->
                        val cfg = ingresoCat(cat)
                        CatRow(cfg.icon, cfg.color, cfg.bg, cat.replaceFirstChar { it.uppercase() }, "+S/ ${money(amt)}", C.green, if (totalI > 0) amt / totalI * 100 else 0.0)
                    }
                    if (byCatI.isEmpty()) EmptyText("Sin ingresos en este período")
                    TxList(fI.reversed().take(6))
                }

                Vista.Historico -> {
                    Segmented(listOf("Mes a mes", "Trimestral"), compMode.ordinal, Modifier.padding(bottom = 14.dp), horizontal = 0.dp) { compMode = CompMode.entries[it] }
                    InfoCard {
                        TitleWithLegend(if (compMode == CompMode.Mensual) "Últimos 6 meses" else "Últimos 4 trimestres", "Ing", "Gas")
                        GroupedBars(compData.map { BarPair(it.label, it.ingresos, it.gastos) }, C.chartIn, C.chartOut, 150.dp, highlightLast = true)
                    }
                    InfoCard {
                        SectionLabel("Detalle por período", Modifier.padding(bottom = 4.dp))
                        compData.forEachIndexed { i, item ->
                            val net = item.ingresos - item.gastos
                            Column(Modifier.padding(vertical = 12.dp)) {
                                Text(item.label, color = C.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
                                Row {
                                    HistCol("Ingresos", "+${money0(item.ingresos)}", C.green)
                                    HistCol("Gastos", "-${money0(item.gastos)}", C.red)
                                    HistCol("Balance", "${if (net >= 0) "+" else ""}${money0(net)}", if (net >= 0) C.green else C.red, FontWeight.SemiBold)
                                }
                            }
                            if (i < compData.lastIndex) HorizontalDivider(color = C.border)
                        }
                    }
                    InfoCard {
                        SectionLabel("Actividad en el calendario", Modifier.padding(bottom = 12.dp))
                        Row(Modifier.padding(bottom = 12.dp)) {
                            FilterChip(
                                if (filterMode == FilterMode.MesEspecifico) "${MESES[selMonth.monthValue - 1]} ${selMonth.year}" else "Seleccionar mes",
                                filterMode == FilterMode.MesEspecifico, { calPickMonth = true; showCal = true }, icon = "calendar-outline",
                            )
                        }
                        MiniCalendar(rangeStart, rangeEnd, activeDays) { handleCalDay(it); filterMode = FilterMode.Rango }
                        if (rangeStart != null) {
                            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.CenterEnd) {
                                FilterChip("Limpiar selección", false, { rangeStart = null; rangeEnd = null; filterMode = FilterMode.Mes }, icon = "close")
                            }
                        }
                    }
                    if (dateActive && (fG.isNotEmpty() || fI.isNotEmpty())) InfoCard {
                        SectionLabel(if (filterMode == FilterMode.Rango) rangeLabel.orEmpty() else "${MESES_FULL[selMonth.monthValue - 1]} ${selMonth.year}", Modifier.padding(bottom = 14.dp))
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(null, "+S/ ${money(totalI)}", C.green, C.greenBg)
                            Pill(null, "-S/ ${money(totalG)}", C.red, C.redBg)
                            Pill(null, "=${if (balance >= 0) "+" else ""}S/ ${money(balance)}", if (balance >= 0) C.green else C.red, if (balance >= 0) C.greenBg else C.redBg)
                        }
                        TxList((fG + fI).sortedByDescending { parseDate(it.createdAt)?.toInstant() }.take(8))
                    }
                }
            }
        }
    }

    // ── MODAL CALENDARIO ──
    if (showCal) AppSheet(onDismiss = { showCal = false }) {
        Text(
            if (calPickMonth) "Seleccionar mes" else "Seleccionar rango de fechas", color = C.text, fontSize = 18.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        )
        val hint = when {
            calPickMonth -> "Selecciona un mes específico"
            rangeStart == null -> "Toca el día de inicio"
            rangeEnd == null -> "Toca el día de fin (o toca el mismo para un día)"
            else -> "${shortDay(rangeStart!!)} → ${shortDay(rangeEnd!!)}"
        }
        Text(hint, color = C.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp))
        if (!calPickMonth) {
            MiniCalendar(rangeStart, rangeEnd, activeDays, ::handleCalDay)
            Spacer(Modifier.height(14.dp))
            PrimaryButton("Aplicar rango", { filterMode = FilterMode.Rango; showCal = false }, vertical = 14.dp)
            Spacer(Modifier.height(8.dp))
        } else {
            MonthPicker(selMonth) { selMonth = it; filterMode = FilterMode.MesEspecifico; showCal = false }
        }
        GhostButton("Cancelar", { showCal = false })
    }
}

// ── Sub-componentes ─────────────────────────────────────────────────────────
@Composable
private fun DarkChip(text: String, active: Boolean, icon: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = if (active) 0f else 0.12f), CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Ico(icon, 13.dp, if (active) C.ink else Color.White.copy(alpha = 0.7f), Modifier.padding(end = 5.dp))
        Text(text, color = if (active) C.ink else Color.White.copy(alpha = 0.75f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
@Composable
private fun Segmented(labels: List<String>, selected: Int, modifier: Modifier = Modifier, horizontal: Dp = 20.dp, onSelect: (Int) -> Unit) {
    Row(
        modifier.padding(horizontal = horizontal).padding(bottom = 14.dp).fillMaxWidth().clip(RoundedCornerShape(13.dp))
            .background(C.surface).padding(3.dp),
    ) {
        labels.forEachIndexed { i, l ->
            val active = i == selected
            Box(
                Modifier.weight(1f).then(if (active) Modifier.softShadow(10.dp, 1.dp) else Modifier)
                    .clip(RoundedCornerShape(10.dp)).background(if (active) C.bg else Color.Transparent)
                    .clickable { onSelect(i) }.padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) { Text(l, color = if (active) C.text else C.textMuted, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).card(18.dp).padding(16.dp), content = content)

@Composable
private fun TitleWithLegend(title: String, a: String, b: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LegendDot(C.chartIn, a); LegendDot(C.chartOut, b)
        }
    }
}

@Composable
private fun Progress(fraction: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(C.border)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(color))
    }
}

@Composable
@Suppress("UNUSED_PARAMETER")
private fun RowScope.Kpi(icon: String, color: Color, bg: Color, value: String, label: String) {
    // Cifra y etiqueta, sin ícono ni recuadro: la franja comparte una sola superficie
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(label, color = C.textSub, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CatRow(icon: String, color: Color, bg: Color, name: String, amount: String, amountColor: Color, pct: Double) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(top = 2.dp)) { IconBox(icon, color, bg, 32.dp, 9.dp, 15.dp) }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, color = C.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(amount, color = amountColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            ProgressBar((pct / 100).toFloat(), color, height = 6.dp)
            Text("${pct1(pct)}%", color = C.textMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun EmptyText(t: String) = Text(t, color = C.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))

@Composable
private fun RowScope.HistCol(label: String, value: String, color: Color, weight: FontWeight = FontWeight.SemiBold) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = C.textMuted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 2.dp))
        Text(value, color = color, fontSize = 13.sp, fontWeight = weight)
    }
}

@Composable
private fun TxList(items: List<Movimiento>) {
    if (items.isEmpty()) return
    Column(Modifier.padding(top = 14.dp)) {
        SectionLabel("Movimientos recientes", Modifier.padding(bottom = 10.dp))
        items.forEachIndexed { i, m ->
            val (icon, color, bg) = if (m.esIngreso) ingresoCat(m.categoria).let { Triple(it.icon, it.color, it.bg) }
            else infStyle(detectGastoCat(m.descripcion)).let { Triple(it.icon, it.color, it.bg) }
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconBox(icon, color, bg, 30.dp, 8.dp, 14.dp)
                Column(Modifier.weight(1f)) {
                    Text(m.descripcion, color = C.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(fmtDayMonth(m.createdAt), color = C.textMuted, fontSize = 11.sp)
                }
                Text("${if (m.esIngreso) "+" else "-"}S/ ${money(m.monto)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (m.esIngreso) C.green else C.red)
            }
            if (i < items.lastIndex) HorizontalDivider(color = C.border)
        }
    }
}

@Composable
private fun BarChart(data: List<BarData>, maxVal: Double) {
    if (data.isEmpty()) return
    Row(Modifier.fillMaxWidth().height(120.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        data.forEach { item ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.fillMaxWidth().height(90.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                    if (item.ingresos > 0) Box(Modifier.fillMaxWidth(0.7f).height(max(item.ingresos / maxVal * 80, 4.0).dp).clip(RoundedCornerShape(4.dp)).background(C.chartIn))
                    if (item.gastos > 0) Box(Modifier.padding(top = 2.dp).fillMaxWidth(0.7f).height(max(item.gastos / maxVal * 80, 4.0).dp).clip(RoundedCornerShape(4.dp)).background(C.chartOut))
                }
                Text(item.label, color = C.textMuted, fontSize = 9.sp, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun MiniCalendar(start: LocalDate?, end: LocalDate?, activeDays: Set<LocalDate>, onSelect: (LocalDate) -> Unit) {
    var view by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()
    val first = view.atDay(1).dayOfWeek.value % 7
    val cells = buildList<LocalDate?> {
        repeat(first) { add(null) }
        for (d in 1..view.lengthOfMonth()) add(view.atDay(d))
        while (size % 7 != 0) add(null)
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.surface).padding(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            NavBtn("chevron-back") { view = view.minusMonths(1) }
            Text("${MESES_FULL[view.monthValue - 1]} ${view.year}", color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            NavBtn("chevron-forward") { view = view.plusMonths(1) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            DIAS_CORTO.forEach { Text(it, color = C.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { d ->
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (d != null) {
                            val sel = start != null && (if (end == null) d == start else !d.isBefore(start) && !d.isAfter(end))
                            val endpoint = d == start || d == end
                            val isToday = d == today
                            Column(
                                Modifier.fillMaxSize()
                                    .then(if (endpoint) Modifier.clip(CircleShape).background(C.primary) else if (sel) Modifier.background(C.primaryLt) else Modifier)
                                    .clickable { onSelect(d) },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    "${d.dayOfMonth}", fontSize = 13.sp,
                                    color = when { endpoint -> Color.White; sel || isToday -> C.primary; else -> C.text },
                                    fontWeight = when { endpoint || isToday -> FontWeight.Bold; sel -> FontWeight.SemiBold; else -> FontWeight.Medium },
                                )
                                if (d in activeDays) Box(Modifier.padding(top = 1.dp).size(4.dp).clip(CircleShape).background(if (sel) Color.White.copy(alpha = 0.7f) else C.primary))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavBtn(icon: String, onClick: () -> Unit) {
    Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(C.bg).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Ico(icon, 18.dp, C.textSub)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPicker(selected: YearMonth, onSelect: (YearMonth) -> Unit) {
    var year by remember { mutableIntStateOf(selected.year) }
    Column(Modifier.padding(bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            NavBtn("chevron-back") { year-- }
            Text("$year", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            NavBtn("chevron-forward") { year++ }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
            MESES.forEachIndexed { i, m ->
                val active = selected.year == year && selected.monthValue == i + 1
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (active) C.primary else C.bg)
                        .border(1.dp, if (active) C.primary else C.border, RoundedCornerShape(10.dp))
                        .clickable { onSelect(YearMonth.of(year, i + 1)) }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(m, color = if (active) Color.White else C.text, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp) }
            }
        }
    }
}
