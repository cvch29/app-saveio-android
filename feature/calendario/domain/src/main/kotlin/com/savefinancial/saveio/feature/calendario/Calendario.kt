package com.savefinancial.saveio.feature.calendario

import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.domain.sumaExacta
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class DiaCalendario(
    val fecha: LocalDate,
    val gastos: Double,
    val ingresos: Double,
    val movimientos: List<Movimiento>,
    val intensidad: Int,
    val esHoy: Boolean,
)

data class MesCalendario(val mes: YearMonth, val semanas: List<List<DiaCalendario?>>) {
    val dias: List<DiaCalendario> get() = semanas.flatten().filterNotNull()
    val totalGastos: Double get() = dias.map { it.gastos }.sumaExacta()
    val totalIngresos: Double get() = dias.map { it.ingresos }.sumaExacta()
    val diaMayorGasto: DiaCalendario? get() = dias.filter { it.gastos > 0 }.maxByOrNull { it.gastos }

    fun dia(fecha: LocalDate): DiaCalendario? = dias.find { it.fecha == fecha }
}

object ConstructorCalendario {
    const val NIVELES = 4

    fun construir(mes: YearMonth, movimientos: List<Movimiento>, hoy: LocalDate, primerDia: DayOfWeek = DayOfWeek.MONDAY): MesCalendario {
        val delMes = movimientos.filter { YearMonth.from(it.fecha) == mes }.groupBy { it.fecha }
        val gastoPorDia = delMes.mapValues { (_, l) -> l.filter { it.tipo == TipoMovimiento.GASTO }.map { it.monto }.sumaExacta() }
        val conGasto = gastoPorDia.values.filter { it > 0 }
        val dias = (1..mes.lengthOfMonth()).map { n ->
            val fecha = mes.atDay(n)
            val movs = delMes[fecha].orEmpty().sortedByDescending { it.monto }
            val gasto = gastoPorDia[fecha] ?: 0.0
            DiaCalendario(
                fecha = fecha,
                gastos = gasto,
                ingresos = movs.filter { it.tipo == TipoMovimiento.INGRESO }.map { it.monto }.sumaExacta(),
                movimientos = movs,
                intensidad = intensidad(gasto, conGasto),
                esHoy = fecha == hoy,
            )
        }
        val desfase = (mes.atDay(1).dayOfWeek.value - primerDia.value + 7) % 7
        val celdas: List<DiaCalendario?> = List(desfase) { null } + dias
        val semanas = celdas.chunked(7).map { s -> s + List(7 - s.size) { null } }
        return MesCalendario(mes, semanas)
    }

    fun encabezados(primerDia: DayOfWeek = DayOfWeek.MONDAY): List<String> {
        val nombres = listOf("L", "M", "M", "J", "V", "S", "D")
        return (0 until 7).map { nombres[(primerDia.value - 1 + it) % 7] }
    }

    private fun intensidad(gasto: Double, conGasto: List<Double>): Int {
        if (gasto <= 0) return 0
        if (conGasto.size == 1) return 1
        val menores = conGasto.count { it < gasto }
        return minOf(NIVELES, 1 + menores * NIVELES / (conGasto.size - 1))
    }
}
