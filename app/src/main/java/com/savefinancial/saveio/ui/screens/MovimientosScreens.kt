package com.savefinancial.saveio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.AppSheet
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.RealtimeEffect
import com.savefinancial.saveio.ui.components.RtTable
import com.savefinancial.saveio.ui.components.SheetTitle
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.CATS_INGRESO
import com.savefinancial.saveio.ui.components.card
import com.savefinancial.saveio.ui.components.detectGastoCat
import com.savefinancial.saveio.ui.components.fmtDayMonthYear
import com.savefinancial.saveio.ui.components.gastoStyle
import com.savefinancial.saveio.ui.components.ingresoCat
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.InkBackground
import com.savefinancial.saveio.ui.components.GlassCircle
import com.savefinancial.saveio.ui.components.DarkSegmented
import com.savefinancial.saveio.ui.components.AnimatedAmount
import com.savefinancial.saveio.ui.components.catStyle
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.savefinancial.saveio.domain.Analytics
import com.savefinancial.saveio.ui.components.DateField
import com.savefinancial.saveio.ui.components.gastoFilters
import com.savefinancial.saveio.ui.components.isoTimestamp
import com.savefinancial.saveio.ui.components.localDate
import java.time.LocalDate
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.launch

/** Configuración de la pantalla de listado (gastos o ingresos). */
private class ListConfig(
    val title: String,
    val table: String,
    val accent: Color,
    val accentBg: Color,
    val sign: String,
    val searchHint: String,
    val filters: List<String>,
    val allLabel: String,
    val emptyIcon: String,
    val emptyText: (String) -> String,
    val addLabel: String,
    val addRoute: Route,
    val editTitle: String,
    val deleteTitle: String,
    val deleteMsg: String,
    val categoryOf: (Movimiento) -> String,
    val styleOf: (Movimiento) -> Triple<String, Color, Color>,
    val load: suspend (String) -> List<Movimiento>,
)

private val GASTOS = ListConfig(
    title = "Gastos", table = "gastos", accent = C.primary, accentBg = C.primaryLt, sign = "-",
    searchHint = "Buscar gasto...", filters = emptyList(), // se calculan con gastoFilters()
    allLabel = "Todas", emptyIcon = "receipt-outline",
    emptyText = { f -> "Sin gastos" + if (f != "Todas") " en \"$f\"" else "" },
    addLabel = "+ Agregar gasto", addRoute = Route.NuevoGasto,
    editTitle = "Editar gasto", deleteTitle = "Eliminar", deleteMsg = "¿Eliminar este gasto?",
    categoryOf = { detectGastoCat(it.descripcion) },
    styleOf = { gastoStyle(it.descripcion).let { s -> Triple(s.icon, s.color, s.bg) } },
    load = { id -> Repo.gastos(id).map { Movimiento(it.id, it.descripcion, it.monto, it.createdAt, false) } },
)

private val INGRESOS = ListConfig(
    title = "Ingresos", table = "ingresos", accent = C.green, accentBg = C.greenBg, sign = "+",
    searchHint = "Buscar ingreso...", filters = listOf("Todos") + CATS_INGRESO.map { it.nombre },
    allLabel = "Todos", emptyIcon = "cash-outline",
    emptyText = { "Sin ingresos registrados" },
    addLabel = "+ Agregar ingreso", addRoute = Route.NuevoIngreso,
    editTitle = "Editar ingreso", deleteTitle = "Eliminar ingreso", deleteMsg = "¿Eliminar este ingreso?",
    categoryOf = { ingresoCat(it.categoria).nombre },
    styleOf = { ingresoCat(it.categoria).let { c -> Triple(c.icon, c.color, c.bg) } },
    load = { id -> Repo.ingresos(id).map { Movimiento(it.id, it.descripcion, it.monto, it.createdAt, true, it.categoria) } },
)

