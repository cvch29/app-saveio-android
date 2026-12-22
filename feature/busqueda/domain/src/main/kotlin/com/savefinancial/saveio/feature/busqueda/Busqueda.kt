package com.savefinancial.saveio.feature.busqueda

import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.domain.sumaExacta
import java.text.Normalizer
import java.time.LocalDate

enum class Orden(val etiqueta: String) {
    RECIENTES("Más recientes"),
    ANTIGUOS("Más antiguos"),
    MAYOR_MONTO("Mayor monto"),
    MENOR_MONTO("Menor monto"),
}

data class Filtro(
    val texto: String = "",
    val tipos: Set<TipoMovimiento> = TipoMovimiento.entries.toSet(),
    val categorias: Set<String> = emptySet(),
    val montoMinimo: Double? = null,
    val montoMaximo: Double? = null,
    val desde: LocalDate? = null,
    val hasta: LocalDate? = null,
    val orden: Orden = Orden.RECIENTES,
) {
    val activos: Int get() = listOf(
        texto.isNotBlank(), tipos.size != TipoMovimiento.entries.size, categorias.isNotEmpty(),
        montoMinimo != null || montoMaximo != null, desde != null || hasta != null,
    ).count { it }
}

data class ResultadoBusqueda(val movimientos: List<Movimiento>, val totalGastos: Double, val totalIngresos: Double) {
    val balance: Double get() = (listOf(totalIngresos, -totalGastos)).sumaExacta()
}

object MotorBusqueda {
    private val DIACRITICOS = Regex("\\p{Mn}+")

    fun normalizar(texto: String): String = DIACRITICOS.replace(Normalizer.normalize(texto.lowercase().trim(), Normalizer.Form.NFD), "")

    fun buscar(movimientos: List<Movimiento>, filtro: Filtro): ResultadoBusqueda {
        val terminos = normalizar(filtro.texto).split(' ').filter { it.isNotEmpty() }
        val categorias = filtro.categorias.map(::normalizar).toSet()
        val (minimo, maximo) = listOfNotNull(filtro.montoMinimo, filtro.montoMaximo).let {
            if (filtro.montoMinimo != null && filtro.montoMaximo != null && filtro.montoMinimo > filtro.montoMaximo) filtro.montoMaximo to filtro.montoMinimo
            else filtro.montoMinimo to filtro.montoMaximo
        }
        val encontrados = movimientos.filter { m ->
            val texto = normalizar("${m.descripcion} ${m.categoria}")
            m.tipo in filtro.tipos &&
                terminos.all { it in texto || coincideMonto(it, m.monto) } &&
                (categorias.isEmpty() || normalizar(m.categoria) in categorias) &&
                (minimo == null || m.monto >= minimo) && (maximo == null || m.monto <= maximo) &&
                (filtro.desde == null || !m.fecha.isBefore(filtro.desde)) && (filtro.hasta == null || !m.fecha.isAfter(filtro.hasta))
        }
        val ordenados = when (filtro.orden) {
            Orden.RECIENTES -> encontrados.sortedWith(compareByDescending<Movimiento> { it.fecha }.thenByDescending { it.monto })
            Orden.ANTIGUOS -> encontrados.sortedWith(compareBy<Movimiento> { it.fecha }.thenBy { it.monto })
            Orden.MAYOR_MONTO -> encontrados.sortedByDescending { it.monto }
            Orden.MENOR_MONTO -> encontrados.sortedBy { it.monto }
        }
        return ResultadoBusqueda(
            ordenados,
            ordenados.filter { it.tipo == TipoMovimiento.GASTO }.map { it.monto }.sumaExacta(),
            ordenados.filter { it.tipo == TipoMovimiento.INGRESO }.map { it.monto }.sumaExacta(),
        )
    }

    private fun coincideMonto(termino: String, monto: Double): Boolean {
        val valor = termino.replace(',', '.').toDoubleOrNull() ?: return false
        return valor == monto
    }
}
