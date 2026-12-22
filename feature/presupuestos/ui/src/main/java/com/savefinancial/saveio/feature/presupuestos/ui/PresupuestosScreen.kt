package com.savefinancial.saveio.feature.presupuestos.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.datetime.Fechas
import com.savefinancial.saveio.core.datetime.Periodo
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.data.CategoryBudgetStore
import com.savefinancial.saveio.feature.presupuestos.CalculadoraPresupuestos
import com.savefinancial.saveio.feature.presupuestos.EstadoPresupuesto
import com.savefinancial.saveio.feature.presupuestos.Nivel
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.AppSheet
import com.savefinancial.saveio.ui.components.ContenidoCarga
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilaDato
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.ProgressBar
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.SheetTitle
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.components.catStyle
import com.savefinancial.saveio.ui.components.gastoFilters
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.rememberMovimientos
import com.savefinancial.saveio.ui.components.soles
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.theme.C
import java.time.LocalDate
import java.time.YearMonth

private fun colorNivel(n: Nivel): Color = when (n) {
    Nivel.EXCEDIDO -> C.red
    Nivel.EN_RIESGO -> C.orange
    Nivel.ALERTA -> C.yellow
    Nivel.EN_ORDEN -> C.green
}

@Composable
fun PresupuestosScreen(cartera: Cartera?, diaCorte: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val estado = rememberMovimientos(cartera?.id)
    var limites by remember(cartera?.id) { mutableStateOf(cartera?.id?.let { CategoryBudgetStore.all(ctx, it) }.orEmpty()) }
    var editando by remember { mutableStateOf<String?>(null) }
    val hoy = LocalDate.now()
    val periodo = Periodo.queContiene(hoy, diaCorte)

    PantallaFuncion("Presupuestos", textoPeriodo(periodo), onBack, trailing = {
        SquareIconButton("add", Color.White, C.primary, { editando = "" }, radius = 12.dp)
    }) {
        if (cartera == null) {
            EmptyState("wallet-outline", "Crea o elige una cartera para ver sus presupuestos.", Modifier.padding(top = 40.dp))
            return@PantallaFuncion
        }
        ContenidoCarga(estado) { movimientos ->
            val resumen = CalculadoraPresupuestos.calcular(limites, movimientos, periodo, hoy)
            if (resumen.estados.isEmpty()) {
                EmptyState("pie-chart-outline", "Aún no tienes límites por categoría.\nDefine cuánto quieres gastar como máximo en cada una.", Modifier.padding(top = 40.dp)) {
                    PrimaryButton("Agregar límite", { editando = "" }, icon = "add", radius = 14.dp)
                }
            } else {
                Tarjeta {
                    FilaDato("Gastado en categorías con límite", soles(resumen.totalGastado))
                    FilaDato("Suma de límites", soles(resumen.totalLimite))
                    FilaDato("Días que quedan del período", resumen.diasRestantes.toString())
                    if (resumen.conAlerta > 0) Text(
                        if (resumen.conAlerta == 1) "1 categoría necesita atención" else "${resumen.conAlerta} categorías necesitan atención",
                        color = C.orange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                SectionLabel("Por categoría")
                Tarjeta {
                    resumen.estados.forEachIndexed { i, e ->
                        if (i > 0) Separador()
                        FilaPresupuesto(e) { editando = e.categoria }
                    }
                }
            }
            if (resumen.sinLimite.isNotEmpty()) {
                SectionLabel("Gastos sin límite este período")
                Tarjeta {
                    resumen.sinLimite.entries.sortedByDescending { it.value }.forEach { (cat, total) ->
                        Row(Modifier.fillMaxWidth().tap { editando = cat }, verticalAlignment = Alignment.CenterVertically) {
                            Text(cat.replaceFirstChar { it.uppercase() }, color = C.textMid, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(soles(total), color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            NotaInfo("Los límites se guardan en este dispositivo. La proyección supone que sigues gastando al mismo ritmo hasta el fin del período.")
        }
    }

    editando?.let { cat ->
        HojaLimite(
            inicial = cat,
            actual = limites.entries.find { it.key.equals(cat, ignoreCase = true) }?.value,
            onDismiss = { editando = null },
        ) { categoria, valor ->
            cartera?.id?.let { CategoryBudgetStore.set(ctx, it, categoria, valor); limites = CategoryBudgetStore.all(ctx, it) }
            editando = null
        }
    }
}

private fun textoPeriodo(p: Periodo): String =
    if (p.inicio.dayOfMonth == 1) Fechas.nombreMes(YearMonth.from(p.inicio))
    else "Del ${p.inicio.dayOfMonth}/${p.inicio.monthValue} al ${p.ultimoDia.dayOfMonth}/${p.ultimoDia.monthValue}"

@Composable
private fun FilaPresupuesto(e: EstadoPresupuesto, onClick: () -> Unit) {
    val estilo = catStyle(e.categoria.replaceFirstChar { it.uppercase() })
    Column(Modifier.fillMaxWidth().tap(onClick = onClick).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBox(estilo.icon, estilo.color, estilo.bg, box = 36.dp, radius = 18.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(estilo.name, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(e.nivel.etiqueta, color = colorNivel(e.nivel), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${soles(e.gastado)} de ${soles(e.limite)}", color = C.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("${(e.proporcion * 100).toInt()} %", color = C.textSub, fontSize = 12.sp)
            }
        }
        ProgressBar(e.proporcion.toFloat().coerceIn(0f, 1f), colorNivel(e.nivel))
        Text(
            if (e.disponible >= 0) "Disponible ${soles(e.disponible)} · ${soles(e.disponiblePorDia)} por día · proyección ${soles(e.proyeccion)}"
            else "Excedido por ${soles(-e.disponible)} · proyección ${soles(e.proyeccion)}",
            color = C.textSub, fontSize = 12.sp,
        )
    }
}

@Composable
private fun HojaLimite(inicial: String, actual: Double?, onDismiss: () -> Unit, onGuardar: (String, Double) -> Unit) {
    var categoria by remember { mutableStateOf(inicial.replaceFirstChar { it.uppercase() }) }
    var monto by remember { mutableStateOf(actual?.let(::money).orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    AppSheet(onDismiss) {
        SheetTitle(if (actual == null) "Nuevo límite" else "Editar límite", "Monto máximo para el período. Déjalo vacío o en 0 para quitarlo.")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            gastoFilters().forEach { c -> FilterChip(c, c.equals(categoria, ignoreCase = true), { categoria = c }) }
        }
        Spacer(Modifier.height(12.dp))
        AppField(monto, { monto = it; error = null }, "Monto máximo (S/)", keyboardType = KeyboardType.Decimal, leadingIcon = "cash-outline")
        error?.let { Text(it, color = C.red, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Guardar", {
            val valor = if (monto.isBlank()) 0.0 else monto.replace(',', '.').toDoubleOrNull()
            when {
                categoria.isBlank() -> error = "Elige una categoría."
                valor == null || valor < 0 -> error = "Ingresa un monto válido."
                else -> onGuardar(categoria, valor)
            }
        })
    }
}