@Composable fun GastosScreen() = MovimientosList(GASTOS)
@Composable fun IngresosScreen() = MovimientosList(INGRESOS)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MovimientosList(cfg: ListConfig) {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val cartera = app.activeCartera

    var items by remember { mutableStateOf<List<Movimiento>>(emptyList()) }
    var filtro by remember { mutableStateOf(cfg.allLabel) }
    var busqueda by remember { mutableStateOf("") }
    var editando by remember { mutableStateOf<Movimiento?>(null) }
    var editDesc by remember { mutableStateOf("") }
    var editMonto by remember { mutableStateOf("") }
    var editFecha by remember { mutableStateOf(LocalDate.now()) }
    var refreshing by remember { mutableStateOf(false) }
    val filters = if (cfg.table == "gastos") listOf(cfg.allLabel) + gastoFilters() else cfg.filters

    suspend fun load() {
        val id = cartera?.id
        items = if (id == null) emptyList() else runCatching { cfg.load(id) }.getOrDefault(items)
    }
    LaunchedEffect(cartera?.id, app.refreshTrigger) { load() }
    RealtimeEffect(cartera?.id, "${cfg.table}-rt-${cartera?.id}", listOf(RtTable(cfg.table, "cartera_id", cartera?.id))) {
        scope.launch { load() }
    }

    fun del(m: Movimiento) = alerts.confirm(cfg.deleteTitle, cfg.deleteMsg, "Eliminar") {
        scope.launch {
            runCatching { Repo.deleteById(cfg.table, m.id) }.onFailure { if (it !is kotlinx.coroutines.CancellationException) alerts.show("No se pudo eliminar", friendlyError(it)) }
            app.triggerRefresh()
        }
    }

    fun saveEdit() {
        val e = editando ?: return
        val monto = editMonto.replace(',', '.').toDoubleOrNull()
        if (monto == null || monto <= 0 || monto >= 100_000_000) { alerts.show("Monto inválido", "Ingresa un monto mayor a 0"); return }
        if (editDesc.isBlank()) { alerts.show("Falta descripción", "Escribe una descripción"); return }
        scope.launch {
            runCatching {
                val fechaOriginal = localDate(e.createdAt)
                Repo.updateMovimiento(cfg.table, e.id, editDesc.trim(), monto, if (fechaOriginal != editFecha) isoTimestamp(editFecha, e.createdAt) else null)
            }.onFailure { if (it !is kotlinx.coroutines.CancellationException) alerts.show("No se pudo guardar", friendlyError(it)) }
            app.triggerRefresh(); editando = null
        }
    }

    val filtered = items.filter {
        it.descripcion.lowercase().contains(busqueda.lowercase()) && (filtro == cfg.allLabel || cfg.categoryOf(it) == filtro)
    }
    val total = filtered.sumOf { it.monto }

    val esIngreso = cfg.sign == "+"
    var acciones by remember { mutableStateOf<Movimiento?>(null) }
    val quick = if (esIngreso) CATS_INGRESO.map { Triple(it.nombre, it.icon, it.color) }
        else gastoFilters().map { n -> catStyle(n).let { Triple(n, it.icon, it.color) } }

    PullToRefreshBox(refreshing, { scope.launch { refreshing = true; load(); refreshing = false } }, Modifier.fillMaxSize().background(C.bg)) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        // ════════ ZONA OSCURA ════════
        item {
            Box(Modifier.fillMaxWidth()) {
                InkBackground(Modifier.matchParentSize())
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp, bottom = 22.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Movimientos", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            Text(cartera?.nombre ?: "Sin cartera", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
                        }
                        GlassCircle("download-outline", "Exportar") { app.navigate(Route.Exportar) }
                    }
                    DarkSegmented(
                        listOf("arrow-down-outline" to "Gastos", "arrow-up-outline" to "Ingresos"), if (esIngreso) 1 else 0,
                        { i -> app.navigate(if (i == 0) Route.Gastos else Route.Ingresos) },
                        Modifier.padding(horizontal = 20.dp).padding(top = 18.dp),
                    )
                    // Total del período filtrado
                    Row(Modifier.padding(horizontal = 20.dp).padding(top = 18.dp), verticalAlignment = Alignment.Bottom) {
                        AnimatedAmount(total, { "${if (esIngreso) "+" else ""}S/ ${money(it)}" }, Color.White, 30.sp)
                        Text("  ${filtered.size} ${if (filtered.size == 1) "registro" else "registros"}", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    // Registro rápido por categoría
                    Text("Registro rápido", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 10.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        item {
                            QuickCircle("add", "Nuevo", Color.White, dashed = true) { app.navigate(cfg.addRoute) }
                        }
                        items(quick) { (nombre, icon, color) ->
                            QuickCircle(icon, nombre, color) { app.quickCategory = nombre; app.navigate(cfg.addRoute) }
                        }
                    }
                }
            }
        }
        // ════════ HOJA CLARA ════════
        item {
            Column(Modifier.fillMaxWidth().background(C.bg).padding(horizontal = 20.dp).padding(top = 18.dp)) {
                // Accesos
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ShortcutCircle("repeat-outline", "Recurrentes") { app.navigate(Route.Recurrentes) }
                    ShortcutCircle("split-outline", "Dividir") { app.navigate(Route.Dividir) }
                    ShortcutCircle("download-outline", "Exportar") { app.navigate(Route.Exportar) }
                    ShortcutCircle("pricetags-outline", "Categorías") { app.navigate(Route.Categorias) }
                }
                // Búsqueda y filtros
                AppField(
                    busqueda, { busqueda = it }, cfg.searchHint, Modifier.padding(top = 20.dp),
                    leadingIcon = "search-outline", background = C.surface, radius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    trailing = if (busqueda.isNotEmpty()) ({ Ico("close-circle", 16.dp, C.textMuted, Modifier.tap { busqueda = "" }) }) else null,
                )
                LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { f -> FilterChip(f, filtro == f, { filtro = f }, if (esIngreso) C.green else C.primary, if (esIngreso) C.greenBg else C.primaryLt) }
                }
                Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Actividad", color = C.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (filtro != cfg.allLabel || busqueda.isNotBlank()) Text("Limpiar", color = C.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.tap { filtro = cfg.allLabel; busqueda = "" })
                }
                when {
                    cartera == null -> EmptyState("wallet-outline", "Selecciona una cartera desde Inicio", Modifier.fillMaxWidth().padding(vertical = 40.dp))
                    filtered.isEmpty() -> EmptyState(cfg.emptyIcon, cfg.emptyText(filtro), Modifier.fillMaxWidth().padding(vertical = 40.dp)) {
                        Text(cfg.addLabel, color = if (esIngreso) C.green else C.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                            modifier = Modifier.padding(top = 6.dp).tap { app.navigate(cfg.addRoute) })
                    }
                    else -> ActividadPorDia(filtered, onItemClick = { acciones = it })
                }
            }
        }
    }
    }

    // Acciones sobre un movimiento (editar / eliminar)
    acciones?.let { m ->
        AppSheet(onDismiss = { acciones = null }) {
            SheetTitle(m.descripcion, "${if (esIngreso) "+" else "-"}S/ ${money(m.monto)} · ${fmtDayMonthYear(m.createdAt)}")
            PrimaryButton("Editar", {
                acciones = null; editando = m; editDesc = m.descripcion; editMonto = money(m.monto)
                editFecha = localDate(m.createdAt) ?: LocalDate.now()
            }, icon = "pencil-outline", color = C.surface, textColor = C.text, border = C.border)
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Eliminar", { acciones = null; del(m) }, icon = "trash-outline", color = C.redBg, textColor = C.red)
            Spacer(Modifier.height(6.dp))
            GhostButton("Cancelar", { acciones = null })
        }
    }

    if (editando != null) AppSheet(onDismiss = { editando = null }) {
        SheetTitle(cfg.editTitle)
        AppField(editDesc, { editDesc = it }, "Descripción")
        Spacer(Modifier.height(10.dp))
        AppField(editMonto, { editMonto = it }, "Monto", keyboardType = KeyboardType.Decimal)
        Spacer(Modifier.height(10.dp))
        DateField(editFecha, { editFecha = it }, background = C.bg)
        Spacer(Modifier.height(14.dp))
        PrimaryButton("Guardar", ::saveEdit, color = if (cfg.sign == "+") C.green else C.primary, vertical = 14.dp)
        Spacer(Modifier.height(8.dp))
        GhostButton("Cancelar", { editando = null })
    }
}


@Composable
private fun QuickCircle(icon: String, label: String, color: Color, dashed: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
        .semantics { contentDescription = "Rápido $label" }) {
        // Ícono suelto, sin círculo (el color del tema ya distingue la categoría en la lista)
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ico(icon, 26.dp, Color.White) }
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun ShortcutCircle(icon: String, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ico(icon, 24.dp, C.text) }
        Text(label, color = C.textMid, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
    }
}
