package com.savefinancial.saveio.feature.tendencias.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.datetime.Periodo
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.feature.tendencias.AnalizadorTendencias
import com.savefinancial.saveio.feature.tendencias.Variacion
import com.savefinancial.saveio.ui.components.ContenidoCarga
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilaDato
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.components.diaMes
import com.savefinancial.saveio.ui.components.rememberMovimientos
import com.savefinancial.saveio.ui.components.soles
import com.savefinancial.saveio.ui.theme.C
import java.time.DayOfWeek
import java.time.LocalDate

private val DIAS = mapOf(
    DayOfWeek.MONDAY to "lunes", DayOfWeek.TUESDAY to "martes", DayOfWeek.WEDNESDAY to "miércoles", DayOfWeek.THURSDAY to "jueves",
    DayOfWeek.FRIDAY to "viernes", DayOfWeek.SATURDAY to "sábado", DayOfWeek.SUNDAY to "domingo",
)

private fun textoVariacion(v: Variacion): String {
    val pct = v.porcentaje ?: return if (v.actual > 0) "Nuevo este período" else "Sin gastos este período"
    return when {
        pct > 0 -> "Subió ${pct.toInt()} %"
        pct < 0 -> "Bajó ${(-pct).toInt()} %"
        else -> "Igual que el período anterior"
    }
}

@Composable
fun TendenciasScreen(cartera: Cartera?, diaCorte: Int, onBack: () -> Unit) {
    val estado = rememberMovimientos(cartera?.id)
    val hoy = LocalDate.now()
    PantallaFuncion("Tendencias", cartera?.nombre, onBack) {
        if (cartera == null) {
            EmptyState("wallet-outline", "Crea o elige una cartera para ver sus tendencias.", Modifier.padding(top = 40.dp))
            return@PantallaFuncion
        }
        ContenidoCarga(estado) { movimientos ->
            val t = AnalizadorTendencias.analizar(movimientos, Periodo.queContiene(hoy, diaCorte), hoy)
            val total = t.variacionTotal
            Tarjeta {
                Text("Gastos del período", color = C.textSub, fontSize = 13.sp)
                Text(soles(t.totalActual), color = C.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${textoVariacion(total)} frente a los mismos días del período anterior (${soles(t.totalAnterior)}).",
                    color = when { (total.porcentaje ?: 0.0) > 0 -> C.orange; (total.porcentaje ?: 0.0) < 0 -> C.green; else -> C.textSub },
                    fontSize = 13.sp,
                )
                Separador()
                FilaDato("Promedio por día", soles(t.promedioDiario))
                FilaDato("Días sin gastos", t.diasSinGasto.toString())
                t.diaSemanaMayorGasto?.let { FilaDato("Día en que más gastas", DIAS.getValue(it).replaceFirstChar { c -> c.uppercase() }) }
            }
            if (t.variaciones.isNotEmpty()) {
                SectionLabel("Cambios por categoría")
                Tarjeta {
                    t.variaciones.take(6).forEachIndexed { i, v ->
                        if (i > 0) Separador()
                        FilaDato(v.categoria, soles(v.actual), detalle = textoVariacion(v))
                    }
                }
            }
            SectionLabel("Gastos inusuales")
            if (t.inusuales.isEmpty()) NotaInfo("No hay gastos fuera de lo común en este período.")
            else Tarjeta {
                t.inusuales.take(5).forEachIndexed { i, g ->
                    if (i > 0) Separador()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(g.movimiento.descripcion, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text("${g.movimiento.categoria} · ${diaMes(g.movimiento.fecha)} · ${g.vecesLaMediana} veces lo habitual", color = C.textSub, fontSize = 12.sp)
                        }
                        Text(soles(g.movimiento.monto), color = C.orange, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (t.comercios.isNotEmpty()) {
                SectionLabel("Dónde más gastas")
                Tarjeta {
                    t.comercios.forEachIndexed { i, c ->
                        if (i > 0) Separador()
                        FilaDato(c.nombre, soles(c.total), detalle = if (c.veces == 1) "1 vez" else "${c.veces} veces")
                    }
                }
            }
            NotaInfo("Un gasto es inusual cuando supera con creces lo que sueles gastar en esa categoría (se necesitan al menos 5 gastos previos).")
        }
    }
}
