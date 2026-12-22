package com.savefinancial.saveio.feature.tendencias

import com.savefinancial.saveio.core.datetime.Periodo
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.domain.redondear2
import com.savefinancial.saveio.domain.sumaExacta
import java.text.Normalizer
import java.time.DayOfWeek
import kotlin.math.abs

data class Variacion(val categoria: String, val actual: Double, val anterior: Double) {
    val diferencia: Double get() = redondear2(actual - anterior)
    val porcentaje: Double? get() = if (anterior == 0.0) null else redondear2((actual - anterior) / anterior * 100)
}

data class GastoInusual(val movimiento: Movimiento, val vecesLaMediana: Double)

data class Comercio(val nombre: String, val veces: Int, val total: Double)

data class Tendencias(
    val totalActual: Double,
    val totalAnterior: Double,
    val promedioDiario: Double,
    val diaSemanaMayorGasto: DayOfWeek?,
    val diasSinGasto: Int,
    val variaciones: List<Variacion>,
    val inusuales: List<GastoInusual>,
    val comercios: List<Comercio>,
) {
    val variacionTotal: Variacion get() = Variacion("Total", totalActual, totalAnterior)
}

object AnalizadorTendencias {
    private const val UMBRAL_Z = 3.5
    private const val MINIMO_HISTORIAL = 5
    private val NO_LETRAS = Regex("[^a-z0-9 ]")
    private val ESPACIOS = Regex("\\s+")
    private val DIACRITICOS = Regex("\\p{Mn}+")

    fun analizar(movimientos: List<Movimiento>, periodo: Periodo, hasta: java.time.LocalDate): Tendencias {
        val gastos = movimientos.filter { it.tipo == TipoMovimiento.GASTO && it.monto > 0 }
        val actuales = gastos.filter { it.fecha in periodo && !it.fecha.isAfter(hasta) }
        val anterior = periodo.anterior()
        val diasComparables = periodo.diasTranscurridos(hasta).coerceAtLeast(1)
        val previos = gastos.filter { it.fecha in anterior && it.fecha.isBefore(anterior.inicio.plusDays(diasComparables.toLong())) }

        val porCatActual = actuales.groupBy { it.categoria }.mapValues { (_, l) -> l.map { it.monto }.sumaExacta() }
        val porCatPrevio = previos.groupBy { it.categoria }.mapValues { (_, l) -> l.map { it.monto }.sumaExacta() }
        val variaciones = (porCatActual.keys + porCatPrevio.keys)
            .map { Variacion(it, porCatActual[it] ?: 0.0, porCatPrevio[it] ?: 0.0) }
            .sortedByDescending { abs(it.diferencia) }

        val totalActual = actuales.map { it.monto }.sumaExacta()
        val diasConGasto = actuales.map { it.fecha }.toSet()
        return Tendencias(
            totalActual = totalActual,
            totalAnterior = previos.map { it.monto }.sumaExacta(),
            promedioDiario = redondear2(totalActual / diasComparables),
            diaSemanaMayorGasto = actuales.groupBy { it.fecha.dayOfWeek }.maxByOrNull { (_, l) -> l.sumOf { it.monto } }?.key,
            diasSinGasto = (diasComparables - diasConGasto.size).coerceAtLeast(0),
            variaciones = variaciones,
            inusuales = inusuales(gastos.filter { !it.fecha.isAfter(hasta) }, actuales),
            comercios = comercios(actuales),
        )
    }

    fun inusuales(historial: List<Movimiento>, candidatos: List<Movimiento>): List<GastoInusual> =
        candidatos.mapNotNull { m ->
            val misma = historial.filter { it.categoria == m.categoria && it.id != m.id }.map { it.monto }
            if (misma.size < MINIMO_HISTORIAL) return@mapNotNull null
            val med = mediana(misma)
            val mad = mediana(misma.map { abs(it - med) })
            val z = if (mad == 0.0) (if (m.monto > med * 3) Double.POSITIVE_INFINITY else 0.0) else 0.6745 * (m.monto - med) / mad
            if (z > UMBRAL_Z && med > 0) GastoInusual(m, redondear2(m.monto / med)) else null
        }.sortedByDescending { it.vecesLaMediana }

    fun normalizarComercio(descripcion: String): String {
        val sinTildes = DIACRITICOS.replace(Normalizer.normalize(descripcion.lowercase(), Normalizer.Form.NFD), "")
        return ESPACIOS.replace(NO_LETRAS.replace(sinTildes.substringBefore(" (").substringBefore(" · "), " "), " ").trim()
    }

    private fun comercios(gastos: List<Movimiento>): List<Comercio> = gastos
        .groupBy { normalizarComercio(it.descripcion) }
        .filterKeys { it.isNotEmpty() }
        .map { (nombre, l) -> Comercio(nombre.replaceFirstChar { it.uppercase() }, l.size, l.map { it.monto }.sumaExacta()) }
        .sortedWith(compareByDescending<Comercio> { it.total }.thenBy { it.nombre })
        .take(5)

    private fun mediana(valores: List<Double>): Double {
        val o = valores.sorted()
        return if (o.size % 2 == 1) o[o.size / 2] else (o[o.size / 2 - 1] + o[o.size / 2]) / 2
    }
}
