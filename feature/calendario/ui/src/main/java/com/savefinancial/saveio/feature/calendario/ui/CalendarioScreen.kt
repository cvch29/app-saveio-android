package com.savefinancial.saveio.feature.calendario.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.datetime.Fechas
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.feature.calendario.ConstructorCalendario
import com.savefinancial.saveio.feature.calendario.DiaCalendario
import com.savefinancial.saveio.ui.components.ContenidoCarga
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilaDato
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.components.rememberMovimientos
import com.savefinancial.saveio.ui.components.soles
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.theme.C
import java.time.LocalDate
import java.time.YearMonth

private val INTENSIDAD = listOf(0f, 0.12f, 0.28f, 0.5f, 0.8f)

@Composable
fun CalendarioScreen(cartera: Cartera?, onBack: () -> Unit) {
    val estado = rememberMovimientos(cartera?.id)
    val hoy = LocalDate.now()
    var mes by remember { mutableStateOf(YearMonth.from(hoy)) }
    var elegido by remember { mutableStateOf(hoy) }
    PantallaFuncion("Calendario", cartera?.nombre, onBack) {
        if (cartera == null) {
            EmptyState("wallet-outline", "Crea o elige una cartera para ver su calendario.", Modifier.padding(top = 40.dp))
            return@PantallaFuncion
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SquareIconButton("chevron-back", C.textSub, C.surface, { mes = mes.minusMonths(1) })
            Text(Fechas.nombreMes(mes), color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            SquareIconButton("chevron-forward", C.textSub, C.surface, { if (mes < YearMonth.from(hoy)) mes = mes.plusMonths(1) })
        }
        ContenidoCarga(estado) { movimientos ->
            val cal = ConstructorCalendario.construir(mes, movimientos, hoy)
            Tarjeta {
                Row(Modifier.fillMaxWidth()) {
                    ConstructorCalendario.encabezados().forEach {
                        Text(it, color = C.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                cal.semanas.forEach { semana ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        semana.forEach { dia ->
                            Box(Modifier.weight(1f).aspectRatio(1f)) {
                                if (dia != null) Celda(dia, dia.fecha == elegido) { elegido = dia.fecha }
                            }
                        }
                    }
                }
            }
            Tarjeta {
                FilaDato("Gastos del mes", soles(cal.totalGastos))
                FilaDato("Ingresos del mes", soles(cal.totalIngresos), color = C.green)
                cal.diaMayorGasto?.let { FilaDato("Día con más gasto", "${it.fecha.dayOfMonth} · ${soles(it.gastos)}") }
            }
            cal.dia(elegido)?.let { dia ->
                SectionLabel("Movimientos del ${dia.fecha.dayOfMonth} de ${Fechas.nombreMes(mes, conAnio = false).lowercase()}")
                if (dia.movimientos.isEmpty()) NotaInfo("No hay movimientos este día.")
                else Tarjeta {
                    dia.movimientos.forEachIndexed { i, m ->
                        if (i > 0) Separador()
                        val ingreso = m.tipo == TipoMovimiento.INGRESO
                        FilaDato(m.descripcion, (if (ingreso) "+" else "-") + soles(m.monto), if (ingreso) C.green else C.text, m.categoria)
                    }
                }
            }
        }
    }
}

@Composable
private fun Celda(dia: DiaCalendario, elegido: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(8.dp)
    val fondo = if (dia.intensidad == 0) Color.Transparent else C.primary.copy(alpha = INTENSIDAD[dia.intensidad])
    val descripcion = "${dia.fecha.dayOfMonth}: " + if (dia.gastos > 0) "gastos ${soles(dia.gastos)}" else "sin gastos"
    Column(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(forma).background(fondo)
            .border(if (elegido) 2.dp else if (dia.esHoy) 1.dp else 0.dp, if (elegido || dia.esHoy) C.primary else Color.Transparent, forma)
            .tap(onClick = onClick).semantics { contentDescription = descripcion },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            dia.fecha.dayOfMonth.toString(),
            color = if (dia.intensidad >= 3) Color.White else C.text,
            fontSize = 13.sp,
            fontWeight = if (dia.esHoy) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
