package com.savefinancial.saveio.feature.busqueda.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.feature.busqueda.Filtro
import com.savefinancial.saveio.feature.busqueda.MotorBusqueda
import com.savefinancial.saveio.feature.busqueda.Orden
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.ContenidoCarga
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilaDato
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.components.diaMesAnio
import com.savefinancial.saveio.ui.components.rememberMovimientos
import com.savefinancial.saveio.ui.components.soles
import com.savefinancial.saveio.ui.theme.C

private const val MAXIMO_VISIBLE = 100

@Composable
fun BusquedaScreen(cartera: Cartera?, onBack: () -> Unit) {
    val estado = rememberMovimientos(cartera?.id)
    var filtro by remember { mutableStateOf(Filtro()) }
    var minimo by remember { mutableStateOf("") }
    var maximo by remember { mutableStateOf("") }
    PantallaFuncion("Buscar", cartera?.nombre, onBack) {
        if (cartera == null) {
            EmptyState("wallet-outline", "Crea o elige una cartera para buscar movimientos.", Modifier.padding(top = 40.dp))
            return@PantallaFuncion
        }
        AppField(filtro.texto, { filtro = filtro.copy(texto = it) }, "Descripción, categoría o monto", leadingIcon = "search-outline", background = C.surface, capitalize = false)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val soloGastos = filtro.tipos == setOf(TipoMovimiento.GASTO)
            val soloIngresos = filtro.tipos == setOf(TipoMovimiento.INGRESO)
            FilterChip("Todos", !soloGastos && !soloIngresos, { filtro = filtro.copy(tipos = TipoMovimiento.entries.toSet()) })
            FilterChip("Gastos", soloGastos, { filtro = filtro.copy(tipos = setOf(TipoMovimiento.GASTO)) })
            FilterChip("Ingresos", soloIngresos, { filtro = filtro.copy(tipos = setOf(TipoMovimiento.INGRESO)) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppField(minimo, { minimo = it; filtro = filtro.copy(montoMinimo = it.replace(',', '.').toDoubleOrNull()) }, "Monto mínimo", Modifier.weight(1f), keyboardType = KeyboardType.Decimal, background = C.surface)
            AppField(maximo, { maximo = it; filtro = filtro.copy(montoMaximo = it.replace(',', '.').toDoubleOrNull()) }, "Monto máximo", Modifier.weight(1f), keyboardType = KeyboardType.Decimal, background = C.surface)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Orden.entries.forEach { o -> FilterChip(o.etiqueta, filtro.orden == o, { filtro = filtro.copy(orden = o) }) }
        }
        ContenidoCarga(estado) { movimientos ->
            val categorias = movimientos.map { it.categoria }.distinct().sorted()
            if (categorias.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categorias.forEach { c ->
                    val activa = c in filtro.categorias
                    FilterChip(c, activa, { filtro = filtro.copy(categorias = if (activa) filtro.categorias - c else filtro.categorias + c) })
                }
            }
            val r = MotorBusqueda.buscar(movimientos, filtro)
            if (filtro.activos > 0) GhostButton("Quitar filtros (${filtro.activos})", { filtro = Filtro(orden = filtro.orden); minimo = ""; maximo = "" }, C.primary)
            Tarjeta {
                FilaDato("Resultados", r.movimientos.size.toString())
                FilaDato("Gastos", soles(r.totalGastos))
                FilaDato("Ingresos", soles(r.totalIngresos), color = C.green)
                FilaDato("Balance", soles(r.balance), color = if (r.balance < 0) C.red else C.green)
            }
            if (r.movimientos.isEmpty()) EmptyState("search-outline", "No hay movimientos que coincidan.", Modifier.fillMaxWidth().padding(top = 20.dp))
            else {
                SectionLabel(if (r.movimientos.size > MAXIMO_VISIBLE) "Primeros $MAXIMO_VISIBLE resultados" else "Movimientos")
                Tarjeta {
                    r.movimientos.take(MAXIMO_VISIBLE).forEachIndexed { i, m ->
                        if (i > 0) Separador()
                        val ingreso = m.tipo == TipoMovimiento.INGRESO
                        FilaDato(m.descripcion, (if (ingreso) "+" else "-") + soles(m.monto), if (ingreso) C.green else C.text, "${m.categoria} · ${diaMesAnio(m.fecha)}")
                    }
                }
            }
            Text("La búsqueda ignora tildes y mayúsculas.", color = C.textMuted, fontSize = 12.sp)
        }
    }
}
