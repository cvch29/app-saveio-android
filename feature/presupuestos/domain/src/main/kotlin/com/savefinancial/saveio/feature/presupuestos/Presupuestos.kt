package com.savefinancial.saveio.feature.presupuestos

import com.savefinancial.saveio.core.datetime.Periodo
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.domain.redondear2
import com.savefinancial.saveio.domain.sumaExacta
import java.time.LocalDate

enum class Nivel(val etiqueta: String) {
    EXCEDIDO("Excedido"),
    EN_RIESGO("Se excederá a este ritmo"),
    ALERTA("Cerca del límite"),
    EN_ORDEN("En orden"),
}

data class EstadoPresupuesto(
    val categoria: String,
    val limite: Double,
    val gastado: Double,
    val proyeccion: Double,
    val disponible: Double,
    val disponiblePorDia: Double,
    val nivel: Nivel,
) {
    val proporcion: Double get() = if (limite <= 0) 0.0 else gastado / limite
}

data class ResumenPresupuestos(
    val periodo: Periodo,
    val estados: List<EstadoPresupuesto>,
    val sinLimite: Map<String, Double>,
    val diasRestantes: Int,
) {
    val totalLimite: Double get() = estados.map { it.limite }.sumaExacta()
    val totalGastado: Double get() = estados.map { it.gastado }.sumaExacta()
    val conAlerta: Int get() = estados.count { it.nivel != Nivel.EN_ORDEN }
}

object CalculadoraPresupuestos {
    const val UMBRAL_ALERTA = 0.8

    fun calcular(limites: Map<String, Double>, movimientos: List<Movimiento>, periodo: Periodo, hoy: LocalDate): ResumenPresupuestos {
        val gastosPorCategoria = movimientos
            .filter { it.tipo == TipoMovimiento.GASTO && it.fecha in periodo }
            .groupBy { it.categoria.lowercase() }
            .mapValues { (_, lista) -> lista.map { it.monto }.sumaExacta() }
        val transcurridos = periodo.diasTranscurridos(hoy).coerceAtLeast(1)
        val restantes = periodo.diasRestantes(hoy)
        val estados = limites
            .filterValues { it > 0 }
            .map { (categoria, limite) ->
                val gastado = gastosPorCategoria[categoria.lowercase()] ?: 0.0
                val proyeccion = redondear2(gastado / transcurridos * periodo.dias)
                val disponible = redondear2(limite - gastado)
                EstadoPresupuesto(
                    categoria = categoria,
                    limite = limite,
                    gastado = gastado,
                    proyeccion = proyeccion,
                    disponible = disponible,
                    disponiblePorDia = if (restantes > 0 && disponible > 0) redondear2(disponible / restantes) else 0.0,
                    nivel = nivel(gastado, limite, proyeccion),
                )
            }
            .sortedWith(compareBy<EstadoPresupuesto> { it.nivel.ordinal }.thenByDescending { it.proporcion })
        val conLimite = limites.filterValues { it > 0 }.keys.map { it.lowercase() }.toSet()
        return ResumenPresupuestos(periodo, estados, gastosPorCategoria.filterKeys { it !in conLimite }, restantes)
    }

    private fun nivel(gastado: Double, limite: Double, proyeccion: Double) = when {
        gastado > limite -> Nivel.EXCEDIDO
        proyeccion > limite -> Nivel.EN_RIESGO
        gastado >= limite * UMBRAL_ALERTA -> Nivel.ALERTA
        else -> Nivel.EN_ORDEN
    }
}
